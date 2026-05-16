package com.shieldx.antitheft.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.shieldx.antitheft.services.AlarmService
import com.shieldx.antitheft.utils.Constants

/**
 * Standalone fallback receiver for ACTION_USER_PRESENT.
 *
 * Sends STOP command safely to AlarmService.
 */
class UnlockReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {

        if (intent.action != Intent.ACTION_USER_PRESENT) return

        val stopIntent = Intent(context, AlarmService::class.java).apply {
            action = Constants.ACTION_STOP_ALARM
        }

        ContextCompat.startForegroundService(context, stopIntent)
    }
}