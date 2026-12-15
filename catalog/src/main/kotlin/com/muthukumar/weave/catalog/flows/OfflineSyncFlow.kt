package com.muthukumar.weave.catalog.flows

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveSyncIndicator
import com.muthukumar.weave.components.WeaveSyncState
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.catalog.flows.fake.OfflineRoute
import com.muthukumar.weave.catalog.flows.fake.OfflineSyncState
import com.muthukumar.weave.templates.WeaveFormScreen
import com.muthukumar.weave.templates.WeaveListScreen
import com.muthukumar.weave.templates.WeaveScreenStatus
import com.muthukumar.weave.templates.WeaveStatusKind
import com.muthukumar.weave.templates.WeaveStatusScreen
import java.time.Instant
import kotlinx.coroutines.delay

/** The offline flow's state, kept across rotation and process death by its saver (a running sync starts again). */
@Composable
internal fun rememberOfflineSyncState(now: () -> Instant = { Instant.now() }): OfflineSyncState =
    rememberSaveable(saver = OfflineSyncState.saver(now)) { OfflineSyncState(now) }

/**
 * Example flow F11, offline and sync: a [WeaveListScreen] of notes with a
 * [WeaveSyncIndicator] in its top bar. "Go offline" in the overflow menu keeps the saved notes under the
 * template's offline banner; editing a note there waits as pending. "Go online" syncs, fails once, and the
 * failed pill's Retry (the retry [WeaveSyncIndicator] is built for — a single sync of the current screen,
 * not an integration to reconnect) syncs for real. Two more menu entries show the empty cache offline and the
 * rate-limited status screen with its countdown.
 *
 * Time and delays are parameters: a test pins [OfflineSyncFlow]'s state clock and sets both delays to zero, so
 * nothing waits on a real network, permission or sleep. The running sync and save are driven by two
 * [LaunchedEffect]s in this file; if a finger (or going offline) interrupts one, the effect restarts cleanly
 * the next time the state asks for it. Copy this file and the fake data file into an app and replace the state
 * with a real store behind the same plain functions.
 *
 * @param modifier applied to the outer screen.
 * @param state the flow's state; the default is remembered and saved.
 * @param syncDelayMillis how long a sync runs before it answers; tests pass zero.
 * @param saveDelayMillis how long a save runs before it answers; tests pass zero.
 * @param rateLimitMillis how long the rate-limited screen makes the person wait; tests pass zero or a short time.
 * @param onExit called by the notes screen's Back button at the root of the flow; null hides the button.
 */
@Composable
internal fun OfflineSyncFlow(
    modifier: Modifier = Modifier,
    state: OfflineSyncState = rememberOfflineSyncState(),
    syncDelayMillis: Long = 900L,
    saveDelayMillis: Long = 600L,
    rateLimitMillis: Long = 30_000L,
    onExit: (() -> Unit)? = null,
) {
    // A finger interrupts a running sync or save: the effect is cancelled when the flag falls (going offline
    // stops a sync) and starts again from the top the next time the flag rises. Finishing is idempotent in the
    // state holder, so a late answer after an interruption does nothing.
    LaunchedEffect(state.syncing, state.syncRun) {
        if (state.syncing) {
            delay(syncDelayMillis)
            state.finishSync()
        }
    }
    LaunchedEffect(state.saving) {
        if (state.saving) {
            delay(saveDelayMillis)
            state.finishSave()
        }
    }
    WeaveScreens(
        stack = state.stack,
        modifier = modifier,
        onBack = { state.goBack() },
    ) { route ->
        when (route) {
            OfflineRoute.Notes -> NotesHome(
                state = state,
                rateLimitMillis = rateLimitMillis,
                onExit = onExit,
            )
            OfflineRoute.EmptyCache -> WeaveStatusScreen(
                kind = WeaveStatusKind.Offline,
                message = "No notes are saved on this phone yet. Connect to load your notes.",
                primaryText = "Go online",
                onPrimary = state::returnFromEmptyCache,
                onBack = { state.goBack() },
            )
            OfflineRoute.RateLimited -> WeaveStatusScreen(
                kind = WeaveStatusKind.RateLimited,
                retryAt = state.retryAt,
                onPrimary = { state.goBack() },
                onBack = { state.goBack() },
            )
        }
    }
}

@Composable
private fun NotesHome(
    state: OfflineSyncState,
    rateLimitMillis: Long,
    onExit: (() -> Unit)?,
) {
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    val form = rememberWeaveFormState()
    val titleField = form.field("title") { if (it.isBlank()) "Give the note a title" else null }
    val bodyField = form.field("body") { null }
    val editing = state.editingNote
    // A waiting edit outranks being offline here: the list's own banner already says so, and the count is
    // what the person needs next.
    val syncState = when {
        state.syncing -> WeaveSyncState.Syncing
        state.syncFailed -> WeaveSyncState.Failed
        state.pendingCount > 0 -> WeaveSyncState.Pending
        !state.online -> WeaveSyncState.Offline
        else -> WeaveSyncState.Synced
    }

    // A fresh form for each note opened, reset and filled here — never while the sheet is closing, and never
    // again after a rotation (the form's own saved state, and filledFor, both survive it).
    var filledFor by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(editing?.id) {
        val note = editing
        if (note == null) {
            filledFor = null
            return@LaunchedEffect
        }
        if (filledFor != note.id) {
            form.reset()
            titleField.value = note.title
            bodyField.value = note.body
            filledFor = note.id
        }
    }

    Box {
        WeaveListScreen(
            title = "Notes",
            items = state.notes,
            key = { it.id },
            status = if (state.online) WeaveScreenStatus.Content else WeaveScreenStatus.Offline,
            onBack = onExit,
            actions = {
                // The pill gives way first: at large text its words ellipsize rather than push the menu off screen.
                WeaveSyncIndicator(
                    state = syncState,
                    modifier = Modifier.weight(1f, fill = false),
                    lastSynced = if (syncState == WeaveSyncState.Synced) state.lastSyncedAt else null,
                    pendingCount = state.pendingCount,
                    onRetry = if (syncState == WeaveSyncState.Failed) state::retrySync else null,
                )
                Box {
                    WeaveIconButton(Weave.icons.more, "More actions", { menuOpen = true })
                    WeaveMenu(menuOpen, { menuOpen = false }) {
                        if (state.online) {
                            WeaveMenuItem(
                                "Go offline",
                                { menuOpen = false; state.goOffline() },
                                icon = Weave.icons.cloudOff,
                            )
                        } else {
                            WeaveMenuItem(
                                "Go online",
                                { menuOpen = false; state.goOnline() },
                                icon = Weave.icons.cloud,
                            )
                        }
                        WeaveMenuItem(
                            "Show an empty cache",
                            { menuOpen = false; state.showEmptyCache() },
                            icon = Weave.icons.file,
                        )
                        WeaveMenuItem(
                            "Too many requests",
                            { menuOpen = false; state.showRateLimited(rateLimitMillis) },
                            icon = Weave.icons.timer,
                        )
                    }
                }
            },
            item = { note, _ ->
                WeaveListRow(
                    title = note.title,
                    subtitle = if (note.body.isBlank()) note.updatedLabel else "${note.updatedLabel} · ${note.body}",
                    onClick = { state.beginEdit(note.id) },
                )
            },
        )

        WeaveFormScreen(
            visible = editing != null,
            title = "Edit note",
            form = form,
            onSave = { state.requestSave(titleField.value, bodyField.value) },
            onDismiss = state::cancelEdit,
            saving = state.saving,
            dirty = editing != null && (titleField.value != editing.title || bodyField.value != editing.body),
        ) {
            WeaveTextField(
                titleField.value,
                { titleField.value = it },
                Modifier.weaveFormField(titleField),
                label = "Title",
                placeholder = "Note title",
                error = titleField.error,
            )
            WeaveTextField(
                bodyField.value,
                { bodyField.value = it },
                Modifier.weaveFormField(bodyField),
                label = "Notes",
                placeholder = "Write the note",
                singleLine = false,
                minLines = 3,
                helper = "Saved on this phone first",
                error = bodyField.error,
            )
        }
    }
}
