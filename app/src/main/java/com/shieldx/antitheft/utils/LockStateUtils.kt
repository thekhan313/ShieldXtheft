package com.shieldx.antitheft.utils

import android.app.KeyguardManager
import android.content.Context

object LockStateUtils {

    /**
     * Returns true if the phone is currently locked
     * (screen off OR lock screen showing).
     *
     * Called by PocketService, MotionService, ChargerService
     * before deciding to trigger the alarm.
     */
    fun isPhoneLocked(context: Context): Boolean {
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE)
                as KeyguardManager
        return keyguard.isKeyguardLocked
    }

    /**
     * Returns true if the screen is currently off.
     * Used as a secondary check alongside isKeyguardLocked.
     */
    fun isScreenOff(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE)
                as android.os.PowerManager
        return !power.isInteractive
    }
}