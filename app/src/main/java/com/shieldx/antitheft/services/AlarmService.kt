package com.shieldx.antitheft.services

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraManager
import android.media.*
import android.net.Uri
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.AlarmEvent
import com.shieldx.antitheft.data.repository.AlarmRepository
import com.shieldx.antitheft.utils.AppPrefs
import com.shieldx.antitheft.utils.Constants
import com.shieldx.antitheft.utils.ReceiverCompat
import com.shieldx.antitheft.utils.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private var unlockReceiver: BroadcastReceiver? = null
    private var shutdownReceiver: BroadcastReceiver? = null

    private var wakeLock: PowerManager.WakeLock? = null

    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null
    private var flashlightHandler: Handler? = null
    private var flashlightRunnable: Runnable? = null
    private var isTorchOn = false

    private val watchdogHandler = Handler(Looper.getMainLooper())
    private var watchdogRunning = false

    companion object {
        private const val TAG = "AlarmService"

        const val KEY_ALARM_WAS_ACTIVE = "alarm_was_active_on_shutdown"
        const val KEY_ALARM_TYPE = "alarm_type_on_shutdown"
        const val PREFS_ALARM_STATE = "shieldx_prefs"

        var isAlarmRunning = false
            private set
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        when (intent?.action) {
            Constants.ACTION_STOP_ALARM -> {
                stopAlarmFully()
                return START_NOT_STICKY
            }
            else -> {
                val detectionType = intent?.getStringExtra(Constants.EXTRA_DETECTION_TYPE) ?: "Unknown"

                stopPreviousState()
                isAlarmRunning = true

                saveAlarmState(true, detectionType)
                logAlarmEvent(detectionType)

                acquireWakeLock()
                createNotificationChannel()

                startForegroundServiceCompat(detectionType)

                startSiren()
                startVibration()
                startFlashlightIfEnabled()

                registerUnlockReceiver()
                registerShutdownReceiver()

                startWatchdog()
                launchAlarmScreen(detectionType)
            }
        }

        return START_STICKY
    }

    private fun startForegroundServiceCompat(type: String) {
        val notification = buildAlarmNotification(type)

        var serviceType = 0
        if (Build.VERSION.SDK_INT >= 29) {
            serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            if (Build.VERSION.SDK_INT >= 34) {
                serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                // Only include CAMERA type if permission is actually granted
                if (hasCameraPermission()) {
                    serviceType = serviceType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
            }
        }

        ServiceCompat.startForeground(
            service = this,
            notificationId = Constants.NOTIF_ID_ALARM,
            notification = notification,
            serviceType = serviceType
        )
    }

    // ── FIX: ACTION_USER_PRESENT is sent by the system.
    // It MUST be registered with exported=true on API 33+,
    // otherwise the OS silently drops it and the alarm never stops.
    private fun registerUnlockReceiver() {
        if (unlockReceiver != null) return
        unlockReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_USER_PRESENT) {
                    Log.d(TAG, "User unlocked device — stopping alarm")
                    stopAlarmFully()
                }
            }
        }

        ReceiverCompat.registerReceiver(
            context = this,
            receiver = unlockReceiver!!,
            filter = IntentFilter(Intent.ACTION_USER_PRESENT),
            exported = true   // ← was false — that's why unlock never stopped the alarm
        )
    }

    // ── FIX: ACTION_SHUTDOWN is also a system broadcast — needs exported=true
    private fun registerShutdownReceiver() {
        if (shutdownReceiver != null) return
        shutdownReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SHUTDOWN) {
                    Log.d(TAG, "Shutdown detected — saving state")
                    saveAlarmState(true, getSharedPreferences(PREFS_ALARM_STATE, MODE_PRIVATE)
                        .getString(KEY_ALARM_TYPE, "Motion") ?: "Motion")
                }
            }
        }

        ReceiverCompat.registerReceiver(
            context = this,
            receiver = shutdownReceiver!!,
            filter = IntentFilter(Intent.ACTION_SHUTDOWN),
            exported = true   // ← system broadcast, must be exported
        )
    }

    // ── FIX: Check CAMERA permission before accessing cameraIdList.
    // On API 33+, accessing the camera without permission throws a
    // SecurityException. Also guard setTorchMode so a CameraAccessException
    // (another app holds the camera) doesn't crash the service.
    private fun startFlashlightIfEnabled() {
        if (!AppPrefs.instance.flashlight) return

        // Hard stop: no permission = no flashlight, but service keeps running
        if (!hasCameraPermission()) {
            Log.w(TAG, "Flashlight skipped — CAMERA permission not granted")
            return
        }

        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            cameraManager = cm

            // getCameraIdList() can throw on some devices — catch it
            val id = try {
                cm.cameraIdList.firstOrNull()
            } catch (e: CameraAccessException) {
                Log.e(TAG, "Cannot list cameras: ${e.message}")
                return
            }

            if (id == null) {
                Log.w(TAG, "No camera found for flashlight")
                return
            }
            cameraId = id

            flashlightHandler = Handler(Looper.getMainLooper())
            flashlightRunnable = object : Runnable {
                override fun run() {
                    if (!isAlarmRunning) return   // stop toggling if alarm ended
                    try {
                        isTorchOn = !isTorchOn
                        cm.setTorchMode(id, isTorchOn)
                        flashlightHandler?.postDelayed(this, 500)
                    } catch (e: CameraAccessException) {
                        // Another app (e.g. settings camera preview) grabbed the camera.
                        // Silently stop flashing — don't crash.
                        Log.w(TAG, "Torch unavailable (camera in use): ${e.message}")
                        isTorchOn = false
                    } catch (e: Exception) {
                        Log.e(TAG, "Flashlight toggle error: ${e.message}")
                    }
                }
            }
            flashlightHandler?.post(flashlightRunnable!!)

        } catch (e: SecurityException) {
            Log.e(TAG, "Flashlight SecurityException — no CAMERA permission: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "Flashlight start error: ${e.message}")
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun stopFlashlight() {
        try {
            flashlightHandler?.removeCallbacksAndMessages(null)
            flashlightRunnable = null
            if (cameraId != null && isTorchOn) {
                cameraManager?.setTorchMode(cameraId!!, false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Stop flashlight error: ${e.message}")
        } finally {
            isTorchOn = false
            cameraId = null
            cameraManager = null
        }
    }

    private fun saveAlarmState(isActive: Boolean, type: String) {
        try {
            getSharedPreferences(PREFS_ALARM_STATE, MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ALARM_WAS_ACTIVE, isActive)
                .putString(KEY_ALARM_TYPE, type)
                .apply()
        } catch (e: Exception) {
            Log.e(TAG, "saveAlarmState failed: ${e.message}")
        }
    }

    private fun launchAlarmScreen(type: String) {
        try {
            val intent = Intent(this, com.shieldx.antitheft.ui.alarm.AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(Constants.EXTRA_DETECTION_TYPE, type)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "launchAlarmScreen failed: ${e.message}")
        }
    }

    private fun stopPreviousState() {
        stopMediaAndVibration()
        unregisterAllReceivers()
        releaseWakeLock()
        stopFlashlight()
        stopWatchdog()
    }

    private fun startWatchdog() {
        if (watchdogRunning) return
        watchdogRunning = true
        watchdogHandler.post(object : Runnable {
            override fun run() {
                if (!isAlarmRunning) { watchdogRunning = false; return }
                watchdogHandler.postDelayed(this, 5000)
            }
        })
    }

    private fun stopWatchdog() {
        watchdogRunning = false
        watchdogHandler.removeCallbacksAndMessages(null)
    }

    private fun logAlarmEvent(type: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(applicationContext)
                val repo = AlarmRepository(db.alarmDao())
                val now = Date()
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                repo.insert(AlarmEvent(
                    detectionType = type,
                    date = dateFormat.format(now),
                    time = timeFormat.format(now),
                    status = "Triggered"
                ))
            } catch (e: Exception) {
                Log.e(TAG, "DB logging error: ${e.message}")
            }
        }
    }

    private fun startSiren() {
        try {
            mediaPlayer?.release()
            val uri = if (AppPrefs.instance.alarmToneUri.isNotEmpty()) {
                Uri.parse(AppPrefs.instance.alarmToneUri)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Siren start error: ${e.message}")
            try {
                mediaPlayer = MediaPlayer.create(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                mediaPlayer?.isLooping = true
                mediaPlayer?.start()
            } catch (ex: Exception) {
                Log.e(TAG, "Siren fallback error: ${ex.message}")
            }
        }
    }

    private fun startVibration() {
        if (!AppPrefs.instance.vibration) return
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibrator = vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 300, 600), 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 600, 300, 600), 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Vibration error: ${e.message}")
        }
    }

    private fun unregisterAllReceivers() {
        runCatching { unlockReceiver?.let { unregisterReceiver(it) } }
        runCatching { shutdownReceiver?.let { unregisterReceiver(it) } }
        unlockReceiver = null
        shutdownReceiver = null
    }

    private fun stopAlarmFully() {
        isAlarmRunning = false
        saveAlarmState(false, "None")
        stopMediaAndVibration()
        stopFlashlight()
        stopWatchdog()
        unregisterAllReceivers()
        releaseWakeLock()
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
        sendBroadcast(Intent(Constants.ACTION_STOP_ALARM))
    }

    private fun stopMediaAndVibration() {
        try { mediaPlayer?.stop(); mediaPlayer?.release() } catch (e: Exception) { Log.e(TAG, "Media stop error: ${e.message}") }
        mediaPlayer = null
        try { vibrator?.cancel() } catch (e: Exception) { Log.e(TAG, "Vibrator cancel error: ${e.message}") }
        vibrator = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val mgr = getSystemService(NotificationManager::class.java)
            if (mgr.getNotificationChannel(Constants.CHANNEL_ID_ALARM) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(Constants.CHANNEL_ID_ALARM, "ShieldX Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "Channel for theft alarm alerts"
                        enableVibration(true)
                        setSound(null, null)
                    }
                )
            }
        }
    }

    private fun buildAlarmNotification(type: String): Notification {
        val stopIntent = Intent(this, AlarmService::class.java).apply { action = Constants.ACTION_STOP_ALARM }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val fullScreenIntent = Intent(this, com.shieldx.antitheft.ui.alarm.AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(Constants.EXTRA_DETECTION_TYPE, type)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_ALARM)
            .setContentTitle("⚠ INTRUDER ALERT!")
            .setContentText("Security breach detected: $type")
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.ic_tune, "STOP ALARM", stopPendingIntent)
            .build()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "ShieldX:AlarmLock"
            )
            wakeLock?.acquire(10 * 60 * 1000L)
        } catch (e: Exception) {
            Log.e(TAG, "WakeLock acquire error: ${e.message}")
        }
    }

    private fun releaseWakeLock() {
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (e: Exception) { Log.e(TAG, "WakeLock release error: ${e.message}") }
        wakeLock = null
    }

    override fun onDestroy() {
        stopAlarmFully()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}