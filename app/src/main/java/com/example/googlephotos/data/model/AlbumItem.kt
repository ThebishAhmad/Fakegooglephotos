package com.example.googlephotos.data.model

import android.net.Uri

data class AlbumItem(
    val id: String,
    val title: String,
    val description: String = "",
    val coverPhotoUri: Uri? = null,
    val photoCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
