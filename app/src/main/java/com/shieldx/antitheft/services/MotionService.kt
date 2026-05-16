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
import kotlin.math.sqrt

class MotionService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var threshold = 12f


    private var alarmTriggeredRecently = false
    private val cooldownHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        threshold = intent?.getFloatExtra(Constants.EXTRA_SENSITIVITY, 12f) ?: 12f

        createNotificationChannel()
        startForeground(Constants.NOTIF_ID_MOTION, buildNotification())

        accelerometer?.let {
            sensorManager.registerListener(
                this, it, SensorManager.SENSOR_DELAY_NORMAL
            )
        }

        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val (x, y, z) = event.values
        val magnitude = sqrt(x * x + y * y + z * z)
        val movement = magnitude - SensorManager.GRAVITY_EARTH

        if (movement > threshold &&
            (LockStateUtils.isPhoneLocked(this) || LockStateUtils.isScreenOff(this))
        ) {

            if (!alarmTriggeredRecently) {
                triggerAlarm()
                alarmTriggeredRecently = true

                cooldownHandler.postDelayed({
                    alarmTriggeredRecently = false
                }, 8000)
            }
        }
    }

    private fun triggerAlarm() {
        val intent = Intent(this, AlarmService::class.java)
            .putExtra(Constants.EXTRA_DETECTION_TYPE, "Motion")

        ContextCompat.startForegroundService(this, intent)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_DETECTION)
            .setContentTitle("Motion Detection Active")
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
        cooldownHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}