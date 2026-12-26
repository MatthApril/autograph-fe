package com.example.autograph_fe.data.repository.folder

import androidx.room.withTransaction
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.local.dao.FolderDao
import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.FolderEntity
import com.example.autograph_fe.data.local.mapper.toFolder
import com.example.autograph_fe.data.model.Folder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomFolderRepository(
    private val database: AppDatabase,
    private val folderDao: FolderDao,
    private val noteDao: NoteDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) : FolderRepository {

    override fun observeFolders(): Flow<List<Folder>> =
        folderDao.observeFolders().map { rows -> rows.map { it.toFolder() } }

    override fun observeFolder(id: String): Flow<Folder?> =
        folderDao.observeFolder(id).map { it?.toFolder() }

    override suspend fun createFolder(name: String, color: String, icon: String): String {
        val id = UUID.randomUUID().toString()
        val time = now()
        val order = folderDao.nextSortOrder()
        folderDao.upsert(
            FolderEntity(
                id = id,
                name = name.trim(),
                color = color,
                icon = icon,
                sortOrder = order,
                createdAt = time,
                updatedAt = time,
                deletedAt = null,
                pendingSync = true,
            )
        )
        onChanged()
        return id
    }

    override suspend fun updateFolder(id: String, name: String, color: String, icon: String) {
        folderDao.updateFolder(
            id = id,
            name = name.trim(),
            color = color,
            icon = icon,
            now = now(),
        )
        onChanged()
    }

    override suspend fun deleteFolder(id: String) {
        val time = now()
        database.withTransaction {
            noteDao.clearFolder(id, time)
            folderDao.softDelete(id, time)
        }
        onChanged()
    }
}
