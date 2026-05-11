package com.shieldx.antitheft.data.local


import androidx.room.*
import com.shieldx.antitheft.data.model.AlarmEvent
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarm_events ORDER BY id DESC")
    fun getAll(): Flow<List<AlarmEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: AlarmEvent)

    @Query("DELETE FROM alarm_events")
    suspend fun deleteAll()
}