package com.example.autograph_fe.data.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

/** Reads and writes `content_json`. Shared by the editor and Home (previews, search). */
object NoteContentCodec {

    val json: Json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    const val EMPTY_JSON = """{"v":1,"blocks":[]}"""

    fun empty(): NoteContent = NoteContent(v = NoteContent.CURRENT_VERSION, blocks = emptyList())

    /**
     * - null or blank: [empty]
     * - legacy JSON array `[...]`: those blocks, as version 1
     * - object with `v` newer than [NoteContent.CURRENT_VERSION]: throws [UnsupportedContentVersionException]
     * - a block with an unknown `type` (or that can't be read) is skipped; the rest are kept
     */
    fun parse(raw: String?): NoteContent {
        if (raw.isNullOrBlank()) return empty()

        return when (val root = json.parseToJsonElement(raw)) {
            is JsonArray -> NoteContent(v = NoteContent.CURRENT_VERSION, blocks = decodeBlocks(root))
            is JsonObject -> {
                val version = root["v"]?.jsonPrimitive?.intOrNull ?: NoteContent.CURRENT_VERSION
                if (version > NoteContent.CURRENT_VERSION) throw UnsupportedContentVersionException(version)
                NoteContent(v = version, blocks = decodeBlocks(root["blocks"] as? JsonArray))
            }
            else -> throw SerializationException("content_json must be an object or an array")
        }
    }

    fun toJson(content: NoteContent): String = json.encodeToString(NoteContent.serializer(), content)

    /** Text for Home previews and search. One line per text block or table row; blanks dropped. */
    fun toPlainText(content: NoteContent): String =
        content.blocks
            .map { block ->
                when (block) {
                    is ParagraphBlock -> block.text
                    is HeadingBlock -> block.text
                    is BulletBlock -> block.text
                    is ChecklistBlock -> block.text
                    is QuoteBlock -> block.text
                    is TableBlock -> block.rows.joinToString("\n") { row -> row.joinToString(" · ") }
                    is ImageBlock -> block.caption.orEmpty()
                    is DividerBlock, is DrawingSpaceBlock -> ""
                }
            }
            .filter { it.isNotBlank() }
            .joinToString("\n")

    fun hasImage(content: NoteContent): Boolean = content.blocks.any { it is ImageBlock }

    fun newBlockId(): String = UUID.randomUUID().toString()

    private fun decodeBlocks(array: JsonArray?): List<NoteBlock> =
        array.orEmpty().mapNotNull(::decodeBlockOrNull)

    private fun decodeBlockOrNull(element: JsonElement): NoteBlock? =
        try {
            json.decodeFromJsonElement(NoteBlock.serializer(), element)
        } catch (e: IllegalArgumentException) {
            // SerializationException is an IllegalArgumentException: unknown type or bad fields
            null
        }
}

/** The note was written by a newer app version; this one can't read it. */
class UnsupportedContentVersionException(val version: Int) :
    Exception("Unsupported note content version: $version")
