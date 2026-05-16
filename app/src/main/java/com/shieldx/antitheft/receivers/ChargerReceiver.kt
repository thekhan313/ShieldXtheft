package com.shieldx.antitheft.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.shieldx.antitheft.services.AlarmService
import com.shieldx.antitheft.utils.Constants

/**
 * Registered dynamically inside ChargerService.
 * Fires when ACTION_POWER_DISCONNECTED is broadcast by the OS.
 */
class ChargerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action == Intent.ACTION_POWER_DISCONNECTED) {

            ContextCompat.startForegroundService(
                context,
                Intent(context, AlarmService::class.java).apply {
                    putExtra(Constants.EXTRA_DETECTION_TYPE, "Charger")
                }
            )
        }
    }
}