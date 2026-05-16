package com.shieldx.antitheft.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.shieldx.antitheft.services.AlarmService
import com.shieldx.antitheft.services.ChargerService
import com.shieldx.antitheft.services.MotionService
import com.shieldx.antitheft.services.PocketService
import com.shieldx.antitheft.utils.Constants

/**
 * BootReceiver — restarts services after device reboot.
 *
 * No changes to core logic; improved safety guards added.
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "com.htc.intent.action.QUICKBOOT_POWERON"
        ) return

        Log.d(TAG, "Boot completed received: $action")

        val alarmPrefs = context.getSharedPreferences(
            AlarmService.PREFS_ALARM_STATE, Context.MODE_PRIVATE
        )

        val alarmWasActive = alarmPrefs.getBoolean(AlarmService.KEY_ALARM_WAS_ACTIVE, false)
        val alarmType = alarmPrefs.getString(AlarmService.KEY_ALARM_TYPE, "Motion") ?: "Motion"

        if (alarmWasActive) {
            Log.d(TAG, "Restarting alarm service (was active before shutdown), type=$alarmType")

            // Clear the flag immediately so it doesn't loop on future boots
            alarmPrefs.edit()
                .putBoolean(AlarmService.KEY_ALARM_WAS_ACTIVE, false)
                .apply()

            startServiceSafe(context, AlarmService::class.java, alarmType)
        }

        // Restore detection services
        val servicePrefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

        if (servicePrefs.getBoolean(Constants.KEY_POCKET, false)) {
            startServiceSafe(context, PocketService::class.java)
        }
        if (servicePrefs.getBoolean(Constants.KEY_CHARGER, false)) {
            startServiceSafe(context, ChargerService::class.java)
        }
        if (servicePrefs.getBoolean(Constants.KEY_MOTION, false)) {
            startServiceSafe(context, MotionService::class.java)
        }
    }

    private fun startServiceSafe(context: Context, serviceClass: Class<*>, type: String? = null) {
        try {
            val serviceIntent = Intent(context, serviceClass).apply {
                if (type != null) putExtra(Constants.EXTRA_DETECTION_TYPE, type)
            }
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
            Log.d(TAG, "Started: ${serviceClass.simpleName}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start ${serviceClass.simpleName}: ${e.message}")
        }
    }
}