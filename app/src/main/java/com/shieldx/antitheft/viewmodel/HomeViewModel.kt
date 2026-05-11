package com.shieldx.antitheft.viewmodel

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shieldx.antitheft.services.ChargerService
import com.shieldx.antitheft.services.MotionService
import com.shieldx.antitheft.services.PocketService
import com.shieldx.antitheft.utils.dataStore
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {

    // Keys for DataStore persistence
    companion object {
        val KEY_POCKET  = booleanPreferencesKey("pocket_active")
        val KEY_CHARGER = booleanPreferencesKey("charger_active")
        val KEY_MOTION  = booleanPreferencesKey("motion_active")
    }

    // StateFlows exposed to the UI
    private val _pocketActive  = MutableStateFlow(false)
    private val _chargerActive = MutableStateFlow(false)
    private val _motionActive  = MutableStateFlow(false)

    val pocketActive:  StateFlow<Boolean> = _pocketActive.asStateFlow()
    val chargerActive: StateFlow<Boolean> = _chargerActive.asStateFlow()
    val motionActive:  StateFlow<Boolean> = _motionActive.asStateFlow()

    fun togglePocket(context: Context) = toggle(context, _pocketActive, KEY_POCKET,
        PocketService::class.java)

    fun toggleCharger(context: Context) = toggle(context, _chargerActive, KEY_CHARGER,
        ChargerService::class.java)

    fun toggleMotion(context: Context) = toggle(context, _motionActive, KEY_MOTION,
        MotionService::class.java)

    fun toggleDarkMode() { /* delegate to AppCompatDelegate.setDefaultNightMode */ }

    private fun <T : android.app.Service> toggle(
        context: Context,
        flow: MutableStateFlow<Boolean>,
        key: androidx.datastore.preferences.core.Preferences.Key<Boolean>,
        serviceClass: Class<T>
    ) {
        viewModelScope.launch {
            val newState = !flow.value
            flow.value = newState
            context.dataStore.edit { it[key] = newState }
            val intent = Intent(context, serviceClass)
            if (newState) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}