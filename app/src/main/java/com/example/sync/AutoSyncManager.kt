package com.example.sync

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.example.data.MusicDao
import com.example.model.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AutoSyncManager(private val context: Context, private val dao: MusicDao) {
    private val prefs = context.getSharedPreferences("nexo_sync_prefs", Context.MODE_PRIVATE)

    var isAutoSyncEnabled: Boolean
        get() = prefs.getBoolean("auto_sync_on_launch", true)
        set(value) = prefs.edit().putBoolean("auto_sync_on_launch", value).apply()

    suspend fun syncDeviceMusic(): Int = withContext(Dispatchers.IO) {
        var addedCount = 0
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_MEDIA_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    return@withContext 0
                }
            } else {
                if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    return@withContext 0
                }
            }

            val existing = dao.getAllLibrarySongsSnapshot()
            val existingUris = existing.map { it.uriString }.toSet()
            val existingTitles = existing.map { it.title.trim().lowercase() }.toSet()

            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.DISPLAY_NAME,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.IS_MUSIC
            )

            val selection = "${MediaStore.Audio.Media.DURATION} >= 1000"
            val cursor = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )

            val toInsert = mutableListOf<SongEntity>()

            cursor?.use {
                val idCol = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = it.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val nameCol = it.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)

                while (it.moveToNext()) {
                    val id = it.getLong(idCol)
                    val rawTitle = if (titleCol != -1) it.getString(titleCol) else null
                    val rawName = if (nameCol != -1) it.getString(nameCol) else null
                    val cleanTitle = (rawTitle ?: rawName ?: "Track $id")
                        .replace(Regex("\\.[a-zA-Z0-9]+$"), "")
                        .trim()

                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    ).toString()

                    if (!existingUris.contains(contentUri) && !existingTitles.contains(cleanTitle.lowercase())) {
                        toInsert.add(
                            SongEntity(
                                uriString = contentUri,
                                title = cleanTitle,
                                isVideo = false,
                                isConverted = false,
                                playCount = 0
                            )
                        )
                    }
                }
            }

            if (toInsert.isNotEmpty()) {
                dao.insertSongs(toInsert)
                addedCount = toInsert.size
            }
        } catch (_: Exception) {
            // Permission or MediaStore access fallback
        }
        addedCount
    }
}
