package com.example.autograph_fe.data.repository.folder

import com.example.autograph_fe.data.model.FolderColors
import com.example.autograph_fe.data.model.FolderIcons
import com.example.autograph_fe.data.repository.note.FakeNoteRepository
import com.example.autograph_fe.data.sample.SampleNotes
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderRepositoryTest {

    @Test
    fun createUpdateDelete_folderLifecycle() = runBlocking {
        val repo = FakeFolderRepository()
        val id = repo.createFolder("  Travel plans ", FolderColors.AMBER, FolderIcons.STAR)
        var list = repo.observeFolders().first()
        assertEquals(1, list.size)
        assertEquals("Travel plans", list.first().name)
        assertEquals(FolderColors.AMBER, list.first().color)

        repo.updateFolder(id, "Trips", FolderColors.GREEN, FolderIcons.BOOK)
        val updated = repo.observeFolder(id).first()
        assertEquals("Trips", updated?.name)
        assertEquals(FolderColors.GREEN, updated?.color)
        assertEquals(FolderIcons.BOOK, updated?.icon)

        repo.deleteFolder(id)
        list = repo.observeFolders().first()
        assertEquals(0, list.size)
    }

    @Test
    fun moveToFolder_andResetToNoFolder() = runBlocking {
        val notes = FakeNoteRepository(listOf(SampleNotes.lecture))
        val id = SampleNotes.lecture.id

        notes.moveToFolder(id, "folder-work")
        assertEquals("folder-work", notes.getNote(id)?.folderId)

        notes.moveToFolder(id, null)
        assertNull(notes.getNote(id)?.folderId)
    }
}
