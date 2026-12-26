package com.example.autograph_fe.data.sync

import androidx.room.withTransaction
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.remote.services.*
import kotlinx.coroutines.flow.first

class SyncRepository(private val db: AppDatabase, private val prefs: UserPreferences,
                     private val api: SyncService) {
    suspend fun sync(): Boolean {
        val folders = db.folderDao()
        val notes = db.noteDao()
        val ink = db.inkStrokeDao()
        // Snapshot pending rows atomically; never acknowledge a later edit.
        val outgoing = db.withTransaction {
            mapOf("folders" to folders.getPending().map { it.toWire() },
                "notes" to notes.getPending().map { it.toWire() },
                "ink_strokes" to ink.getPending().map { it.toWire() })
        }
        val push = if (outgoing.values.any { it.isNotEmpty() })
            requireNotNull(api.push(outgoing).data) else null
        // A stale write may be older than our cursor. Force a full pull on any skipped row.
        val since = if (push?.skipped?.values?.any { it.isNotEmpty() } == true) null
                    else prefs.syncCursor.first()
        val pull = requireNotNull(api.pull(since).data)
        db.withTransaction {
            suspend fun ack(table: String, mark: suspend (String, Long) -> Int) {
                val rows = push?.accepted?.get(table).orEmpty() + push?.skipped?.get(table).orEmpty()
                for (row in rows) mark(row["id"] as String, requireNotNull(parseDate(row["updated_at"])))
            }
            ack("folders", folders::markSynced)
            ack("notes", notes::markSynced)
            ack("ink_strokes", ink::markSynced)
            // Apply parent tables first. A fresh local pending edit wins until pushed.
            for (row in pull.folders) {
                val remote = row.toFolder()
                val local = folders.getForSync(remote.id)
                if (local == null || (!local.pendingSync && remote.updatedAt >= local.updatedAt) ||
                    (local.pendingSync && remote.updatedAt > local.updatedAt)) folders.upsert(remote)
            }
            for (row in pull.notes) {
                val remote = row.toNote()
                val local = notes.getForSync(remote.id)
                if (local == null || (!local.pendingSync && remote.updatedAt >= local.updatedAt) ||
                    (local.pendingSync && remote.updatedAt > local.updatedAt)) notes.upsert(remote)
            }
            for (row in pull.ink_strokes) {
                val remote = row.toStroke()
                val local = ink.getForSync(remote.id)
                if (local == null || (!local.pendingSync && remote.updatedAt >= local.updatedAt) ||
                    (local.pendingSync && remote.updatedAt > local.updatedAt)) ink.upsert(remote)
            }
            for (row in pull.folders) {
                val folder = folders.getForSync(row["id"] as String)
                if (folder?.deletedAt != null) notes.detachDeletedFolder(folder.id)
            }
        }
        // Never advance cursor before Room commits.
        val rejected = push?.rejected?.values?.any { it.isNotEmpty() } == true
        if (!rejected) prefs.saveSync(pull.cursor)
        return !rejected
    }
}
