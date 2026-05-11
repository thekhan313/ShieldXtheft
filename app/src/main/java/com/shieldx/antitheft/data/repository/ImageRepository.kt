package com.shieldx.antitheft.data.repository

import com.shieldx.antitheft.data.local.ImageDao
import com.shieldx.antitheft.data.model.IntruderImage
import kotlinx.coroutines.flow.Flow

class ImageRepository(private val dao: ImageDao) {

    val allImages: Flow<List<IntruderImage>> = dao.getAll()

    suspend fun insert(image: IntruderImage) = dao.insert(image)

    suspend fun delete(image: IntruderImage) = dao.delete(image)
}