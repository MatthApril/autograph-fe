package com.example.autograph_fe.data.sync

import androidx.room.withTransaction
import com.example.autograph_fe.data.local.AppDatabase
import com.example.autograph_fe.data.preferences.UserPreferences
import com.example.autograph_fe.data.remote.services.*
import kotlinx.coroutines.flow.first

class SyncRepository(private val db: AppDatabase, private val prefs: UserPreferences,
                     private val api: SyncService,
                     private val initialApi: InitialDataService) {
    suspend fun hasPendingChanges(): Boolean = db.withTransaction {
        db.folderDao().getPending().isNotEmpty() ||
            db.noteDao().getPending().isNotEmpty() ||
            db.inkStrokeDao().getPending().isNotEmpty()
    }

    /** Fetch the server snapshot used to render Home. Pending local edits win. */
    suspend fun loadInitialData() {
        prefs.setInitialDataLoaded(false)
        prefs.setSyncInProgress(true)
        try {
            val remoteFolders = requireNotNull(initialApi.getFolders().data)
            val remoteNotes = requireNotNull(initialApi.getNotes().data)
            db.withTransaction {
                val folders = db.folderDao()
                val notes = db.noteDao()
                for (row in remoteFolders) {
                    val remote = row.toSyncRow().toFolder()
                    val local = folders.getForSync(remote.id)
                    if (local == null || !local.pendingSync) folders.upsert(remote)
                }
                for (row in remoteNotes) {
                    val remote = row.toSyncRow().toNote()
                    val local = notes.getForSync(remote.id)
                    if (local == null || !local.pendingSync) notes.upsert(remote)
                }
            }
            prefs.setInitialDataLoaded(true)
        } finally {
            prefs.setSyncInProgress(false)
        }
    }

    suspend fun sync(): Boolean {
        prefs.setSyncInProgress(true)
        return try {
            syncInternal()
        } finally {
            prefs.setSyncInProgress(false)
        }
    }

    private suspend fun syncInternal(): Boolean {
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
            applyPull(pull, preservePending = false)
        }
        // Never advance cursor before Room commits.
        val rejected = push?.rejected?.values?.any { it.isNotEmpty() } == true
        if (!rejected) prefs.saveSync(pull.cursor)
        return !rejected
    }

    private suspend fun applyPull(pull: PullResult, preservePending: Boolean) {
        val folders = db.folderDao()
        val notes = db.noteDao()
        val ink = db.inkStrokeDao()

        // Apply parent tables first. A fresh local pending edit wins until pushed.
        for (row in pull.folders) {
            val remote = row.toFolder()
            val local = folders.getForSync(remote.id)
            if (shouldApply(local?.pendingSync, local?.updatedAt, remote.updatedAt, preservePending)) {
                folders.upsert(remote)
            }
        }
        for (row in pull.notes) {
            val remote = row.toNote()
            val local = notes.getForSync(remote.id)
            if (shouldApply(local?.pendingSync, local?.updatedAt, remote.updatedAt, preservePending)) {
                notes.upsert(remote)
            }
        }
        for (row in pull.ink_strokes) {
            val remote = row.toStroke()
            val local = ink.getForSync(remote.id)
            if (shouldApply(local?.pendingSync, local?.updatedAt, remote.updatedAt, preservePending)) {
                ink.upsert(remote)
            }
        }
        for (row in pull.folders) {
            val folder = folders.getForSync(row["id"] as String)
            if (folder?.deletedAt != null) notes.detachDeletedFolder(folder.id)
        }
    }

    private fun shouldApply(
        localPending: Boolean?,
        localUpdatedAt: Long?,
        remoteUpdatedAt: Long,
        preservePending: Boolean,
    ): Boolean = localPending == null ||
        (!localPending && remoteUpdatedAt >= requireNotNull(localUpdatedAt)) ||
        (!preservePending && localPending && remoteUpdatedAt > requireNotNull(localUpdatedAt))
}
