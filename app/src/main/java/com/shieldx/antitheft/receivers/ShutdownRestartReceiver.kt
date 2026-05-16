package com.shieldx.antitheft.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.shieldx.antitheft.services.AlarmService

/**
 * ShutdownRestartReceiver — persists alarm state when the device shuts down.
 *
 * KEY FIX:
 *  • Removed startForegroundService() call during shutdown — Android kills
 *    any newly started service immediately during shutdown, and on API 31+
 *    it throws a ForegroundServiceStartNotAllowedException.
 *  • The BootReceiver reads the persisted state after the next boot and
 *    restarts the alarm service if it was active.
 *
 *  MANIFEST FIX:
 *  • Action was "android.intent.action.ACTION_SHUTDOWN" (wrong — extra "ACTION_").
 *    Correct action is "android.intent.action.SHUTDOWN". Fixed in manifest.
 */
class ShutdownRestartReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ShutdownReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SHUTDOWN,
            "android.intent.action.REBOOT",
            "android.intent.action.QUICKBOOT_POWEROFF" -> {

                Log.d(TAG, "Shutdown/reboot detected — persisting alarm state")

                val prefs = context.getSharedPreferences(
                    AlarmService.PREFS_ALARM_STATE,
                    Context.MODE_PRIVATE
                )

                // Only mark alarm as "was active" if it is actually running right now
                val alarmWasRunning = AlarmService.isAlarmRunning
                val existingType = prefs.getString(
                    AlarmService.KEY_ALARM_TYPE, "Motion"
                ) ?: "Motion"

                prefs.edit()
                    .putBoolean(AlarmService.KEY_ALARM_WAS_ACTIVE, alarmWasRunning)
                    .putString(AlarmService.KEY_ALARM_TYPE, existingType)
                    .apply()

                Log.d(TAG, "Saved: alarmWasActive=$alarmWasRunning, type=$existingType")

                // ✅ DO NOT call startForegroundService() here.
                //    Android terminates services immediately during shutdown.
                //    BootReceiver will restart the alarm on next boot.
            }
        }
    }
}