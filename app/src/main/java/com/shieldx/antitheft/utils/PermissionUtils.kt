package com.shieldx.antitheft.utils

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Lightweight static utility used from Activities (not Fragments).
 *
 * KEY CHANGES vs original:
 *  • Overlay only requested on API 23–26; API 27+ uses showWhenLocked.
 *  • Added USE_FULL_SCREEN_INTENT request for API 34+.
 *  • hasMinimumPermissions() updated to match.
 */
object PermissionUtils {

    private const val TAG = "PermissionUtils"
    private const val REQUEST_CODE = 100

    // ─────────────────────────────────────────────────────────────
    // Bulk request helper (called from Activity.onCreate / onResume)
    // ─────────────────────────────────────────────────────────────

    fun requestAllPermissions(activity: Activity) {
        val permissions = mutableListOf<String>()

        // Camera
        if (!isGranted(activity, Manifest.permission.CAMERA)) {
            permissions.add(Manifest.permission.CAMERA)
        }

        // Notifications (API 33+)
        if (Build.VERSION.SDK_INT >= 33) {
            if (!isGranted(activity, Manifest.permission.POST_NOTIFICATIONS)) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Storage (API ≤ 32)
        if (Build.VERSION.SDK_INT < 29) {
            if (!isGranted(activity, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            if (!isGranted(activity, Manifest.permission.READ_EXTERNAL_STORAGE))
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else if (Build.VERSION.SDK_INT <= 32) {
            if (!isGranted(activity, Manifest.permission.READ_EXTERNAL_STORAGE))
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                permissions.toTypedArray(),
                REQUEST_CODE
            )
        }

        // Battery optimisation (API 23+)
        if (Build.VERSION.SDK_INT >= 23) {
            val pm = activity.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(activity.packageName)) {
                try {
                    activity.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${activity.packageName}")
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Battery optimisation intent failed: ${e.message}")
                    try {
                        activity.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    } catch (ex: Exception) {
                        Log.e(TAG, "Battery optimisation fallback failed: ${ex.message}")
                    }
                }
            }
        }

        // ── Overlay: ONLY API 23–26 ────────────────────────────
        // API 27+ → AlarmActivity uses setShowWhenLocked() which needs NO overlay.
        if (Build.VERSION.SDK_INT in 23..26) {
            if (!Settings.canDrawOverlays(activity)) {
                try {
                    activity.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${activity.packageName}")
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Overlay permission intent failed: ${e.message}")
                }
            }
        }

        // ── Full-screen intent: API 34+ ────────────────────────
        if (Build.VERSION.SDK_INT >= 34) {
            val nm = activity.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.canUseFullScreenIntent()) {
                try {
                    activity.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:${activity.packageName}")
                        )
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Full-screen intent permission intent failed: ${e.message}")
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Minimum-permissions gate (used before enabling features)
    // ─────────────────────────────────────────────────────────────

    fun hasMinimumPermissions(context: Context): Boolean {
        val cameraOk = isGranted(context, Manifest.permission.CAMERA)

        val notifOk = if (Build.VERSION.SDK_INT >= 33) {
            isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else true

        // Overlay only needed on API 23–26
        val overlayOk = if (Build.VERSION.SDK_INT in 23..26) {
            Settings.canDrawOverlays(context)
        } else true

        // Full-screen intent needed on API 34+
        val fsiOk = if (Build.VERSION.SDK_INT >= 34) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.canUseFullScreenIntent()
        } else true

        return cameraOk && notifOk && overlayOk && fsiOk
    }

    // ─────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────

    private fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
}