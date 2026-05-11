package com.shieldx.antitheft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shieldx.antitheft.data.local.AppDatabase
import com.shieldx.antitheft.data.model.IntruderImage
import com.shieldx.antitheft.data.repository.ImageRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ImageRepository(
        AppDatabase.getInstance(app).imageDao()
    )

    // Converts the Room Flow into a StateFlow the Fragment can collect
    val images: StateFlow<List<IntruderImage>> = repo.allImages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(image: IntruderImage) = viewModelScope.launch {
        repo.delete(image)
    }
}