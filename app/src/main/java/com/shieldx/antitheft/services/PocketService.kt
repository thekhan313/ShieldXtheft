package com.shieldx.antitheft.services

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.utils.Constants
import com.shieldx.antitheft.utils.LockStateUtils

class PocketService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proximitySensor: Sensor? = null
    private var pocketDetected = false

    private var alarmTriggeredRecently = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        createNotificationChannel()
        startForeground(Constants.NOTIF_ID_POCKET, buildNotification())

        proximitySensor?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_PROXIMITY) return

        val near = event.values[0] < (proximitySensor?.maximumRange ?: 5f)

        if (pocketDetected && !near &&
            (LockStateUtils.isPhoneLocked(this) || LockStateUtils.isScreenOff(this))
        ) {

            if (!alarmTriggeredRecently) {
                triggerAlarm()
                alarmTriggeredRecently = true

                handler.postDelayed({
                    alarmTriggeredRecently = false
                }, 8000)
            }
        }

        pocketDetected = near
    }

    private fun triggerAlarm() {
        val intent = Intent(this, AlarmService::class.java)
            .putExtra(Constants.EXTRA_DETECTION_TYPE, "Pocket")

        ContextCompat.startForegroundService(this, intent)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_DETECTION)
            .setContentTitle("Pocket Detection Active")
            .setContentText("Monitoring — alarm triggers when phone is locked")
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val mgr = getSystemService(NotificationManager::class.java)

        if (mgr.getNotificationChannel(Constants.CHANNEL_ID_DETECTION) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(
                    Constants.CHANNEL_ID_DETECTION,
                    "Detection Services",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}