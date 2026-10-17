package com.example.duo.data

import androidx.room.*
import com.example.duo.model.CalcHistoryEntity
import com.example.duo.model.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DuoDao {
    // --- Notes ---
    @Query("SELECT * FROM duo_notes ORDER BY isStarred DESC, updatedAt DESC")
    fun getAllNotesFlow(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM duo_notes WHERE id = :id LIMIT 1")
    fun getNoteById(id: String): Flow<NoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotes(notes: List<NoteEntity>)

    @Query("DELETE FROM duo_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    @Query("DELETE FROM duo_notes")
    suspend fun deleteAllNotes()

    @Query("SELECT COUNT(*) FROM duo_notes")
    suspend fun getNotesCount(): Int

    // --- Calculator History ---
    @Query("SELECT * FROM duo_calc_history ORDER BY timestamp DESC LIMIT 100")
    fun getHistoryFlow(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: CalcHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistories(entries: List<CalcHistoryEntity>)

    @Query("DELETE FROM duo_calc_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM duo_calc_history")
    suspend fun deleteAllHistory()
}
