package com.shieldx.antitheft.utils

import android.content.Context
import android.content.SharedPreferences

class AppPrefs constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("shieldx_settings", Context.MODE_PRIVATE)

    var darkMode:           Boolean by BoolPref(prefs, "dark_mode",           false)
    var vibration:          Boolean by BoolPref(prefs, "vibration",           true)
    var flashlight:         Boolean by BoolPref(prefs, "flashlight",          false)
    var autoStart:          Boolean by BoolPref(prefs, "auto_start",          false)
    var alarmVolume:        Int     by IntPref (prefs, "alarm_volume",        80)
    var motionSensitivity:  Int     by IntPref (prefs, "motion_sensitivity",  12)
    var pocketSensitivity:  Int     by IntPref (prefs, "pocket_sensitivity",  5)

    // ── New field — saves selected alarm tone URI ─────────────────
    var alarmToneUri:       String  by StringPref(prefs, "alarm_tone_uri",   "")

    var onboardingComplete: Boolean by BoolPref(
        prefs,
        "onboarding_complete",
        false
    )
    companion object {
        @Volatile private var _instance: AppPrefs? = null
        val instance: AppPrefs get() = _instance
            ?: error("AppPrefs not initialised — call AppPrefs.init(context) first")

        fun init(context: Context) {
            if (_instance == null) {
                synchronized(this) {
                    if (_instance == null) {
                        _instance = AppPrefs(context.applicationContext)
                    }
                }
            }
        }
    }
}


// ── Property delegates ────────────────────────────────────────────

class BoolPref(
    private val p: SharedPreferences,
    private val key: String,
    private val def: Boolean
) {
    operator fun getValue(t: Any?, prop: Any?): Boolean = p.getBoolean(key, def)
    operator fun setValue(t: Any?, prop: Any?, v: Boolean) =
        p.edit().putBoolean(key, v).apply()
}

class IntPref(
    private val p: SharedPreferences,
    private val key: String,
    private val def: Int
) {
    operator fun getValue(t: Any?, prop: Any?): Int = p.getInt(key, def)
    operator fun setValue(t: Any?, prop: Any?, v: Int) =
        p.edit().putInt(key, v).apply()
}

class StringPref(
    private val p: SharedPreferences,
    private val key: String,
    private val def: String
) {
    operator fun getValue(t: Any?, prop: Any?): String =
        p.getString(key, def) ?: def
    operator fun setValue(t: Any?, prop: Any?, v: String) =
        p.edit().putString(key, v).apply()
}