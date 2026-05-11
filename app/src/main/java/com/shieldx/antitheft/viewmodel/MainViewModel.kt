package com.shieldx.antitheft.viewmodel

import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModel
import com.shieldx.antitheft.utils.AppPrefs

class MainViewModel : ViewModel() {
    fun toggleDarkMode() {
        val current = AppCompatDelegate.getDefaultNightMode()
        if (current == AppCompatDelegate.MODE_NIGHT_YES) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            AppPrefs.instance.darkMode = false
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            AppPrefs.instance.darkMode = true
        }
    }
}