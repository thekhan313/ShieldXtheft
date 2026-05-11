package com.shieldx.antitheft.receivers

import android.content.*
import com.shieldx.antitheft.services.AlarmService

/**
 * Registered dynamically inside AlarmService when alarm is active.
 * Stops the alarm when the user successfully unlocks the phone.
 */
class UnlockReceiver(private val alarmService: AlarmService) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_USER_PRESENT) {
            alarmService.stopAlarm()
        }
    }
}