package com.shieldx.antitheft

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.shieldx.antitheft.utils.AppPrefs


class ShieldXApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppPrefs.init(this)

        // Apply saved dark mode preference
        val isDark = AppPrefs.instance.darkMode
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}