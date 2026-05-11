package com.shieldx.antitheft.viewmodel

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import androidx.lifecycle.ViewModel
import com.shieldx.antitheft.utils.AppPrefs

class SettingsViewModel : ViewModel() {

    val prefs = AppPrefs.instance   // singleton backed by SharedPreferences

    fun setDarkMode(enabled: Boolean)          { prefs.darkMode = enabled }
    fun setVibration(enabled: Boolean)         { prefs.vibration = enabled }
    fun setFlashlight(enabled: Boolean)        { prefs.flashlight = enabled }
    fun setAutoStart(enabled: Boolean)         { prefs.autoStart = enabled }
    fun setAlarmVolume(volume: Int)            { prefs.alarmVolume = volume }
    fun setMotionSensitivity(value: Int)       { prefs.motionSensitivity = value }
    fun setPocketSensitivity(value: Int)       { prefs.pocketSensitivity = value }

    fun openRingtonePicker(activity: Activity) {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose alarm tone")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
        }
        activity.startActivityForResult(intent, 999)
    }
}