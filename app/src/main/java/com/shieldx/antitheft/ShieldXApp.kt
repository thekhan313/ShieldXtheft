package com.shieldx.antitheft

import android.app.Application
import com.shieldx.antitheft.utils.AppPrefs

// No @HiltAndroidApp — we removed Hilt
class ShieldXApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppPrefs.init(this)
    }
}