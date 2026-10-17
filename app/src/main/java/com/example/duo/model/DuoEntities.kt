package com.example.duo.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "duo_notes")
data class NoteEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val body: String,
    val isStarred: Boolean = false,
    val colorIndex: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "duo_calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class DuoView {
    CALCULATOR,
    NOTES
}

enum class NotesPanel {
    LIST,
    EDITOR
}
