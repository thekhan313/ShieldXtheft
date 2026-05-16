package com.shieldx.antitheft.viewmodel

import android.app.Application
import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldx.antitheft.services.ChargerService
import com.shieldx.antitheft.services.MotionService
import com.shieldx.antitheft.services.PocketService
import com.shieldx.antitheft.utils.AppPrefs
import com.shieldx.antitheft.utils.Constants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(private val app: Application) : AndroidViewModel(app) {

    // ─────────────────────────────────────────────────────────────
    // State — pre-loaded from SharedPreferences in init
    // This means by the time any fragment calls collect {}
    // the correct saved value is already in the flow
    // ─────────────────────────────────────────────────────────────
    private val _pocketActive  = MutableStateFlow(false)
    private val _chargerActive = MutableStateFlow(false)
    private val _motionActive  = MutableStateFlow(false)

    val pocketActive:  StateFlow<Boolean> = _pocketActive.asStateFlow()
    val chargerActive: StateFlow<Boolean> = _chargerActive.asStateFlow()
    val motionActive:  StateFlow<Boolean> = _motionActive.asStateFlow()

    init {
        // ── Read saved service states from SharedPreferences ──────
        // Called once when ViewModel is first created
        // Runs BEFORE any fragment calls collect {}
        // So the first emission the fragment sees is already correct
        loadSavedStates()
    }

    private fun loadSavedStates() {
        val prefs = app.getSharedPreferences(
            Constants.PREFS_NAME,
            android.content.Context.MODE_PRIVATE
        )
        _pocketActive.value  = prefs.getBoolean(Constants.KEY_POCKET,  false)
        _chargerActive.value = prefs.getBoolean(Constants.KEY_CHARGER, false)
        _motionActive.value  = prefs.getBoolean(Constants.KEY_MOTION,  false)
    }

    // ─────────────────────────────────────────────────────────────
    // Restore functions — now just re-reads SharedPreferences
    // Can be called from onResume() as a safety net
    // ─────────────────────────────────────────────────────────────
    fun restorePocketState(isRunning: Boolean) {
        _pocketActive.value = isRunning
    }

    fun restoreChargerState(isRunning: Boolean) {
        _chargerActive.value = isRunning
    }

    fun restoreMotionState(isRunning: Boolean) {
        _motionActive.value = isRunning
    }

    // ─────────────────────────────────────────────────────────────
    // Toggle — flips state, saves to prefs, starts/stops service
    // ─────────────────────────────────────────────────────────────
    fun togglePocket(context: android.content.Context) {
        toggle(context, _pocketActive, Constants.KEY_POCKET, PocketService::class.java)
    }

    fun toggleCharger(context: android.content.Context) {
        toggle(context, _chargerActive, Constants.KEY_CHARGER, ChargerService::class.java)
    }

    fun toggleMotion(context: android.content.Context) {
        toggle(context, _motionActive, Constants.KEY_MOTION, MotionService::class.java)
    }

    fun toggleDarkMode() {
        val current = AppCompatDelegate.getDefaultNightMode()
        AppCompatDelegate.setDefaultNightMode(
            if (current == AppCompatDelegate.MODE_NIGHT_YES)
                AppCompatDelegate.MODE_NIGHT_NO
            else
                AppCompatDelegate.MODE_NIGHT_YES
        )
    }

    private fun <T : android.app.Service> toggle(
        context: android.content.Context,
        flow: MutableStateFlow<Boolean>,
        prefKey: String,
        serviceClass: Class<T>
    ) {
        viewModelScope.launch {
            val newState = !flow.value
            flow.value   = newState

            // Save new state so next ViewModel init reads the correct value
            context.getSharedPreferences(Constants.PREFS_NAME,
                android.content.Context.MODE_PRIVATE)
                .edit()
                .putBoolean(prefKey, newState)
                .apply()

            // Start or stop service
            val intent = Intent(context, serviceClass)
            if (newState) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}