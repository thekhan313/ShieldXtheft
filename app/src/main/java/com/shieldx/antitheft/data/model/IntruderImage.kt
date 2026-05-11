package com.shieldx.antitheft.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intruder_images")
data class IntruderImage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val imagePath: String,        // Absolute path to file on device
    val capturedAt: String,       // ISO date-time string
    val detectionType: String     // "Pocket", "Charger", "Motion"
)