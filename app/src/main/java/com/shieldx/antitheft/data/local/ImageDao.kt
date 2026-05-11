package com.shieldx.antitheft.data.local

import androidx.room.*
import com.shieldx.antitheft.data.model.IntruderImage
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageDao {
    @Query("SELECT * FROM intruder_images ORDER BY id DESC")
    fun getAll(): Flow<List<IntruderImage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(image: IntruderImage)

    @Delete
    suspend fun delete(image: IntruderImage)
}