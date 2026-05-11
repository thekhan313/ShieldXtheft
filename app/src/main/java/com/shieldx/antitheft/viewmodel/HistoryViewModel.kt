package com.shieldx.antitheft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.AlarmEvent
import com.shieldx.antitheft.data.repository.AlarmRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HistoryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AlarmRepository(
        AppDatabase.getInstance(app).alarmDao()
    )

    val events: StateFlow<List<AlarmEvent>> = repo.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearAll() = viewModelScope.launch { repo.deleteAll() }
}