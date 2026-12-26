package com.example.autograph_fe.data.sync

import com.example.autograph_fe.data.local.entity.NoteEntity
import org.junit.Assert.*
import org.junit.Test

class SyncMapperTest {
    @Test fun noteRoundTripPreservesNullFieldsAndContent() {
        val note = NoteEntity("id", null, "Offline", """{"v":1,"blocks":[{"type":"heading","id":"a","level":2,"text":"Hello"}]}""",
            "text", false, false, true, null, 1234, 2345, null, true)
        val wire = note.toWire()
        assertTrue(wire.containsKey("folder_id"))
        assertNull(wire["folder_id"])
        assertTrue(wire["content"] is Map<*, *>)
        val restored = wire.toNote()
        assertEquals(note.id, restored.id)
        assertEquals(note.updatedAt, restored.updatedAt)
        assertEquals(note.isFavorite, restored.isFavorite)
        assertFalse(restored.pendingSync)
        val content = com.example.autograph_fe.data.model.NoteContentCodec.parse(restored.contentJson)
        assertEquals(2, (content.blocks.first() as com.example.autograph_fe.data.model.HeadingBlock).level)
    }

    @Test fun timestampMatchesServerFormat() {
        assertEquals(1234L, parseDate("1970-01-01T00:00:01.234Z")!!)
        assertNull(parseDate(null))
    }
}
