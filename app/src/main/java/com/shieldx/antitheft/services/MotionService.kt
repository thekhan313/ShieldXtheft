package com.shieldx.antitheft.services


import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.utils.Constants
import kotlin.math.sqrt

class MotionService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var threshold = 12f        // m/s², configurable via Settings

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        threshold = intent?.getFloatExtra(Constants.EXTRA_SENSITIVITY, 12f) ?: 12f
        startForeground(Constants.NOTIF_ID_MOTION, buildNotification())
        accelerometer?.also {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val (x, y, z) = event.values
        val magnitude = sqrt(x * x + y * y + z * z)
        // Remove gravity (≈9.8 m/s²) and compare against threshold
        if (magnitude - SensorManager.GRAVITY_EARTH > threshold) {
            triggerAlarm()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun triggerAlarm() {
        startForegroundService(
            Intent(this, AlarmService::class.java)
                .putExtra(Constants.EXTRA_DETECTION_TYPE, "Motion")
        )
    }

    private fun buildNotification(): Notification {
        createChannel()
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_DETECTION)
            .setContentTitle("Motion Detection Active")
            .setContentText("Watching for unexpected movement…")
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        if (mgr.getNotificationChannel(Constants.CHANNEL_ID_DETECTION) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(Constants.CHANNEL_ID_DETECTION, "Detection Services",
                    NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    override fun onDestroy() { sensorManager.unregisterListener(this); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}