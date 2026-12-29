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
    private val pendingSyncIds: MutableSet<String> = mutableSetOf(),
    private val isFolderAlive: (String) -> Boolean = { true },
) : NoteRepository {

    private val notes = MutableStateFlow(seed.associateBy { it.id })

    override fun observeNote(id: String): Flow<Note?> =
        notes.map { it[id]?.takeIf { note -> note.deletedAt == null } }.distinctUntilChanged()

    override fun observePinned(): Flow<List<Note>> =
        observeLiveWhere { all -> all.filter { it.pinnedAt != null }.sortedByDescending { it.pinnedAt } }

    override fun observeRecent(limit: Int): Flow<List<Note>> =
        observeLiveWhere { all -> all.byUpdatedDesc().take(limit) }

    override fun observeFiltered(
        favoritesOnly: Boolean,
        withInkOnly: Boolean,
        withImagesOnly: Boolean,
    ): Flow<List<Note>> = observeLiveWhere { all ->
        all.filter { note ->
            (!favoritesOnly || note.isFavorite) &&
                (!withInkOnly || note.hasInk) &&
                (!withImagesOnly || note.hasImage)
        }.byUpdatedDesc()
    }

    override fun observeInFolder(folderId: String): Flow<List<Note>> =
        observeLiveWhere { all -> all.filter { it.folderId == folderId }.byUpdatedDesc() }

    override fun search(query: String): Flow<List<Note>> = observeLiveWhere { all ->
        all.filter {
            it.title.contains(query, ignoreCase = true) || it.plainText.contains(query, ignoreCase = true)
        }.byUpdatedDesc()
    }

    override fun observeDeleted(): Flow<List<Note>> = notes.map { all ->
        val cutoff = now() - TRASH_RETENTION_MS
        all.values
            .filter { note -> note.deletedAt != null && note.deletedAt > cutoff }
            .sortedByDescending { it.deletedAt }
    }.distinctUntilChanged()

    override fun observeDeletedCount(): Flow<Int> = observeDeleted().map { it.size }.distinctUntilChanged()

    override suspend fun getNote(id: String): Note? = notes.value[id]?.takeIf { it.deletedAt == null }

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
        pendingSyncIds.add(id)
        return id
    }

    override suspend fun saveNote(id: String, title: String, content: NoteContent) {
        editLive(id) {
            it.copy(
                title = title,
                content = content,
                plainText = NoteContentCodec.toPlainText(content),
                hasImage = NoteContentCodec.hasImage(content),
                updatedAt = maxOf(now(), it.updatedAt + 1),
            )
        }
    }

    override suspend fun setPinned(id: String, pinned: Boolean) {
        val time = now()
        editLive(id) { it.copy(pinnedAt = if (pinned) time else null, updatedAt = maxOf(time, it.updatedAt + 1)) }
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        val time = now()
        editLive(id) { it.copy(isFavorite = favorite, updatedAt = maxOf(time, it.updatedAt + 1)) }
    }

    override suspend fun moveToFolder(id: String, folderId: String?) {
        val time = now()
        editLive(id) { it.copy(folderId = folderId, updatedAt = maxOf(time, it.updatedAt + 1)) }
    }

    override suspend fun delete(id: String) {
        val time = now()
        notes.update { all ->
            val note = all[id] ?: return@update all
            pendingSyncIds.add(id)
            all + (id to note.copy(deletedAt = time, updatedAt = maxOf(time, note.updatedAt + 1)))
        }
    }

    override suspend fun restore(id: String) {
        val time = now()
        notes.update { all ->
            val note = all[id] ?: return@update all
            if (note.deletedAt == null) return@update all
            val keptFolder = note.folderId?.takeIf(isFolderAlive)
            pendingSyncIds.add(id)
            all + (id to note.copy(
                deletedAt = null,
                folderId = keptFolder,
                updatedAt = maxOf(time, note.updatedAt + 1),
            ))
        }
    }

    override suspend fun deleteForever(id: String, isGuest: Boolean): DeleteForeverResult {
        val note = notes.value[id]
        if (note == null || note.deletedAt == null) return DeleteForeverResult.NotFound
        if (!isGuest && id in pendingSyncIds) return DeleteForeverResult.SyncingFirst
        notes.update { it - id }
        pendingSyncIds.remove(id)
        return DeleteForeverResult.Deleted
    }

    override suspend fun emptyDeleted(isGuest: Boolean): EmptyTrashResult {
        var deleted = 0
        var pending = 0
        notes.update { all ->
            val remaining = LinkedHashMap<String, Note>()
            for ((id, note) in all) {
                if (note.deletedAt != null) {
                    if (isGuest || id !in pendingSyncIds) {
                        deleted++
                        pendingSyncIds.remove(id)
                    } else {
                        pending++
                        remaining[id] = note
                    }
                } else {
                    remaining[id] = note
                }
            }
            remaining
        }
        return EmptyTrashResult(deletedCount = deleted, pendingCount = pending)
    }

    override suspend fun purgeExpired(isGuest: Boolean): EmptyTrashResult {
        val cutoff = now() - TRASH_RETENTION_MS
        var deleted = 0
        var pending = 0
        notes.update { all ->
            val remaining = LinkedHashMap<String, Note>()
            for ((id, note) in all) {
                if (note.deletedAt != null && note.deletedAt <= cutoff) {
                    if (isGuest || id !in pendingSyncIds) {
                        deleted++
                        pendingSyncIds.remove(id)
                    } else {
                        pending++
                        remaining[id] = note
                    }
                } else {
                    remaining[id] = note
                }
            }
            remaining
        }
        return EmptyTrashResult(deletedCount = deleted, pendingCount = pending)
    }

    private fun observeLiveWhere(select: (Collection<Note>) -> List<Note>): Flow<List<Note>> =
        notes.map { all -> select(all.values.filter { it.deletedAt == null }) }.distinctUntilChanged()

    private fun editLive(id: String, change: (Note) -> Note) {
        notes.update { all ->
            val note = all[id] ?: return@update all
            if (note.deletedAt != null) return@update all
            pendingSyncIds.add(id)
            all + (id to change(note))
        }
    }

    private fun Iterable<Note>.byUpdatedDesc(): List<Note> = sortedByDescending { it.updatedAt }
}
