package com.shieldx.antitheft.utils

import android.app.Notification
import android.app.Service
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log

/**
 * ServiceCompat — wraps Service.startForeground() for API 23–36.
 *
 * API breakdown:
 *   API 23-28  → startForeground(id, notification)
 *   API 29-33  → startForeground(id, notification, serviceType)
 *   API 34+    → same 3-arg call; system enforces the declared foregroundServiceType
 *
 * serviceType values used by ShieldX:
 *   FOREGROUND_SERVICE_TYPE_CAMERA          = 64   (API 29+)
 *   FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK  = 2    (API 29+)
 *   FOREGROUND_SERVICE_TYPE_SPECIAL_USE     = 1024 (API 34+)
 *
 * Pass serviceType = 0 to skip the 3-arg call (e.g. pre-API-29 path).
 */
object ServiceCompat {

    private const val TAG = "ServiceCompat"

    fun startForeground(
        service: Service,
        notificationId: Int,
        notification: Notification,
        serviceType: Int
    ) {
        try {
            if (Build.VERSION.SDK_INT >= 29 && serviceType != 0) {
                service.startForeground(notificationId, notification, serviceType)
                Log.d(TAG, "startForeground API 29+ — serviceType=$serviceType")
            } else {
                service.startForeground(notificationId, notification)
                Log.d(TAG, "startForeground API 23-28 (no serviceType)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "startForeground failed (${e.javaClass.simpleName}): ${e.message}")
            // Last-resort fallback — no serviceType
            try {
                service.startForeground(notificationId, notification)
                Log.d(TAG, "startForeground fallback succeeded")
            } catch (ex: Exception) {
                Log.e(TAG, "startForeground fallback also failed: ${ex.message}")
            }
        }
    }
}