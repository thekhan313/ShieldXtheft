package com.shieldx.antitheft.services

import android.app.*
import android.content.*
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.receivers.ChargerReceiver
import com.shieldx.antitheft.utils.Constants

class ChargerService : Service() {

    private val chargerReceiver = ChargerReceiver()

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Constants.NOTIF_ID_CHARGER, buildNotification())
        val filter = IntentFilter(Intent.ACTION_POWER_DISCONNECTED)
        registerReceiver(chargerReceiver, filter)
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        createChannel()
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_DETECTION)
            .setContentTitle("Charger Detection Active")
            .setContentText("Alert if charger is removed…")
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

    override fun onDestroy() { unregisterReceiver(chargerReceiver); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null
}