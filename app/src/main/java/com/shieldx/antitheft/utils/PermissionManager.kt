package com.shieldx.antitheft.utils

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

/**
 * PermissionManager — handles all runtime + special permissions for API 23–36.
 *
 * KEY CHANGES vs original:
 *  • Overlay (SYSTEM_ALERT_WINDOW) is only requested on API 23–26.
 *    On API 27+ AlarmActivity uses showWhenLocked/setShowWhenLocked instead.
 *  • Added USE_FULL_SCREEN_INTENT check for API 34+.
 *  • allPermissionsGranted() updated to match.
 */
class PermissionManager(
    private val context: Context,
    private val fragment: Fragment
) {

    companion object {
        private const val TAG = "PermissionManager"

        const val RC_NOTIFICATIONS = 1001
        const val RC_CAMERA        = 1002
        const val RC_STORAGE       = 1003
        const val RC_ALL           = 1004

        fun getVersionDescription(): String = when {
            Build.VERSION.SDK_INT >= 35 -> "Android 15/16 (API ${Build.VERSION.SDK_INT})"
            Build.VERSION.SDK_INT == 34 -> "Android 14 (API 34)"
            Build.VERSION.SDK_INT == 33 -> "Android 13 (API 33)"
            Build.VERSION.SDK_INT == 32 -> "Android 12L (API 32)"
            Build.VERSION.SDK_INT == 31 -> "Android 12 (API 31)"
            Build.VERSION.SDK_INT == 30 -> "Android 11 (API 30)"
            Build.VERSION.SDK_INT == 29 -> "Android 10 (API 29)"
            Build.VERSION.SDK_INT == 28 -> "Android 9 (API 28)"
            Build.VERSION.SDK_INT == 27 -> "Android 8.1 (API 27)"
            Build.VERSION.SDK_INT == 26 -> "Android 8.0 (API 26)"
            else                        -> "Below Android 8 (API ${Build.VERSION.SDK_INT})"
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Public API
    // ─────────────────────────────────────────────────────────────

    /**
     * Walks through every required permission in priority order and
     * requests the first missing one.  Calls onResult(true) only when
     * everything is satisfied.
     */
    fun checkAndRequestAll(onResult: (Boolean) -> Unit) {
        Log.d(TAG, "Checking permissions for ${getVersionDescription()}")

        // 1. Runtime permissions (CAMERA, POST_NOTIFICATIONS, storage…)
        val missing = getMissingPermissions()
        if (missing.isNotEmpty()) {
            val runtimePerms = missing.filter { isRuntimePermission(it) }
            if (runtimePerms.isNotEmpty()) {
                fragment.requestPermissions(runtimePerms.toTypedArray(), RC_ALL)
            }
            onResult(false)
            return
        }

        // 2. Battery optimisation
        if (!isIgnoringBatteryOptimizations()) {
            requestIgnoreBatteryOptimization()
            onResult(false)
            return
        }

        // 3. Exact alarm (API 31+)
        if (Build.VERSION.SDK_INT >= 31 && !hasExactAlarmPermission()) {
            requestExactAlarmPermission()
            onResult(false)
            return
        }

        // 4. Overlay — ONLY needed on API 23–26.
        //    On API 27+ AlarmActivity uses showWhenLocked / setShowWhenLocked.
        if (Build.VERSION.SDK_INT in 23..26 && !hasOverlayPermission()) {
            requestOverlayPermission()
            onResult(false)
            return
        }

        // 5. Full-screen intent (API 34+)
        if (Build.VERSION.SDK_INT >= 34 && !hasFullScreenIntentPermission()) {
            requestFullScreenIntentPermission()
            onResult(false)
            return
        }

        onResult(true)
    }

    /** Returns true only when every permission / special grant is satisfied. */
    fun allPermissionsGranted(): Boolean {
        if (getMissingPermissions().isNotEmpty()) return false
        if (!isIgnoringBatteryOptimizations()) return false
        if (Build.VERSION.SDK_INT >= 31 && !hasExactAlarmPermission()) return false
        // Overlay only required on API 23–26
        if (Build.VERSION.SDK_INT in 23..26 && !hasOverlayPermission()) return false
        // Full-screen intent required on API 34+
        if (Build.VERSION.SDK_INT >= 34 && !hasFullScreenIntentPermission()) return false
        return true
    }

    /** Returns list of standard runtime permissions that are not yet granted. */
    fun getMissingPermissions(): List<String> {
        return getRequiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Individual permission checks
    // ─────────────────────────────────────────────────────────────

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

    fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun hasExactAlarmPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /**
     * Overlay permission.
     * On API 23–26 this is needed to show the alarm over the lock screen.
     * On API 27+ we use Activity.setShowWhenLocked() instead — no overlay needed.
     */
    fun hasOverlayPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= 23) Settings.canDrawOverlays(context) else true

    /**
     * USE_FULL_SCREEN_INTENT must be explicitly granted by the user on API 34+.
     */
    fun hasFullScreenIntentPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.canUseFullScreenIntent()
    }

    // ─────────────────────────────────────────────────────────────
    // Permission request launchers
    // ─────────────────────────────────────────────────────────────

    fun requestIgnoreBatteryOptimization() {
        try {
            fragment.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Battery optimisation request failed: ${e.message}")
            // Fallback to general battery settings
            try {
                fragment.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (ex: Exception) {
                Log.e(TAG, "Battery optimisation fallback failed: ${ex.message}")
            }
        }
    }

    fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT < 31) return
        try {
            fragment.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Exact alarm permission request failed: ${e.message}")
        }
    }

    /** Only call on API 23–26. */
    fun requestOverlayPermission() {
        if (Build.VERSION.SDK_INT < 23) return
        try {
            fragment.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Overlay permission request failed: ${e.message}")
        }
    }

    /** Only call on API 34+. */
    fun requestFullScreenIntentPermission() {
        if (Build.VERSION.SDK_INT < 34) return
        try {
            fragment.startActivity(
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Full-screen intent permission request failed: ${e.message}")
        }
    }

    fun openNotificationSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= 26) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }
            fragment.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Notification settings error: ${e.message}")
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Status helpers
    // ─────────────────────────────────────────────────────────────

    fun getPermissionStatusSummary(): String {
        val sb = StringBuilder()
        sb.appendLine("Android: ${getVersionDescription()}")
        sb.appendLine("Camera: ${tick(hasCameraPermission())}")
        sb.appendLine("Notifications: ${tick(hasNotificationPermission())}")
        sb.appendLine("Battery Optimization ignored: ${tick(isIgnoringBatteryOptimizations())}")
        if (Build.VERSION.SDK_INT in 23..26) {
            sb.appendLine("Overlay (needed ≤ API 26): ${tick(hasOverlayPermission())}")
        } else {
            sb.appendLine("Overlay: N/A (API 27+ uses showWhenLocked)")
        }
        if (Build.VERSION.SDK_INT >= 31) {
            sb.appendLine("Exact Alarm: ${tick(hasExactAlarmPermission())}")
        }
        if (Build.VERSION.SDK_INT >= 34) {
            sb.appendLine("Full-Screen Intent: ${tick(hasFullScreenIntentPermission())}")
        }
        sb.appendLine("Foreground Service: ✓ (manifest permission)")
        return sb.toString().trim()
    }

    // ─────────────────────────────────────────────────────────────
    // Internal helpers
    // ─────────────────────────────────────────────────────────────

    /**
     * Returns the list of standard (manifest-declared) runtime permissions
     * required for the current API level.
     *
     * NOTE: FOREGROUND_SERVICE_* permissions are install-time, not runtime —
     * they are declared in the manifest but never requested at runtime.
     */
    fun getRequiredPermissions(): List<String> {
        val permissions = mutableListOf<String>()
        val sdk = Build.VERSION.SDK_INT

        permissions.add(Manifest.permission.CAMERA)
        permissions.add(Manifest.permission.VIBRATE)

        when {
            sdk >= 34 -> {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
                // FOREGROUND_SERVICE_* are install-time only; skip here
            }
            sdk >= 33 -> {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        when {
            sdk < 29  -> {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            sdk <= 32 -> {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        return permissions
    }

    /**
     * Returns true for permissions that must be requested at runtime.
     * Install-time foreground-service permissions are excluded.
     */
    private fun isRuntimePermission(permission: String): Boolean {
        return permission !in setOf(
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
            "android.permission.FOREGROUND_SERVICE_CAMERA",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"
        )
    }

    private fun tick(granted: Boolean) = if (granted) "✓" else "✗"
}