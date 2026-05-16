package com.shieldx.antitheft.viewmodel

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.shieldx.antitheft.utils.AppPrefs

class SettingsViewModel : ViewModel() {

    // AppPrefs singleton — backed by SharedPreferences
    val prefs = AppPrefs.instance

    // ── Appearance ────────────────────────────────────────────────
    fun setDarkMode(enabled: Boolean) {
        prefs.darkMode = enabled
    }

    // ── Alarm ─────────────────────────────────────────────────────
    fun setVibration(enabled: Boolean) {
        prefs.vibration = enabled
    }

    fun setFlashlight(enabled: Boolean) {
        prefs.flashlight = enabled
    }

    fun setAlarmVolume(volume: Int) {
        prefs.alarmVolume = volume.coerceIn(0, 100)
    }

    fun setAlarmToneUri(uri: String) {
        prefs.alarmToneUri = uri
    }

    // ── Sensitivity ───────────────────────────────────────────────
    fun setMotionSensitivity(value: Int) {
        prefs.motionSensitivity = value.coerceIn(1, 20)
    }

    fun setPocketSensitivity(value: Int) {
        prefs.pocketSensitivity = value.coerceIn(1, 10)
    }

    // ── System ────────────────────────────────────────────────────
    fun setAutoStart(enabled: Boolean) {
        prefs.autoStart = enabled
    }

    // ── Ringtone picker ───────────────────────────────────────────
    fun openRingtonePicker(activity: Activity) {
        val currentUri = if (prefs.alarmToneUri.isNotEmpty())
            Uri.parse(prefs.alarmToneUri)
        else
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)

        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,
                RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose alarm tone")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, currentUri)
        }
        @Suppress("DEPRECATION")
        activity.startActivityForResult(intent, 999)
    }
}