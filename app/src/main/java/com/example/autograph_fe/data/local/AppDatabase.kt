package com.example.autograph_fe.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.autograph_fe.data.local.dao.FolderDao
import com.example.autograph_fe.data.local.dao.InkStrokeDao
import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.FolderEntity
import com.example.autograph_fe.data.local.entity.InkStrokeEntity
import com.example.autograph_fe.data.local.entity.NoteEntity

/**
 * The app's local database (`autograph.db`).
 * v1: notes · v2: + ink_strokes · v3: + folders
 */
@Database(
    entities = [NoteEntity::class, InkStrokeEntity::class, FolderEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
    ],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun inkStrokeDao(): InkStrokeDao
    abstract fun folderDao(): FolderDao
}
