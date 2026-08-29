package com.example.googlephotos.data.storage

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import com.example.googlephotos.data.model.AlbumItem
import com.example.googlephotos.data.model.PhotoItem
import com.example.googlephotos.data.unlock.UnlockConfig

class AuthorizedPhotoDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    companion object {
        private const val DATABASE_NAME = "authorized_photos.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_PHOTOS = "authorized_photos"
        private const val TABLE_ALBUMS = "albums"
        private const val TABLE_ALBUM_PHOTOS = "album_photos"
        private const val TABLE_SETTINGS = "app_settings"

        @Volatile
        private var instance: AuthorizedPhotoDatabase? = null

        fun getInstance(context: Context): AuthorizedPhotoDatabase {
            return instance ?: synchronized(this) {
                instance ?: AuthorizedPhotoDatabase(context).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PHOTOS (
                id TEXT PRIMARY KEY,
                uri TEXT NOT NULL UNIQUE,
                date_taken INTEGER NOT NULL,
                filename TEXT NOT NULL,
                width INTEGER DEFAULT 0,
                height INTEGER DEFAULT 0,
                size_bytes INTEGER DEFAULT 0,
                mime_type TEXT DEFAULT 'image/jpeg',
                is_favorite INTEGER DEFAULT 0,
                is_archived INTEGER DEFAULT 0,
                is_trash INTEGER DEFAULT 0,
                location TEXT,
                tags TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ALBUMS (
                id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                description TEXT DEFAULT '',
                cover_photo_uri TEXT,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_ALBUM_PHOTOS (
                album_id TEXT NOT NULL,
                photo_id TEXT NOT NULL,
                PRIMARY KEY (album_id, photo_id),
                FOREIGN KEY (album_id) REFERENCES $TABLE_ALBUMS(id) ON DELETE CASCADE,
                FOREIGN KEY (photo_id) REFERENCES $TABLE_PHOTOS(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_SETTINGS (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )

        // Seed default PIN if not present
        val initialPin = ContentValues().apply {
            put("key", "master_pin")
            put("value", UnlockConfig.DEFAULT_PIN)
        }
        db.insert(TABLE_SETTINGS, null, initialPin)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Migration logic for future upgrades
    }

    // --- PHOTO CRUD ---

    fun insertOrUpdatePhotos(photos: List<PhotoItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (photo in photos) {
                val values = ContentValues().apply {
                    put("id", photo.id)
                    put("uri", photo.uri.toString())
                    put("date_taken", photo.dateTaken)
                    put("filename", photo.filename)
                    put("width", photo.width)
                    put("height", photo.height)
                    put("size_bytes", photo.sizeBytes)
                    put("mime_type", photo.mimeType)
                    put("is_favorite", if (photo.isFavorite) 1 else 0)
                    put("is_archived", if (photo.isArchived) 1 else 0)
                    put("is_trash", if (photo.isTrash) 1 else 0)
                    put("location", photo.location)
                    put("tags", photo.tags.joinToString(","))
                }
                db.insertWithOnConflict(TABLE_PHOTOS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllAuthorizedPhotos(): List<PhotoItem> {
        val db = readableDatabase
        val photos = mutableListOf<PhotoItem>()
        val query = "SELECT * FROM $TABLE_PHOTOS WHERE is_trash = 0 AND is_archived = 0 ORDER BY date_taken DESC"
        val cursor: Cursor = db.rawQuery(query, null)
        cursor.use {
            while (it.moveToNext()) {
                photos.add(cursorToPhoto(it))
            }
        }
        return photos
    }

    fun getFavoritePhotos(): List<PhotoItem> {
        val db = readableDatabase
        val photos = mutableListOf<PhotoItem>()
        val query = "SELECT * FROM $TABLE_PHOTOS WHERE is_favorite = 1 AND is_trash = 0 AND is_archived = 0 ORDER BY date_taken DESC"
        val cursor: Cursor = db.rawQuery(query, null)
        cursor.use {
            while (it.moveToNext()) {
                photos.add(cursorToPhoto(it))
            }
        }
        return photos
    }

    fun getArchivedPhotos(): List<PhotoItem> {
        val db = readableDatabase
        val photos = mutableListOf<PhotoItem>()
        val query = "SELECT * FROM $TABLE_PHOTOS WHERE is_archived = 1 AND is_trash = 0 ORDER BY date_taken DESC"
        val cursor: Cursor = db.rawQuery(query, null)
        cursor.use {
            while (it.moveToNext()) {
                photos.add(cursorToPhoto(it))
            }
        }
        return photos
    }

    fun getTrashPhotos(): List<PhotoItem> {
        val db = readableDatabase
        val photos = mutableListOf<PhotoItem>()
        val query = "SELECT * FROM $TABLE_PHOTOS WHERE is_trash = 1 ORDER BY date_taken DESC"
        val cursor: Cursor = db.rawQuery(query, null)
        cursor.use {
            while (it.moveToNext()) {
                photos.add(cursorToPhoto(it))
            }
        }
        return photos
    }

    fun getPhotosForAlbum(albumId: String): List<PhotoItem> {
        val db = readableDatabase
        val photos = mutableListOf<PhotoItem>()
        val query = """
            SELECT p.* FROM $TABLE_PHOTOS p
            INNER JOIN $TABLE_ALBUM_PHOTOS ap ON p.id = ap.photo_id
            WHERE ap.album_id = ? AND p.is_trash = 0
            ORDER BY p.date_taken DESC
        """.trimIndent()
        val cursor = db.rawQuery(query, arrayOf(albumId))
        cursor.use {
            while (it.moveToNext()) {
                photos.add(cursorToPhoto(it))
            }
        }
        return photos
    }

    fun toggleFavorite(photoId: String, isFav: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("is_favorite", if (isFav) 1 else 0)
        }
        db.update(TABLE_PHOTOS, values, "id = ?", arrayOf(photoId))
    }

    fun setArchived(photoId: String, archived: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("is_archived", if (archived) 1 else 0)
        }
        db.update(TABLE_PHOTOS, values, "id = ?", arrayOf(photoId))
    }

    fun moveToTrash(photoId: String, inTrash: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("is_trash", if (inTrash) 1 else 0)
        }
        db.update(TABLE_PHOTOS, values, "id = ?", arrayOf(photoId))
    }

    fun deletePhoto(photoId: String) {
        val db = writableDatabase
        db.delete(TABLE_PHOTOS, "id = ?", arrayOf(photoId))
        db.delete(TABLE_ALBUM_PHOTOS, "photo_id = ?", arrayOf(photoId))
    }

    // --- ALBUM CRUD ---

    fun insertAlbum(album: AlbumItem) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("id", album.id)
            put("title", album.title)
            put("description", album.description)
            put("cover_photo_uri", album.coverPhotoUri?.toString())
            put("created_at", album.createdAt)
        }
        db.insertWithOnConflict(TABLE_ALBUMS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllAlbums(): List<AlbumItem> {
        val db = readableDatabase
        val albums = mutableListOf<AlbumItem>()
        val query = """
            SELECT a.*, COUNT(ap.photo_id) as photo_count 
            FROM $TABLE_ALBUMS a
            LEFT JOIN $TABLE_ALBUM_PHOTOS ap ON a.id = ap.album_id
            GROUP BY a.id
            ORDER BY a.created_at DESC
        """.trimIndent()
        val cursor = db.rawQuery(query, null)
        cursor.use {
            while (it.moveToNext()) {
                val id = it.getString(it.getColumnIndexOrThrow("id"))
                val title = it.getString(it.getColumnIndexOrThrow("title"))
                val desc = it.getString(it.getColumnIndexOrThrow("description")) ?: ""
                val coverStr = it.getString(it.getColumnIndexOrThrow("cover_photo_uri"))
                val createdAt = it.getLong(it.getColumnIndexOrThrow("created_at"))
                val count = it.getInt(it.getColumnIndexOrThrow("photo_count"))
                albums.add(
                    AlbumItem(
                        id = id,
                        title = title,
                        description = desc,
                        coverPhotoUri = coverStr?.let { s -> Uri.parse(s) },
                        photoCount = count,
                        createdAt = createdAt
                    )
                )
            }
        }
        return albums
    }

    fun addPhotosToAlbum(albumId: String, photoIds: List<String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (photoId in photoIds) {
                val values = ContentValues().apply {
                    put("album_id", albumId)
                    put("photo_id", photoId)
                }
                db.insertWithOnConflict(TABLE_ALBUM_PHOTOS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
            // Update cover photo if none exists
            if (photoIds.isNotEmpty()) {
                val coverQuery = "SELECT uri FROM $TABLE_PHOTOS WHERE id = ?"
                val cursor = db.rawQuery(coverQuery, arrayOf(photoIds.first()))
                cursor.use {
                    if (it.moveToFirst()) {
                        val uriStr = it.getString(0)
                        val updateValues = ContentValues().apply {
                            put("cover_photo_uri", uriStr)
                        }
                        db.update(TABLE_ALBUMS, updateValues, "id = ? AND (cover_photo_uri IS NULL OR cover_photo_uri = '')", arrayOf(albumId))
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun removePhotoFromAlbum(albumId: String, photoId: String) {
        val db = writableDatabase
        db.delete(TABLE_ALBUM_PHOTOS, "album_id = ? AND photo_id = ?", arrayOf(albumId, photoId))
    }

    fun deleteAlbum(albumId: String) {
        val db = writableDatabase
        db.delete(TABLE_ALBUMS, "id = ?", arrayOf(albumId))
        db.delete(TABLE_ALBUM_PHOTOS, "album_id = ?", arrayOf(albumId))
    }

    // --- SETTINGS / PIN ---

    fun getMasterPin(): String {
        val db = readableDatabase
        val cursor = db.query(TABLE_SETTINGS, arrayOf("value"), "key = ?", arrayOf("master_pin"), null, null, null)
        cursor.use {
            if (it.moveToFirst()) {
                return it.getString(0)
            }
        }
        return UnlockConfig.DEFAULT_PIN
    }

    fun setMasterPin(newPin: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("key", "master_pin")
            put("value", newPin)
        }
        db.insertWithOnConflict(TABLE_SETTINGS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun cursorToPhoto(cursor: Cursor): PhotoItem {
        val id = cursor.getString(cursor.getColumnIndexOrThrow("id"))
        val uriStr = cursor.getString(cursor.getColumnIndexOrThrow("uri"))
        val dateTaken = cursor.getLong(cursor.getColumnIndexOrThrow("date_taken"))
        val filename = cursor.getString(cursor.getColumnIndexOrThrow("filename"))
        val width = cursor.getInt(cursor.getColumnIndexOrThrow("width"))
        val height = cursor.getInt(cursor.getColumnIndexOrThrow("height"))
        val sizeBytes = cursor.getLong(cursor.getColumnIndexOrThrow("size_bytes"))
        val mimeType = cursor.getString(cursor.getColumnIndexOrThrow("mime_type")) ?: "image/jpeg"
        val isFav = cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) == 1
        val isArchived = cursor.getInt(cursor.getColumnIndexOrThrow("is_archived")) == 1
        val isTrash = cursor.getInt(cursor.getColumnIndexOrThrow("is_trash")) == 1
        val loc = cursor.getString(cursor.getColumnIndexOrThrow("location"))
        val tagsStr = cursor.getString(cursor.getColumnIndexOrThrow("tags")) ?: ""
        val tags = if (tagsStr.isBlank()) emptyList() else tagsStr.split(",")

        return PhotoItem(
            id = id,
            uri = Uri.parse(uriStr),
            dateTaken = dateTaken,
            filename = filename,
            width = width,
            height = height,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            isFavorite = isFav,
            isArchived = isArchived,
            isTrash = isTrash,
            location = loc,
            tags = tags
        )
    }
}
