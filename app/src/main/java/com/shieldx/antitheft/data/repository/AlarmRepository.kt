package com.shieldx.antitheft.data.repository

import com.shieldx.antitheft.data.local.AlarmDao
import com.shieldx.antitheft.data.model.AlarmEvent
import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val dao: AlarmDao) {

    val allEvents: Flow<List<AlarmEvent>> = dao.getAll()

    suspend fun insert(event: AlarmEvent) = dao.insert(event)

    suspend fun deleteAll() = dao.deleteAll()
}