package com.example.googlephotos.data.repository

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.googlephotos.data.model.AlbumItem
import com.example.googlephotos.data.model.MemoryItem
import com.example.googlephotos.data.model.PhotoItem
import com.example.googlephotos.data.storage.AuthorizedPhotoDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PhotoRepository(
    private val context: Context,
    private val db: AuthorizedPhotoDatabase = AuthorizedPhotoDatabase.getInstance(context),
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    private val _photos = MutableStateFlow<List<PhotoItem>>(emptyList())
    val photos: StateFlow<List<PhotoItem>> = _photos.asStateFlow()

    private val _albums = MutableStateFlow<List<AlbumItem>>(emptyList())
    val albums: StateFlow<List<AlbumItem>> = _albums.asStateFlow()

    private val _memories = MutableStateFlow<List<MemoryItem>>(emptyList())
    val memories: StateFlow<List<MemoryItem>> = _memories.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        scope.launch {
            val allPhotos = db.getAllAuthorizedPhotos()
            _photos.value = allPhotos

            val allAlbums = db.getAllAlbums()
            _albums.value = allAlbums

            computeMemories(allPhotos)
        }
    }

    suspend fun importPhotos(uris: List<Uri>, contentResolver: ContentResolver): Int = withContext(Dispatchers.IO) {
        val photosDir = java.io.File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }
        val newItems = mutableListOf<PhotoItem>()
        for (uri in uris) {
            try {
                // Try to take persistable URI permission if applicable
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Ignore if not a persistable document Uri
                }

                // Extract filename and size
                var filename = "IMG_${System.currentTimeMillis()}.jpg"
                var sizeBytes = 0L
                var dateTaken = System.currentTimeMillis()
                val mimeType = contentResolver.getType(uri) ?: "image/jpeg"

                val cursor = contentResolver.query(uri, null, null, null, null)
                cursor?.use {
                    if (it.moveToFirst()) {
                        val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = it.getColumnIndex(android.provider.OpenableColumns.SIZE)
                        val dateTakenIndex = it.getColumnIndex("datetaken") // MediaStore.MediaColumns.DATE_TAKEN
                        val lastModifiedIndex = it.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                        val dateModifiedIndex = it.getColumnIndex(android.provider.MediaStore.MediaColumns.DATE_MODIFIED)
                        val dateAddedIndex = it.getColumnIndex(android.provider.MediaStore.MediaColumns.DATE_ADDED)

                        if (nameIndex != -1) {
                            val name = it.getString(nameIndex)
                            if (!name.isNullOrBlank()) filename = name
                        }
                        if (sizeIndex != -1) {
                            sizeBytes = it.getLong(sizeIndex)
                        }

                        // Date Extraction Priority:
                        // 1. MediaStore DATE_TAKEN
                        // 2. DocumentFile lastModified
                        // 3. MediaStore DATE_MODIFIED
                        // 4. MediaStore DATE_ADDED
                        try {
                            var tempDate = 0L
                            if (dateTakenIndex != -1 && !it.isNull(dateTakenIndex)) {
                                val dt = it.getLong(dateTakenIndex)
                                if (dt > 0) tempDate = dt
                            }
                            
                            if (tempDate <= 0L) {
                                val docFile = androidx.documentfile.provider.DocumentFile.fromSingleUri(context, uri)
                                val lastMod = docFile?.lastModified() ?: 0L
                                if (lastMod > 0) tempDate = lastMod
                            }
                            
                            if (tempDate <= 0L && dateModifiedIndex != -1 && !it.isNull(dateModifiedIndex)) {
                                val dm = it.getLong(dateModifiedIndex)
                                if (dm > 0) tempDate = dm * 1000L
                            }
                            
                            if (tempDate <= 0L && dateAddedIndex != -1 && !it.isNull(dateAddedIndex)) {
                                val da = it.getLong(dateAddedIndex)
                                if (da > 0) tempDate = da * 1000L
                            }
                            
                            if (tempDate > 0L) {
                                dateTaken = tempDate
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                val id = UUID.randomUUID().toString()
                val ext = when {
                    mimeType.contains("png") -> "png"
                    mimeType.contains("webp") -> "webp"
                    mimeType.contains("gif") -> "gif"
                    mimeType.contains("mp4") -> "mp4"
                    else -> "jpg"
                }
                val localFile = java.io.File(photosDir, "photo_${id}.$ext")

                var finalUri = uri
                var finalSize = sizeBytes
                try {
                    contentResolver.openInputStream(uri)?.use { input ->
                        localFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (localFile.exists() && localFile.length() > 0) {
                        finalUri = Uri.fromFile(localFile)
                        finalSize = localFile.length()
                        
                        // Try to read Exif date
                        try {
                            val exif = android.media.ExifInterface(localFile.absolutePath)
                            val datetime = exif.getAttribute(android.media.ExifInterface.TAG_DATETIME_ORIGINAL)
                                ?: exif.getAttribute(android.media.ExifInterface.TAG_DATETIME)
                            if (datetime != null) {
                                val format = java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.US)
                                val date = format.parse(datetime)
                                if (date != null) {
                                    dateTaken = date.time
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                val photo = PhotoItem(
                    id = id,
                    uri = finalUri,
                    dateTaken = dateTaken,
                    filename = filename,
                    sizeBytes = finalSize,
                    mimeType = mimeType,
                    isFavorite = false,
                    tags = generateTags(filename, mimeType)
                )
                newItems.add(photo)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (newItems.isNotEmpty()) {
            db.insertOrUpdatePhotos(newItems)
            
            val folderNames = listOf("Camera", "Screenshots", "Whatsapp Images", "Downloads")
            val existingAlbums = db.getAllAlbums()
            val albumMap = mutableMapOf<String, String>()
            
            for (name in folderNames) {
                val album = existingAlbums.find { it.title == name }
                if (album != null) {
                    albumMap[name] = album.id
                } else {
                    val newId = UUID.randomUUID().toString()
                    val newAlbum = AlbumItem(
                        id = newId,
                        title = name,
                        description = "",
                        coverPhotoUri = null,
                        photoCount = 0,
                        createdAt = System.currentTimeMillis()
                    )
                    db.insertAlbum(newAlbum)
                    albumMap[name] = newId
                }
            }
            
            val photosByFolder = mutableMapOf<String, MutableList<String>>()
            for (photo in newItems) {
                val randomFolder = folderNames.random()
                photosByFolder.getOrPut(randomFolder) { mutableListOf() }.add(photo.id)
            }
            
            for ((folderName, photoIds) in photosByFolder) {
                val albumId = albumMap[folderName]
                if (albumId != null) {
                    db.addPhotosToAlbum(albumId, photoIds)
                    // If this is the first batch, update the cover photo
                    val currentAlbumPhotos = db.getPhotosForAlbum(albumId)
                    if (currentAlbumPhotos.isNotEmpty()) {
                        val coverUri = currentAlbumPhotos.first().uri
                        val updatedAlbum = AlbumItem(
                            id = albumId,
                            title = folderName,
                            description = "",
                            coverPhotoUri = coverUri,
                            photoCount = currentAlbumPhotos.size,
                            createdAt = System.currentTimeMillis()
                        )
                        db.insertAlbum(updatedAlbum) // Overwrite to update cover and count
                    }
                }
            }

            refreshAll()
        }
        return@withContext newItems.size
    }

    suspend fun addSamplePhotos(): Int = withContext(Dispatchers.IO) {
        val photosDir = java.io.File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }
        val samples = listOf(
            Triple("Mountain_Sunset.jpg", android.graphics.Color.rgb(255, 112, 67), "sunset"),
            Triple("Golden_Retriever_Pet.jpg", android.graphics.Color.rgb(255, 183, 77), "pets"),
            Triple("City_Architecture_NY.jpg", android.graphics.Color.rgb(66, 165, 245), "city"),
            Triple("Beach_Vacation.jpg", android.graphics.Color.rgb(38, 198, 218), "beach"),
            Triple("Selfie_Portrait.jpg", android.graphics.Color.rgb(171, 71, 188), "selfie"),
            Triple("Family_Holiday.jpg", android.graphics.Color.rgb(102, 187, 106), "family")
        )

        val newItems = mutableListOf<PhotoItem>()
        for ((name, color, tag) in samples) {
            val id = UUID.randomUUID().toString()
            val file = java.io.File(photosDir, "sample_${id}.jpg")
            if (!file.exists()) {
                val bitmap = android.graphics.Bitmap.createBitmap(1080, 1080, android.graphics.Bitmap.Config.ARGB_8888)
                val canvas = android.graphics.Canvas(bitmap)
                canvas.drawColor(color)

                val paint = android.graphics.Paint().apply {
                    this.color = android.graphics.Color.WHITE
                    this.textSize = 64f
                    this.isAntiAlias = true
                    this.textAlign = android.graphics.Paint.Align.CENTER
                }
                canvas.drawText(name.substringBefore('.'), 540f, 540f, paint)

                java.io.FileOutputStream(file).use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                }
            }

            val photo = PhotoItem(
                id = id,
                uri = Uri.fromFile(file),
                dateTaken = System.currentTimeMillis() - (samples.indexOfFirst { it.first == name } * 86400000L),
                filename = name,
                sizeBytes = file.length(),
                mimeType = "image/jpeg",
                isFavorite = tag == "sunset" || tag == "pets",
                tags = listOf(tag, "sample", "demo")
            )
            newItems.add(photo)
        }

        db.insertOrUpdatePhotos(newItems)
        refreshAll()
        return@withContext newItems.size
    }

    suspend fun toggleFavorite(photoId: String) = withContext(Dispatchers.IO) {
        val photo = _photos.value.find { it.id == photoId } ?: return@withContext
        val newStatus = !photo.isFavorite
        db.toggleFavorite(photoId, newStatus)
        refreshAll()
    }

    suspend fun removePhotoFromApp(photoId: String) = withContext(Dispatchers.IO) {
        val photo = _photos.value.find { it.id == photoId } ?: db.getTrashPhotos().find { it.id == photoId }
        if (photo != null) {
            if (photo.isTrash) {
                db.deletePhoto(photoId)
            } else {
                db.moveToTrash(photoId, true)
            }
            refreshAll()
        }
    }

    suspend fun restorePhotoFromTrash(photoId: String) = withContext(Dispatchers.IO) {
        db.moveToTrash(photoId, false)
        refreshAll()
    }

    suspend fun createAlbum(title: String, description: String = "", initialPhotoIds: List<String> = emptyList()): String = withContext(Dispatchers.IO) {
        val albumId = UUID.randomUUID().toString()
        val coverUri = _photos.value.find { it.id in initialPhotoIds }?.uri
        val album = AlbumItem(
            id = albumId,
            title = title,
            description = description,
            coverPhotoUri = coverUri,
            photoCount = initialPhotoIds.size,
            createdAt = System.currentTimeMillis()
        )
        db.insertAlbum(album)
        if (initialPhotoIds.isNotEmpty()) {
            db.addPhotosToAlbum(albumId, initialPhotoIds)
        }
        refreshAll()
        return@withContext albumId
    }

    suspend fun addPhotosToAlbum(albumId: String, photoIds: List<String>) = withContext(Dispatchers.IO) {
        db.addPhotosToAlbum(albumId, photoIds)
        refreshAll()
    }

    suspend fun removePhotoFromAlbum(albumId: String, photoId: String) = withContext(Dispatchers.IO) {
        db.removePhotoFromAlbum(albumId, photoId)
        refreshAll()
    }

    suspend fun deleteAlbum(albumId: String) = withContext(Dispatchers.IO) {
        db.deleteAlbum(albumId)
        refreshAll()
    }

    fun getPhotosForAlbum(albumId: String): List<PhotoItem> {
        val list = _photos.value
        return when (albumId) {
            "Trash" -> db.getTrashPhotos()
            "WhatsApp" -> list.filter { !it.isTrash && it.filename.contains("whatsapp", ignoreCase = true) && !it.isVideo }
            "WhatsApp Video" -> list.filter { !it.isTrash && it.filename.contains("whatsapp", ignoreCase = true) && it.isVideo }
            "Screenshots" -> list.filter { !it.isTrash && (it.filename.contains("screenshot", ignoreCase = true) || it.tags.contains("screenshot")) }
            "Videos" -> list.filter { !it.isTrash && it.isVideo }
            "Recently Added" -> list.filter { !it.isTrash }.sortedByDescending { it.dateTaken }
            "Archive" -> list.filter { !it.isTrash && it.isArchived }
            "Locked" -> emptyList()
            else -> db.getPhotosForAlbum(albumId)
        }
    }

    fun searchPhotos(query: String, category: String? = null): List<PhotoItem> {
        val list = _photos.value
        if (query.isBlank() && category == null) return list

        return list.filter { photo ->
            val matchesCategory = when (category) {
                "Favorites" -> photo.isFavorite
                "Videos" -> photo.isVideo
                "Screenshots" -> photo.filename.contains("screenshot", ignoreCase = true) || photo.tags.contains("screenshot")
                "Selfies" -> photo.filename.contains("selfie", ignoreCase = true) || photo.tags.contains("selfie")
                else -> true
            }

            val q = query.trim().lowercase()
            val matchesQuery = if (q.isBlank()) true else {
                val dateStr = SimpleDateFormat("MMMM yyyy d", Locale.getDefault()).format(Date(photo.dateTaken)).lowercase()
                photo.filename.lowercase().contains(q) ||
                        dateStr.contains(q) ||
                        photo.tags.any { it.lowercase().contains(q) } ||
                        (photo.location?.lowercase()?.contains(q) == true)
            }

            matchesCategory && matchesQuery
        }
    }

    fun verifyPin(enteredPin: String): Boolean {
        val masterPin = db.getMasterPin()
        return enteredPin == masterPin
    }

    fun updatePin(newPin: String) {
        db.setMasterPin(newPin)
    }

    private fun computeMemories(photos: List<PhotoItem>) {
        if (photos.isEmpty()) {
            _memories.value = emptyList()
            return
        }

        val list = mutableListOf<MemoryItem>()
        // 1. Recent Highlights
        val recentPhotos = photos.take(5)
        if (recentPhotos.isNotEmpty()) {
            list.add(
                MemoryItem(
                    id = "recent_highlights",
                    title = "Recent highlights",
                    subtitle = "Best of recently added",
                    coverPhotoUri = recentPhotos.first().uri,
                    photoIds = recentPhotos.map { it.id }
                )
            )
        }

        // 2. Favorites Spotlight
        val favs = photos.filter { it.isFavorite }
        if (favs.isNotEmpty()) {
            list.add(
                MemoryItem(
                    id = "spotlight",
                    title = "Spotlight",
                    subtitle = "Your favorites",
                    coverPhotoUri = favs.first().uri,
                    photoIds = favs.map { it.id }
                )
            )
        }

        // 3. Time Capsule / Throwback
        if (photos.size > 2) {
            val middlePhotos = photos.drop(photos.size / 2).take(4)
            if (middlePhotos.isNotEmpty()) {
                list.add(
                    MemoryItem(
                        id = "throwback",
                        title = "Throwback",
                        subtitle = "Remember these moments",
                        coverPhotoUri = middlePhotos.first().uri,
                        photoIds = middlePhotos.map { it.id }
                    )
                )
            }
        }

        _memories.value = list
    }

    private fun generateTags(filename: String, mimeType: String): List<String> {
        val tags = mutableListOf<String>()
        val lower = filename.lowercase()
        if (lower.contains("screenshot")) tags.add("screenshot")
        if (lower.contains("selfie") || lower.contains("front")) tags.add("selfie")
        if (lower.contains("wa") || lower.contains("whatsapp")) tags.add("whatsapp")
        if (mimeType.startsWith("video/")) tags.add("video")
        return tags
    }
}
