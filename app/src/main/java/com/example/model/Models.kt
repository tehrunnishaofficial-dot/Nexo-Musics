package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uriString: String,
    val title: String,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val trimStart: Int = 0,
    val trimEnd: Int = 0,
    val isVideo: Boolean = false,
    val isConverted: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long = 0L,
    val color: String? = null,
    val lyrics: String? = null
)

@Entity(tableName = "moods")
data class MoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val themeColor: String? = null
)

@Entity(primaryKeys = ["moodId", "songId"])
data class MoodSongCrossRef(
    val moodId: Long,
    val songId: Long
)

enum class RepeatMode {
    ALL,
    ONE
}
