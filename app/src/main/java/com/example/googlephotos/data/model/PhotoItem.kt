package com.example.googlephotos.data.model

import android.net.Uri

data class PhotoItem(
    val id: String,
    val uri: Uri,
    val dateTaken: Long, // timestamp in ms
    val filename: String,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val mimeType: String = "image/jpeg",
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    val isTrash: Boolean = false,
    val albumIds: Set<String> = emptySet(),
    val location: String? = null,
    val tags: List<String> = emptyList()
) {
    val isVideo: Boolean
        get() = mimeType.startsWith("video/")
}
