package com.example.data

import androidx.room.*
import com.example.model.MoodEntity
import com.example.model.MoodSongCrossRef
import com.example.model.SongEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs WHERE isConverted = 0 ORDER BY isPinned DESC, playCount DESC, id DESC")
    fun getLibrarySongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isConverted = 1 ORDER BY playCount DESC, id DESC")
    fun getConvertedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isFavorite = 1 ORDER BY playCount DESC, id DESC")
    fun getFavoriteSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE isConverted = 0")
    suspend fun getAllLibrarySongsSnapshot(): List<SongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSongs(songs: List<SongEntity>): List<Long>

    @Update
    suspend fun updateSong(song: SongEntity)

    @Delete
    suspend fun deleteSong(song: SongEntity)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun deleteSongById(id: Long)

    @Query("SELECT * FROM songs WHERE title = :title LIMIT 1")
    suspend fun getSongByTitle(title: String): SongEntity?

    @Query("SELECT * FROM songs WHERE uriString = :uri LIMIT 1")
    suspend fun getSongByUri(uri: String): SongEntity?

    @Query("SELECT * FROM moods ORDER BY id ASC")
    fun getAllMoods(): Flow<List<MoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMood(mood: MoodEntity): Long

    @Update
    suspend fun updateMood(mood: MoodEntity)

    @Delete
    suspend fun deleteMood(mood: MoodEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMoodSongCrossRef(crossRef: MoodSongCrossRef)

    @Query("DELETE FROM MoodSongCrossRef WHERE moodId = :moodId AND songId = :songId")
    suspend fun deleteMoodSongCrossRef(moodId: Long, songId: Long)

    @Query("DELETE FROM MoodSongCrossRef WHERE moodId = :moodId")
    suspend fun deleteAllSongCrossRefsForMood(moodId: Long)

    @Query("""
        SELECT songs.* FROM songs 
        INNER JOIN MoodSongCrossRef ON songs.id = MoodSongCrossRef.songId 
        WHERE MoodSongCrossRef.moodId = :moodId 
        ORDER BY songs.isPinned DESC, songs.playCount DESC, songs.id DESC
    """)
    fun getSongsForMood(moodId: Long): Flow<List<SongEntity>>

    @Query("SELECT moodId FROM MoodSongCrossRef WHERE songId = :songId")
    suspend fun getMoodIdsForSong(songId: Long): List<Long>
}
