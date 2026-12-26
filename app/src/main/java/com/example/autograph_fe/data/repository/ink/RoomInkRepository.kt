package com.example.autograph_fe.data.repository.ink

import com.example.autograph_fe.data.local.dao.InkStrokeDao
import com.example.autograph_fe.data.local.dao.NoteDao
import com.example.autograph_fe.data.local.entity.InkStrokeEntity
import com.example.autograph_fe.data.local.mapper.toInkStroke
import com.example.autograph_fe.data.model.ColorHex
import com.example.autograph_fe.data.model.InkStroke
import com.example.autograph_fe.data.model.PointsCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomInkRepository(
    private val dao: InkStrokeDao,
    private val noteDao: NoteDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val onChanged: () -> Unit = {},
) : InkRepository {

    override fun observeStrokes(noteId: String): Flow<List<InkStroke>> =
        dao.observeForNote(noteId).map { rows -> rows.map { it.toInkStroke() } }

    override suspend fun addStroke(noteId: String, tool: String, color: Int, width: Float, points: FloatArray): String {
        val id = UUID.randomUUID().toString()
        val time = now()
        dao.insert(
            InkStrokeEntity(
                id = id,
                noteId = noteId,
                tool = tool,
                color = ColorHex.toHex(color),
                width = width,
                points = PointsCodec.encode(points),
                zIndex = dao.nextZIndex(noteId),
                createdAt = time,
                updatedAt = time,
                deletedAt = null,
                pendingSync = true,
            )
        )
        noteDao.setHasInk(noteId, hasInk = true, now = time)
        onChanged()
        return id
    }

    override suspend fun softDelete(noteId: String, ids: List<String>) {
        if (ids.isEmpty()) return
        val time = now()
        dao.softDelete(ids, time)
        if (dao.countForNote(noteId) == 0) noteDao.setHasInk(noteId, hasInk = false, now = time)
        onChanged()
    }

    override suspend fun restore(noteId: String, ids: List<String>) {
        if (ids.isEmpty()) return
        val time = now()
        dao.restore(ids, time)
        noteDao.setHasInk(noteId, hasInk = true, now = time)
        onChanged()
    }
}
