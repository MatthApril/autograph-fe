package com.example.autograph_fe.data.model

import com.example.autograph_fe.data.sample.SampleNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteContentCodecTest {

    @Test
    fun roundTrip_keepsEverySampleNote() {
        for (note in SampleNotes.all) {
            val json = NoteContentCodec.toJson(note.content)
            assertEquals(note.id, note.content, NoteContentCodec.parse(json))
        }
    }

    @Test
    fun parse_nullOrBlank_isEmpty() {
        assertEquals(NoteContentCodec.empty(), NoteContentCodec.parse(null))
        assertEquals(NoteContentCodec.empty(), NoteContentCodec.parse(""))
        assertEquals(NoteContentCodec.empty(), NoteContentCodec.parse("   "))
    }

    @Test
    fun parse_legacyArray_isVersion1() {
        assertEquals(NoteContent(1, emptyList()), NoteContentCodec.parse("[]"))
    }

    @Test
    fun parse_legacyArrayWithBlocks_keepsBlocks() {
        val content = NoteContentCodec.parse("""[{"id":"a","type":"paragraph","text":"Hi"}]""")
        assertEquals(NoteContent(1, listOf(ParagraphBlock(id = "a", text = "Hi"))), content)
    }

    @Test
    fun parse_newerVersion_throws() {
        val error = assertThrows(UnsupportedContentVersionException::class.java) {
            NoteContentCodec.parse("""{"v":2,"blocks":[]}""")
        }
        assertEquals(2, error.version)
    }

    @Test
    fun parse_unknownBlockType_isSkipped() {
        val raw = """
            {"v":1,"blocks":[
             {"id":"a","type":"paragraph","text":"before"},
             {"id":"x","type":"sticker","emoji":"*"},
             {"id":"b","type":"divider"}
            ]}
        """
        val content = NoteContentCodec.parse(raw)
        assertEquals(
            listOf(ParagraphBlock(id = "a", text = "before"), DividerBlock(id = "b")),
            content.blocks,
        )
    }

    @Test
    fun emptyJson_constant_parsesToEmpty() {
        assertEquals(NoteContentCodec.empty(), NoteContentCodec.parse(NoteContentCodec.EMPTY_JSON))
        assertEquals(NoteContentCodec.EMPTY_JSON, NoteContentCodec.toJson(NoteContentCodec.empty()))
    }

    @Test
    fun toPlainText_meeting() {
        val expected = """
            Pembagian tugas
            Tugas · PIC · Deadline
            Home · Han · 10 Des
            Editor · Matt · 14 Des
            Foto papan sprint
            Demo hari Jumat, jangan lupa rekam video
        """.trimIndent()
        assertEquals(expected, NoteContentCodec.toPlainText(SampleNotes.meeting.content))
    }

    @Test
    fun toPlainText_skipsDividerAndDrawingSpace() {
        assertEquals(
            "Cahayanya lembut hari ini.\nIngat ide taman atap.",
            NoteContentCodec.toPlainText(SampleNotes.journal.content),
        )
    }

    @Test
    fun hasImage() {
        assertTrue(NoteContentCodec.hasImage(SampleNotes.meeting.content))
        assertFalse(NoteContentCodec.hasImage(SampleNotes.lecture.content))
    }
}
