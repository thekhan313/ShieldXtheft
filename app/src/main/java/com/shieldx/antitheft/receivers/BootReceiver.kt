package com.shieldx.antitheft.receivers

import android.content.*
import androidx.core.content.ContextCompat
import com.shieldx.antitheft.services.ChargerService
import com.shieldx.antitheft.services.MotionService
import com.shieldx.antitheft.services.PocketService
import com.shieldx.antitheft.utils.Constants

/**
 * Declared in AndroidManifest with RECEIVE_BOOT_COMPLETED permission.
 * Re-starts whichever services were active before the reboot.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(Constants.KEY_POCKET,  false)) startService<PocketService>(context)
        if (prefs.getBoolean(Constants.KEY_CHARGER, false)) startService<ChargerService>(context)
        if (prefs.getBoolean(Constants.KEY_MOTION,  false)) startService<MotionService>(context)
    }

    private inline fun <reified T : android.app.Service> startService(context: Context) {
        ContextCompat.startForegroundService(context, Intent(context, T::class.java))
    }
}