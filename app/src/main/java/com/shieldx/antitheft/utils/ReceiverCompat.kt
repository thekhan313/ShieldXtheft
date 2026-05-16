package com.shieldx.antitheft.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.Build

object ReceiverCompat {

    /**
     * Registers a receiver with the correct exported flag.
     *
     * IMPORTANT: System-protected broadcasts (ACTION_USER_PRESENT,
     * ACTION_SHUTDOWN, ACTION_POWER_DISCONNECTED, etc.) are sent by
     * the OS itself — they MUST use RECEIVER_EXPORTED on API 33+,
     * otherwise the system silently drops them.
     *
     * Only use exported=false for broadcasts your own app sends.
     */
    fun registerReceiver(
        context: Context,
        receiver: BroadcastReceiver,
        filter: IntentFilter,
        exported: Boolean
    ) {
        if (Build.VERSION.SDK_INT >= 33) {
            val flag = if (exported) {
                Context.RECEIVER_EXPORTED       // = 0x2
            } else {
                Context.RECEIVER_NOT_EXPORTED   // = 0x4
            }
            context.registerReceiver(receiver, filter, flag)
        } else {
            context.registerReceiver(receiver, filter)
        }
    }
}