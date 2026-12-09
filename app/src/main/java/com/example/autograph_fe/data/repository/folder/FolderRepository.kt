package com.example.autograph_fe.data.repository.folder

import com.example.autograph_fe.data.model.Folder
import kotlinx.coroutines.flow.Flow

interface FolderRepository {
    fun observeFolders(): Flow<List<Folder>>
    fun observeFolder(id: String): Flow<Folder?>
    suspend fun createFolder(name: String, color: String, icon: String): String
    suspend fun updateFolder(id: String, name: String, color: String, icon: String)
    suspend fun deleteFolder(id: String)
}
