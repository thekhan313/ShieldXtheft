package com.shieldx.antitheft.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarm_events")
data class AlarmEvent(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val detectionType: String,   // "Pocket", "Charger", "Motion"
    val date: String,            // e.g. "2024-11-01"
    val time: String,            // e.g. "14:32"
    val status: String = "Triggered"
)