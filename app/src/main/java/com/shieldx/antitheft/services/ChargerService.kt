package com.shieldx.antitheft.services

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.shieldx.antitheft.R
import com.shieldx.antitheft.utils.Constants
import com.shieldx.antitheft.utils.LockStateUtils
import com.shieldx.antitheft.utils.ServiceCompat

class ChargerService : Service() {

    private val chargerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {

            if (intent.action != Intent.ACTION_POWER_DISCONNECTED) return

            if (LockStateUtils.isPhoneLocked(context) ||
                LockStateUtils.isScreenOff(context)) {

                val alarmIntent = Intent(context, AlarmService::class.java).apply {
                    putExtra(Constants.EXTRA_DETECTION_TYPE, "Charger")
                }

                context.startForegroundService(alarmIntent)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        ServiceCompat.startForeground(
            service = this,
            notificationId = Constants.NOTIF_ID_CHARGER,
            notification = buildNotification(),
            serviceType = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        val filter = IntentFilter(Intent.ACTION_POWER_DISCONNECTED)

        registerReceiver(
            chargerReceiver,
            filter
        )

        return START_STICKY
    }

    private fun buildNotification(): Notification {
        createChannel()
        return NotificationCompat.Builder(this, Constants.CHANNEL_ID_DETECTION)
            .setContentTitle("Charger Detection Active")
            .setContentText("Monitoring — alarm triggers when phone is locked")
            .setSmallIcon(R.drawable.ic_shield_notification)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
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
        runCatching { unregisterReceiver(chargerReceiver) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}