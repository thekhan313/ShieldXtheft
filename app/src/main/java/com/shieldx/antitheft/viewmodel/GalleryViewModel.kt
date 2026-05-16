package com.shieldx.antitheft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.data.repository.ImageRepository
import com.shieldx.antitheft.utils.GalleryExportUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ImageRepository(
        AppDatabase.getInstance(app).imageDao()
    )

    val images: StateFlow<List<IntruderImage>> = repo.allImages
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    // Export result — true = success, false = failed, null = idle
    private val _exportResult = MutableStateFlow<Boolean?>(null)
    val exportResult: StateFlow<Boolean?> = _exportResult.asStateFlow()

    fun delete(image: IntruderImage) = viewModelScope.launch {
        repo.delete(image)
    }

    fun saveToGallery(image: IntruderImage) = viewModelScope.launch {
        val success = GalleryExportUtils.saveToGallery(
            getApplication(),
            image.imagePath
        )
        _exportResult.value = success
    }

    fun resetExportResult() {
        _exportResult.value = null
    }
}