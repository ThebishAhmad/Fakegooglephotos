package com.example.googlephotos.data.model

import android.net.Uri

data class MemoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverPhotoUri: Uri,
    val photoIds: List<String>
)
