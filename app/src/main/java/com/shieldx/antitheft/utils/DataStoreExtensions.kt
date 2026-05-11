package com.shieldx.antitheft.utils

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

// Extension property — creates one DataStore instance per app
val Context.dataStore by preferencesDataStore(name = "shieldx_prefs")