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

    // Room Flow → StateFlow
    // Automatically emits new list whenever alarm_events table changes
    val events: StateFlow<List<AlarmEvent>> = repo.allEvents
        .stateIn(
            scope            = viewModelScope,
            started          = SharingStarted.WhileSubscribed(5_000),
            initialValue     = emptyList()
        )

    // Clears all rows from alarm_events table
    fun clearAll() = viewModelScope.launch {
        repo.deleteAll()
    }
}