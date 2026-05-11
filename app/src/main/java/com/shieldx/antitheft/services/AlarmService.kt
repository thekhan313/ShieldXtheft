package com.shieldx.antitheft.services

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.*
import android.net.Uri
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.ui.alarm.AlarmActivity
import com.shieldx.antitheft.utils.Constants

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    companion object {
        private const val TAG = "AlarmService"
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val detectionType = intent
            ?.getStringExtra(Constants.EXTRA_DETECTION_TYPE) ?: "Unknown"

        createNotificationChannel()
        startForeground(Constants.NOTIF_ID_ALARM, buildAlarmNotification())
        startSiren()
        startVibration()
        launchAlarmScreen(detectionType)

        return START_STICKY
    }

    // ─────────────────────────────────────────────────────────────
    // Siren — uses system alarm URI, no raw file needed
    // ─────────────────────────────────────────────────────────────
    private fun startSiren() {
        try {
            // 1. Try device default alarm tone
            // 2. Fall back to ringtone
            // 3. Fall back to notification sound
            val alarmUri: Uri =
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: return   // no system sound found, skip silently

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, alarmUri)
                isLooping = true
                prepare()   // synchronous — safe on a service thread
                start()
            }

            Log.d(TAG, "Siren started with URI: $alarmUri")

        } catch (e: Exception) {
            // Never let a sound failure crash the alarm service
            Log.e(TAG, "startSiren failed: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Vibration
    // ─────────────────────────────────────────────────────────────
    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                        as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            // pattern: wait 0ms → vibrate 600ms → pause 300ms → repeat
            val pattern = longArrayOf(0, 600, 300, 600)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))

        } catch (e: Exception) {
            Log.e(TAG, "startVibration failed: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Launch full-screen AlarmActivity
    // ─────────────────────────────────────────────────────────────
    private fun launchAlarmScreen(detectionType: String) {
        val intent = Intent(this, AlarmActivity::class.java).apply {
            putExtra(Constants.EXTRA_DETECTION_TYPE, detectionType)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK        or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP       or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(intent)
    }

    // ─────────────────────────────────────────────────────────────
    // Notification
    // ─────────────────────────────────────────────────────────────
    private fun createNotificationChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(Constants.CHANNEL_ID_ALARM) != null) return
        mgr.createNotificationChannel(
            NotificationChannel(
                Constants.CHANNEL_ID_ALARM,
                "Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "ShieldX theft alarm"
                enableVibration(false)   // vibration handled manually above
            }
        )
    }

    private fun buildAlarmNotification(): Notification =
        NotificationCompat.Builder(this, Constants.CHANNEL_ID_ALARM)
            .setContentTitle("⚠️ Theft Alert!")
            .setContentText("Suspicious activity detected — unlock to stop")
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()

    // ─────────────────────────────────────────────────────────────
    // Stop everything cleanly
    // ─────────────────────────────────────────────────────────────
    fun stopAlarm() {
        try {
            mediaPlayer?.run { if (isPlaying) stop() }
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e(TAG, "stopAlarm media error: ${e.message}")
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            Log.e(TAG, "stopAlarm vibration error: ${e.message}")
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}