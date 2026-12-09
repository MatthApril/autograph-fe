package com.example.autograph_fe.data.repository.folder

import com.example.autograph_fe.data.model.Folder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

class FakeFolderRepository(
    seed: List<Folder> = emptyList(),
    private val now: () -> Long = System::currentTimeMillis,
) : FolderRepository {

    private val folders = MutableStateFlow(seed.associateBy { it.id })

    override fun observeFolders(): Flow<List<Folder>> =
        folders.map { it.values.sortedBy { f -> f.sortOrder } }

    override fun observeFolder(id: String): Flow<Folder?> =
        folders.map { it[id] }

    override suspend fun createFolder(name: String, color: String, icon: String): String {
        val id = UUID.randomUUID().toString()
        val time = now()
        val nextOrder = (folders.value.values.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val folder = Folder(
            id = id,
            name = name.trim(),
            color = color,
            icon = icon,
            sortOrder = nextOrder,
            noteCount = 0,
            createdAt = time,
            updatedAt = time,
        )
        folders.update { it + (id to folder) }
        return id
    }

    override suspend fun updateFolder(id: String, name: String, color: String, icon: String) {
        val time = now()
        folders.update { all ->
            val current = all[id] ?: return@update all
            all + (id to current.copy(name = name.trim(), color = color, icon = icon, updatedAt = time))
        }
    }

    override suspend fun deleteFolder(id: String) {
        folders.update { it - id }
    }
}
