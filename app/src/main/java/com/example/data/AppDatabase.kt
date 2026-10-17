package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.duo.data.DuoDao
import com.example.duo.model.CalcHistoryEntity
import com.example.duo.model.NoteEntity
import com.example.model.MoodEntity
import com.example.model.MoodSongCrossRef
import com.example.model.SongEntity

@Database(
    entities = [
        SongEntity::class,
        MoodEntity::class,
        MoodSongCrossRef::class,
        NoteEntity::class,
        CalcHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
    abstract fun duoDao(): DuoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nexo_v2_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
