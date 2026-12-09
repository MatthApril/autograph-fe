package com.example.autograph_fe.data.repository.note

import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContent
import com.example.autograph_fe.data.model.NoteContentCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/** In-memory notes for previews and working without a database. Behaves like [RoomNoteRepository]. */
class FakeNoteRepository(
    seed: List<Note>,
    private val now: () -> Long = System::currentTimeMillis,
) : NoteRepository {

    // Deleted notes are removed from the map, so they leave every flow
    private val notes = MutableStateFlow(seed.associateBy { it.id })

    override fun observeNote(id: String): Flow<Note?> =
        notes.map { it[id] }.distinctUntilChanged()

    override fun observePinned(): Flow<List<Note>> =
        observeWhere { all -> all.filter { it.pinnedAt != null }.sortedByDescending { it.pinnedAt } }

    override fun observeRecent(limit: Int): Flow<List<Note>> =
        observeWhere { all -> all.byUpdatedDesc().take(limit) }

    override fun observeFiltered(
        favoritesOnly: Boolean,
        withInkOnly: Boolean,
        withImagesOnly: Boolean,
    ): Flow<List<Note>> = observeWhere { all ->
        all.filter { note ->
            (!favoritesOnly || note.isFavorite) &&
                (!withInkOnly || note.hasInk) &&
                (!withImagesOnly || note.hasImage)
        }.byUpdatedDesc()
    }

    override fun observeInFolder(folderId: String): Flow<List<Note>> =
        observeWhere { all -> all.filter { it.folderId == folderId }.byUpdatedDesc() }

    // Like SQLite's LIKE: case-insensitive, blank query matches everything
    override fun search(query: String): Flow<List<Note>> = observeWhere { all ->
        all.filter {
            it.title.contains(query, ignoreCase = true) || it.plainText.contains(query, ignoreCase = true)
        }.byUpdatedDesc()
    }

    override suspend fun getNote(id: String): Note? = notes.value[id]

    override suspend fun createNote(folderId: String?): String {
        val id = UUID.randomUUID().toString()
        val time = now()
        val note = Note(
            id = id,
            folderId = folderId,
            title = "",
            content = NoteContentCodec.empty(),
            plainText = "",
            hasInk = false,
            hasImage = false,
            isFavorite = false,
            pinnedAt = null,
            createdAt = time,
            updatedAt = time,
        )
        notes.update { it + (id to note) }
        return id
    }

    override suspend fun saveNote(id: String, title: String, content: NoteContent) {
        edit(id) {
            it.copy(
                title = title,
                content = content,
                plainText = NoteContentCodec.toPlainText(content),
                hasImage = NoteContentCodec.hasImage(content),
                updatedAt = now(),
            )
        }
    }

    override suspend fun setPinned(id: String, pinned: Boolean) {
        val time = now()
        edit(id) { it.copy(pinnedAt = if (pinned) time else null, updatedAt = time) }
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        edit(id) { it.copy(isFavorite = favorite, updatedAt = now()) }
    }

    override suspend fun moveToFolder(id: String, folderId: String?) {
        edit(id) { it.copy(folderId = folderId, updatedAt = now()) }
    }

    override suspend fun delete(id: String) {
        notes.update { it - id }
    }

    private fun observeWhere(select: (Collection<Note>) -> List<Note>): Flow<List<Note>> =
        notes.map { select(it.values) }.distinctUntilChanged()

    /** Changes a note that exists; does nothing otherwise (like an UPDATE matching 0 rows). */
    private fun edit(id: String, change: (Note) -> Note) {
        notes.update { all ->
            val note = all[id] ?: return@update all
            all + (id to change(note))
        }
    }

    private fun Iterable<Note>.byUpdatedDesc(): List<Note> = sortedByDescending { it.updatedAt }
}
