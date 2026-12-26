package com.example.autograph_fe.data.sync

import com.example.autograph_fe.data.local.entity.*
import com.example.autograph_fe.data.remote.RetrofitClient
import com.example.autograph_fe.data.remote.services.SyncRow
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val json = RetrofitClient.moshi.adapter(Any::class.java)
// Moshi represents numbers in untyped JSON as Double. Restore integral values before
// serializing note blocks: Kotlin serialization expects Int for headings/spans, etc.
private fun normalizeNumbers(value: Any?): Any? = when (value) {
    is Double -> if (value.isFinite() && value == value.toLong().toDouble()) value.toLong() else value
    is Map<*, *> -> value.mapValues { normalizeNumbers(it.value) }
    is List<*> -> value.map { normalizeNumbers(it) }
    else -> value
}
private fun SyncRow.str(key: String) = get(key) as String
private fun SyncRow.int(key: String) = (get(key) as Number).toInt()
private fun SyncRow.bool(key: String) = get(key) as Boolean
internal fun parseDate(value: Any?): Long? {
    if (value == null) return null
    if (value is Number) return value.toLong()
    return SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
        isLenient = false
    }.parse(value as String)?.time ?: error("Invalid timestamp")
}
private fun SyncRow.date(key: String) = requireNotNull(parseDate(get(key)))
private fun SyncRow.optionalDate(key: String) = parseDate(get(key))

internal fun FolderEntity.toWire(): SyncRow = mapOf(
    "id" to id, "name" to name, "color" to color, "icon" to icon,
    "sort_order" to sortOrder, "created_at" to createdAt, "updated_at" to updatedAt,
    "deleted_at" to deletedAt)
internal fun NoteEntity.toWire(): SyncRow = mapOf(
    "id" to id, "folder_id" to folderId, "title" to title,
    "content" to json.fromJson(contentJson), "plain_text" to plainText,
    "has_ink" to hasInk, "has_image" to hasImage, "is_favorite" to isFavorite,
    "pinned_at" to pinnedAt, "created_at" to createdAt, "updated_at" to updatedAt,
    "deleted_at" to deletedAt)
internal fun InkStrokeEntity.toWire(): SyncRow = mapOf(
    "id" to id, "note_id" to noteId, "tool" to tool, "color" to color, "width" to width,
    "points" to json.fromJson(points), "z_index" to zIndex,
    "created_at" to createdAt, "updated_at" to updatedAt, "deleted_at" to deletedAt)

internal fun SyncRow.toFolder() = FolderEntity(str("id"), str("name"), str("color"),
    str("icon"), int("sort_order"), date("created_at"), date("updated_at"),
    optionalDate("deleted_at"), false)
internal fun SyncRow.toNote() = NoteEntity(str("id"), get("folder_id") as? String,
    str("title"), json.toJson(normalizeNumbers(get("content"))), str("plain_text"), bool("has_ink"),
    bool("has_image"), bool("is_favorite"), optionalDate("pinned_at"),
    date("created_at"), date("updated_at"), optionalDate("deleted_at"), false)
internal fun SyncRow.toStroke() = InkStrokeEntity(str("id"), str("note_id"), str("tool"),
    str("color"), (get("width") as Number).toFloat(), json.toJson(get("points")),
    int("z_index"), date("created_at"), date("updated_at"), optionalDate("deleted_at"), false)
