package com.example.autograph_fe.data.repository.note

import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.NoteEntity
import com.example.autograph_fe.data.local.mapper.toNote
import com.example.autograph_fe.data.model.Note
import com.example.autograph_fe.data.model.NoteContent
import com.example.autograph_fe.data.model.NoteContentCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Notes stored in Room. The DAO's suspend and Flow calls already run on Room's own threads. */
class RoomNoteRepository(
    private val dao: NoteDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) : NoteRepository {

    override fun observeNote(id: String): Flow<Note?> =
        dao.observeById(id).map { it?.toNote() }

    override fun observePinned(): Flow<List<Note>> =
        dao.observePinned().mapNotes()

    override fun observeRecent(limit: Int): Flow<List<Note>> =
        dao.observeRecent(limit).mapNotes()

    override fun observeFiltered(
        favoritesOnly: Boolean,
        withInkOnly: Boolean,
        withImagesOnly: Boolean,
    ): Flow<List<Note>> =
        dao.observeFiltered(favoritesOnly, withInkOnly, withImagesOnly).mapNotes()

    override fun observeInFolder(folderId: String): Flow<List<Note>> =
        dao.observeInFolder(folderId).mapNotes()

    override fun search(query: String): Flow<List<Note>> =
        dao.search(query).mapNotes()

    override suspend fun getNote(id: String): Note? =
        dao.getById(id)?.toNote()

    override suspend fun createNote(folderId: String?): String {
        val id = UUID.randomUUID().toString()
        val time = now()
        dao.upsert(
            NoteEntity(
                id = id,
                folderId = folderId,
                title = "",
                contentJson = NoteContentCodec.EMPTY_JSON,
                plainText = "",
                hasInk = false,
                hasImage = false,
                isFavorite = false,
                pinnedAt = null,
                createdAt = time,
                updatedAt = time,
                deletedAt = null,
                pendingSync = true,
            )
        )
        onChanged()
        return id
    }

    override suspend fun saveNote(id: String, title: String, content: NoteContent) {
        // A missing or deleted note changes nothing (0 rows)
        dao.updateContent(
            id = id,
            title = title,
            contentJson = NoteContentCodec.toJson(content),
            plainText = NoteContentCodec.toPlainText(content),
            hasImage = NoteContentCodec.hasImage(content),
            now = now(),
        )
        onChanged()
    }

    override suspend fun setPinned(id: String, pinned: Boolean) {
        val time = now()
        dao.setPinned(id, pinnedAt = if (pinned) time else null, now = time)
        onChanged()
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        dao.setFavorite(id, fav = favorite, now = now())
        onChanged()
    }

    override suspend fun moveToFolder(id: String, folderId: String?) {
        dao.setFolder(id, folderId = folderId, now = now())
        onChanged()
    }

    override suspend fun delete(id: String) {
        dao.softDelete(id, now())
        onChanged()
    }

    private fun Flow<List<NoteEntity>>.mapNotes(): Flow<List<Note>> =
        map { entities -> entities.map { it.toNote() } }
}
