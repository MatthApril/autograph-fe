package com.example.autograph_fe.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.autograph_fe.data.local.dao.InkStrokeDao
import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.InkStrokeEntity
import com.example.autograph_fe.data.local.entity.NoteEntity

/**
 * The app's local database (`autograph.db`).
 * v1: notes · v2: + ink_strokes (Room writes the "add table" SQL from schemas/1.json and 2.json).
 */
@Database(
    entities = [NoteEntity::class, InkStrokeEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun inkStrokeDao(): InkStrokeDao
}
