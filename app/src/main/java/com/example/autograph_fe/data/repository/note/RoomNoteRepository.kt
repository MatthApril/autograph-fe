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

    override fun observeDeleted(): Flow<List<Note>> =
        dao.observeDeleted(cutoff = now() - TRASH_RETENTION_MS).mapNotes()

    override fun observeDeletedCount(): Flow<Int> =
        dao.observeDeletedCount(cutoff = now() - TRASH_RETENTION_MS)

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

    override suspend fun restore(id: String) {
        if (dao.restore(id, now()) > 0) {
            onChanged()
        }
    }

    override suspend fun deleteForever(id: String, isGuest: Boolean): DeleteForeverResult {
        if (isGuest) {
            return if (dao.deleteForever(id) > 0) DeleteForeverResult.Deleted else DeleteForeverResult.NotFound
        }
        if (dao.deleteForeverIfSynced(id) > 0) return DeleteForeverResult.Deleted
        val existing = dao.getForSync(id)
        return if (existing != null && existing.deletedAt != null && existing.pendingSync) {
            onChanged()
            DeleteForeverResult.SyncingFirst
        } else {
            DeleteForeverResult.NotFound
        }
    }

    override suspend fun emptyDeleted(isGuest: Boolean): EmptyTrashResult {
        if (isGuest) {
            return EmptyTrashResult(deletedCount = dao.emptyDeleted(), pendingCount = 0)
        }
        val deleted = dao.emptyDeletedIfSynced()
        val pending = dao.countPendingDeleted()
        if (pending > 0) onChanged()
        return EmptyTrashResult(deletedCount = deleted, pendingCount = pending)
    }

    override suspend fun purgeExpired(isGuest: Boolean): EmptyTrashResult {
        val cutoff = now() - TRASH_RETENTION_MS
        if (isGuest) {
            return EmptyTrashResult(deletedCount = dao.purgeExpired(cutoff), pendingCount = 0)
        }
        val deleted = dao.purgeExpiredIfSynced(cutoff)
        val pending = dao.countPendingExpired(cutoff)
        if (pending > 0) onChanged()
        return EmptyTrashResult(deletedCount = deleted, pendingCount = pending)
    }

    private fun Flow<List<NoteEntity>>.mapNotes(): Flow<List<Note>> =
        map { entities -> entities.map { it.toNote() } }
}
