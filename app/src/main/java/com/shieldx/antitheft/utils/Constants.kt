package com.shieldx.antitheft.utils

object Constants {
    const val CHANNEL_ID_DETECTION  = "shieldx_detection"
    const val CHANNEL_ID_ALARM      = "shieldx_alarm"
    const val NOTIF_ID_POCKET       = 101
    const val NOTIF_ID_MOTION       = 102
    const val NOTIF_ID_CHARGER      = 103
    const val NOTIF_ID_ALARM        = 200
    const val SPLASH_DURATION_MS = 2500L
    const val EXTRA_DETECTION_TYPE  = "detection_type"
    const val EXTRA_SENSITIVITY     = "sensitivity"
    const val PREFS_NAME            = "shieldx_prefs"
    const val KEY_POCKET            = "pocket_active"
    const val KEY_CHARGER           = "charger_active"
    const val KEY_MOTION            = "motion_active"

    // Intent actions for AlarmService
    const val ACTION_START_ALARM    = "com.shieldx.ACTION_START_ALARM"
    const val ACTION_STOP_ALARM     = "com.shieldx.ACTION_STOP_ALARM"
}