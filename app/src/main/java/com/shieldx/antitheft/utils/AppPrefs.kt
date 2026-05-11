package com.shieldx.antitheft.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Singleton wrapper around SharedPreferences.
 * Must call init(context) once from ShieldXApp.onCreate().
 */
class AppPrefs private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("shieldx_settings", Context.MODE_PRIVATE)

    var darkMode:           Boolean by BoolPref(prefs, "dark_mode",           false)
    var vibration:          Boolean by BoolPref(prefs, "vibration",           true)
    var flashlight:         Boolean by BoolPref(prefs, "flashlight",          false)
    var autoStart:          Boolean by BoolPref(prefs, "auto_start",          false)
    var alarmVolume:        Int     by IntPref (prefs, "alarm_volume",        80)
    var motionSensitivity:  Int     by IntPref (prefs, "motion_sensitivity",  12)
    var pocketSensitivity:  Int     by IntPref (prefs, "pocket_sensitivity",  5)

    companion object {
        lateinit var instance: AppPrefs
            private set

        fun init(context: Context) {
            if (!::instance.isInitialized) instance = AppPrefs(context)
        }
    }
}

// Property delegates to reduce SharedPreferences boilerplate
class BoolPref(private val p: SharedPreferences, private val key: String, private val def: Boolean) {
    operator fun getValue(t: Any?, prop: Any?) = p.getBoolean(key, def)
    operator fun setValue(t: Any?, prop: Any?, v: Boolean) = p.edit().putBoolean(key, v).apply()
}

class IntPref(private val p: SharedPreferences, private val key: String, private val def: Int) {
    operator fun getValue(t: Any?, prop: Any?) = p.getInt(key, def)
    operator fun setValue(t: Any?, prop: Any?, v: Int) = p.edit().putInt(key, v).apply()
}