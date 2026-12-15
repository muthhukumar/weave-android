package com.muthukumar.weave.catalog.flows.fake

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import java.time.Instant

/** One note in the offline flow: its words, when it was last edited, and whether that edit still waits to sync. */
@Immutable
internal data class SyncNote(
    val id: Int,
    val title: String,
    val body: String,
    val updatedLabel: String,
    val pending: Boolean = false,
)

/** The notes the offline flow starts with. */
internal val sampleNotes: List<SyncNote> = listOf(
    SyncNote(1, "Chai with Ananya", "Ask Ananya about the Mysore trip photos", "Edited 12m ago"),
    SyncNote(2, "Electricity bill ₹1,240", "TNEB due 28 Dec · pay from the UPI app", "Edited yesterday"),
    SyncNote(3, "Train to Madurai", "Book a window seat · coach S4", "Edited 2 days ago"),
    SyncNote(4, "दवाई लेनी है", "Pharmacy near the station, before 9 PM", "Edited today"),
    SyncNote(5, "Gift for Amma", "Silk saree from T Nagar · ₹3,499", "Edited last week"),
)

/** Every screen in the offline flow, root first. The edit form is an overlay over the notes, not a screen. */
internal enum class OfflineRoute {
    Notes,
    EmptyCache,
    RateLimited,
}

/**
 * Everything the offline flow remembers, in one small holder with plain functions: no ViewModel and no library,
 * so the file can be copied into an app as it is. The caller owns time and delays: [now] is the clock the flow
 * reads (tests pin it), and the sync and save delays are parameters of the flow composable, so a test sets them
 * to zero and never waits. Nothing here touches a network, a permission or the device storage.
 *
 * Sync in one paragraph: an edit made offline waits ([pendingCount] counts the notes waiting). Going online
 * starts a sync; the first one fails on purpose ([failNextSync]) so the retry path can be walked, every later
 * one succeeds and clears the waiting notes. A sync that is running ignores a second start, and finishing one
 * that never started does nothing.
 *
 * The stack, notes, connection and sync flags survive rotation and process death (see [saver]). A sync that was
 * running starts again, so no edit waits forever; a save that was running is asked for again in the open form.
 */
@Stable
internal class OfflineSyncState(
    private val now: () -> Instant = { Instant.now() },
) {
    var stack: List<OfflineRoute> by mutableStateOf(listOf(OfflineRoute.Notes))

    /** The screen on top. */
    val current: OfflineRoute get() = stack.last()

    var notes: List<SyncNote> by mutableStateOf(sampleNotes)

    var online: Boolean by mutableStateOf(true)

    var syncing: Boolean by mutableStateOf(false)

    var syncFailed: Boolean by mutableStateOf(false)

    var failNextSync: Boolean by mutableStateOf(true)

    var lastSyncedAt: Instant? by mutableStateOf(null)

    var retryAt: Instant? by mutableStateOf(null)

    var editingId: Int? by mutableStateOf(null)

    var saving: Boolean by mutableStateOf(false)

    /** Counts the syncs that were started, so that one that follows another at once still gets its own run. */
    var syncRun: Int by mutableStateOf(0)
        private set

    /** The notes as the running sync took them along. */
    private var sending: List<SyncNote> = emptyList()

    private var saveTitle: String = ""
    private var saveBody: String = ""

    /** How many notes hold an edit that has not synced yet. */
    val pendingCount: Int get() = notes.count { it.pending }

    /** The note the edit form is showing, or null when it is closed. */
    val editingNote: SyncNote? get() = notes.firstOrNull { it.id == editingId }

    fun goBack(): Boolean {
        if (stack.size <= 1) return false
        stack = stack.dropLast(1)
        return true
    }

    fun goOffline() {
        if (!online) return
        online = false
        syncing = false
        syncFailed = false
    }

    fun goOnline() {
        if (online) return
        online = true
        if (pendingCount > 0) beginSync()
    }

    /** Starts a sync when there is something to send; a second start while one runs does nothing. */
    fun beginSync() {
        if (!online || syncing || pendingCount == 0) return
        sending = notes.filter { it.pending }
        syncRun++
        syncing = true
        syncFailed = false
    }

    /** The retry on the failed sync pill: the same start, refused while a sync is already running. */
    fun retrySync() = beginSync()

    /**
     * Ends the running sync: the first one fails, later ones clear the edits they sent and stamp the time. A note
     * that was edited while the sync was on its way still waits, and goes out with a sync of its own.
     * Finishing a sync that never started (or was stopped by going offline) does nothing.
     */
    fun finishSync() {
        if (!syncing) return
        syncing = false
        if (failNextSync) {
            failNextSync = false
            syncFailed = true
        } else {
            syncFailed = false
            notes = notes.map { if (it in sending) it.copy(pending = false) else it }
            lastSyncedAt = now()
            beginSync()
        }
    }

    /** The second way in: no notes are saved on this phone and there is no connection to fetch them. */
    fun showEmptyCache() {
        online = false
        syncing = false
        syncFailed = false
        if (current != OfflineRoute.EmptyCache) stack = stack + OfflineRoute.EmptyCache
    }

    /** The other second way in: the service is throttling answers until [retryAt]. */
    fun showRateLimited(rateLimitMillis: Long) {
        retryAt = now().plusMillis(rateLimitMillis)
        if (current != OfflineRoute.RateLimited) stack = stack + OfflineRoute.RateLimited
    }

    /** "Go online" on the empty-cache screen: reconnect, then back to the notes. */
    fun returnFromEmptyCache() {
        if (current == OfflineRoute.EmptyCache) {
            online = true
            goBack()
            if (pendingCount > 0) beginSync()
        }
    }

    fun beginEdit(id: Int) {
        if (saving) return
        editingId = id
    }

    /** Closes the form without saving (the form already asked about unsaved words when they are dirty). */
    fun cancelEdit() {
        if (!saving) editingId = null
    }

    /** Asks to save the edit form's words; a second ask while the save runs does nothing. */
    fun requestSave(title: String, body: String) {
        if (saving || editingId == null) return
        saveTitle = title
        saveBody = body
        saving = true
    }

    /** Ends the running save: the note takes the new words and waits to sync, or syncs at once when online. */
    fun finishSave() {
        if (!saving) return
        saving = false
        val id = editingId ?: return
        notes = notes.map { note ->
            if (note.id == id) {
                note.copy(
                    title = saveTitle.trim(),
                    body = saveBody.trim(),
                    updatedLabel = "Edited just now",
                    pending = true,
                )
            } else {
                note
            }
        }
        editingId = null
        if (online) beginSync()
    }

    internal companion object {
        /**
         * Saves the stack, notes, connection and sync flags. [now] is the clock of the restored state; a sync that
         * was running starts again, because its edits never arrived.
         */
        fun saver(now: () -> Instant): Saver<OfflineSyncState, Any> = Saver(
            save = { state ->
                ArrayList<Any>(
                    listOf(
                        ArrayList(state.stack.map { it.name }),
                        ArrayList(
                            state.notes.map { note ->
                                ArrayList<Any>(listOf(note.id, note.title, note.body, note.updatedLabel, note.pending))
                            },
                        ),
                        state.online,
                        state.failNextSync,
                        state.syncFailed,
                        state.lastSyncedAt?.toEpochMilli() ?: -1L,
                        state.retryAt?.toEpochMilli() ?: -1L,
                        state.editingId ?: -1,
                    ),
                )
            },
            restore = { saved ->
                val parts = saved as List<*>
                OfflineSyncState(now).apply {
                    stack = (parts.getOrNull(0) as? List<*>)?.mapNotNull { entry ->
                        (entry as? String)?.let { name -> OfflineRoute.entries.firstOrNull { it.name == name } }
                    }?.ifEmpty { listOf(OfflineRoute.Notes) } ?: listOf(OfflineRoute.Notes)
                    notes = (parts.getOrNull(1) as? List<*>)?.mapNotNull { entry ->
                        val note = entry as? List<*> ?: return@mapNotNull null
                        SyncNote(
                            id = note.getOrNull(0) as? Int ?: return@mapNotNull null,
                            title = note.getOrNull(1) as? String ?: "",
                            body = note.getOrNull(2) as? String ?: "",
                            updatedLabel = note.getOrNull(3) as? String ?: "",
                            pending = note.getOrNull(4) as? Boolean ?: false,
                        )
                    }?.ifEmpty { sampleNotes } ?: sampleNotes
                    online = parts.getOrNull(2) as? Boolean ?: true
                    failNextSync = parts.getOrNull(3) as? Boolean ?: true
                    syncFailed = parts.getOrNull(4) as? Boolean ?: false
                    lastSyncedAt = (parts.getOrNull(5) as? Long)?.takeIf { it >= 0 }?.let { Instant.ofEpochMilli(it) }
                    retryAt = (parts.getOrNull(6) as? Long)?.takeIf { it >= 0 }?.let { Instant.ofEpochMilli(it) }
                    editingId = (parts.getOrNull(7) as? Int)?.takeIf { it >= 0 }
                    if (!syncFailed) beginSync()
                }
            },
        )
    }
}
