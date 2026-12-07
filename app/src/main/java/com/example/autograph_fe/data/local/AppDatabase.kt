package com.example.autograph_fe.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.NoteEntity

/** The app's local database (`autograph.db`). Schema changes need a migration; no destructive fallback. */
@Database(entities = [NoteEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
}
