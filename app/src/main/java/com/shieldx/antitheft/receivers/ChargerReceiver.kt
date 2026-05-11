package com.shieldx.antitheft.receivers

import android.content.*
import com.shieldx.antitheft.services.AlarmService

/**
 * Registered dynamically inside ChargerService.
 * Fires when ACTION_POWER_DISCONNECTED is broadcast by the OS.
 */
class ChargerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_POWER_DISCONNECTED) {
            context.startForegroundService(
                Intent(context, AlarmService::class.java)
                    .putExtra("detection_type", "Charger")
            )
        }
    }
}