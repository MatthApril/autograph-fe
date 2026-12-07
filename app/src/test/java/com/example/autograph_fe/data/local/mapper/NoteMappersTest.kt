package com.example.autograph_fe.data.local.mapper

import com.example.autograph_fe.data.local.entity.NoteEntity
import com.example.autograph_fe.data.model.NoteContentCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class NoteMappersTest {

    private fun entity(contentJson: String) = NoteEntity(
        id = "n1", folderId = null, title = "Test",
        contentJson = contentJson, plainText = "",
        hasInk = false, hasImage = false, isFavorite = false, pinnedAt = null,
        createdAt = 0L, updatedAt = 0L, deletedAt = null, pendingSync = false,
    )

    @Test
    fun brokenJson_becomesEmptyContent() {
        val note = entity("{bad").toNote()
        assertEquals(NoteContentCodec.empty(), note.content)
    }

    @Test
    fun newerVersion_becomesEmptyContent() {
        val note = entity("""{"v":99,"blocks":[]}""").toNote()
        assertEquals(NoteContentCodec.empty(), note.content)
    }

    @Test
    fun validJson_isKept() {
        val note = entity("""{"v":1,"blocks":[{"id":"p1","type":"paragraph","text":"Hi"}]}""").toNote()
        assertEquals(1, note.content.blocks.size)
    }
}