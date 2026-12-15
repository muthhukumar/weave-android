package com.muthukumar.weave.catalog.flows

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveBottomActionBar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveRadioList
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSheet
import com.muthukumar.weave.components.WeaveSnackbarDuration
import com.muthukumar.weave.components.WeaveSnackbarHost
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveSnackbarResult
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.rememberWeaveSelectionState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.catalog.flows.fake.Bill
import com.muthukumar.weave.catalog.flows.fake.BillFilter
import com.muthukumar.weave.catalog.flows.fake.BillSort
import com.muthukumar.weave.catalog.flows.fake.RecordsCrudState
import com.muthukumar.weave.catalog.flows.fake.RecordsRoute
import com.muthukumar.weave.templates.WeaveDetailScreen
import com.muthukumar.weave.templates.WeaveFormScreen
import com.muthukumar.weave.templates.WeaveListScreen
import com.muthukumar.weave.weaveHeading
import java.time.Instant
import kotlinx.coroutines.delay

/** The records flow's state, kept across rotation and process death by its saver (a running save or Undo starts again). */
@Composable
internal fun rememberRecordsCrudState(now: () -> Instant = { Instant.now() }): RecordsCrudState =
    rememberSaveable(saver = RecordsCrudState.saver(now)) { RecordsCrudState(now) }

/**
 * Example flow F1, records CRUD: a [WeaveListScreen] of household bills (search, a filter sheet, a sort sheet and
 * sections by month) whose rows open a [WeaveDetailScreen]; Edit opens a [WeaveFormScreen] where a blank title is
 * refused and a fixed one saves back to the detail; Delete asks in a dialog and returns to the list with an Undo
 * snackbar that puts the bill back where it stood; a long press starts selection, and Archive takes the chosen
 * bills away with an Undo of their own.
 *
 * All state lives in one [RecordsCrudState]; the screens are a stack in [WeaveScreens], so coming back lands on the
 * list at the same scroll place, with the search, filter and selection as they were. Copy this file and
 * [com.muthukumar.weave.catalog.flows.fake.RecordsCrudFlowData] into an app, replace the fake bills with a real
 * store behind the same plain functions, and keep the stack.
 *
 * Time is a parameter: the state's clock answers "is Undo still in time", and [undoWindowMillis] is how long it
 * stays. [saveDelayMillis] is how long a save runs; tests pass zero. Nothing here touches a network or the device.
 *
 * @param modifier applied to the outer screen.
 * @param state the flow's state; the default is remembered and saved.
 * @param saveDelayMillis how long a save runs before it lands; tests pass zero.
 * @param undoWindowMillis how long Undo stays honest after a delete or an archive.
 * @param onExit called by the list's Back button at the root of the flow; null hides the button.
 */
@Composable
internal fun RecordsCrudFlow(
    modifier: Modifier = Modifier,
    state: RecordsCrudState = rememberRecordsCrudState(),
    saveDelayMillis: Long = 600L,
    undoWindowMillis: Long = 8_000L,
    onExit: (() -> Unit)? = null,
) {
    val snackbar = remember { WeaveSnackbarHostState() }
    val selection = rememberWeaveSelectionState<Any>()
    val shortMillis = Weave.timing.snackbarShort
    // A save interrupted by a finger or a rotation: the effect is cancelled and, because the saver kept the
    // save's captured words, starts again and lands the same save — never a newer one typed in meanwhile.
    LaunchedEffect(state.saving) {
        if (state.saving) {
            delay(saveDelayMillis)
            state.finishSave()
        }
    }
    // One Undo at a time, held by the state: a second delete replaces it (the first bill stays deleted), and a
    // rotation re-shows the same Undo with the time it had left. Tapping Undo after its moment is refused by
    // the state, not rediscovered here.
    LaunchedEffect(state.pendingUndo?.token) {
        val pending = state.pendingUndo ?: return@LaunchedEffect
        val remaining = pending.expiresAtMillis - state.nowMillis()
        if (remaining <= 0L) {
            state.dismissUndo(pending.token)
            return@LaunchedEffect
        }
        val result = snackbar.show(
            message = pending.message,
            actionLabel = "Undo",
            duration = if (remaining <= shortMillis) WeaveSnackbarDuration.Short else WeaveSnackbarDuration.Long,
            countdown = true,
        )
        if (result == WeaveSnackbarResult.ActionPerformed) {
            state.undoPending()
        } else {
            state.dismissUndo(pending.token)
        }
    }
    Box(modifier.fillMaxSize()) {
        WeaveScreens(
            stack = state.stack,
            modifier = Modifier.fillMaxSize(),
            onBack = { state.goBack() },
        ) { route ->
            when (route) {
                RecordsRoute.RecordsList -> RecordsList(
                    state = state,
                    selection = selection,
                    undoWindowMillis = undoWindowMillis,
                    onExit = onExit,
                )
                RecordsRoute.BillDetail -> {
                    val bill = state.detailBill
                    if (bill != null) {
                        BillDetail(state, bill, undoWindowMillis)
                    } else {
                        RecordsList(state, selection, undoWindowMillis, onExit)
                    }
                }
                RecordsRoute.BillEdit -> {
                    val bill = state.detailBill
                    if (bill != null) {
                        BillEdit(state, bill)
                    } else if (state.current == RecordsRoute.BillEdit) {
                        RecordsList(state, selection, undoWindowMillis, onExit)
                    }
                }
            }
        }
        WeaveSnackbarHost(
            snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
        )
    }
}

@Composable
private fun RecordsList(
    state: RecordsCrudState,
    selection: WeaveSelectionState<Any>,
    undoWindowMillis: Long,
    onExit: (() -> Unit)?,
) {
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var sortOpen by rememberSaveable { mutableStateOf(false) }
    val shown = state.visibleBills()
    WeaveListScreen(
        title = "Bills",
        items = shown,
        key = { it.id },
        query = state.query,
        onQueryChange = { state.query = it },
        filters = if (state.filter == BillFilter.All) {
            emptyList()
        } else {
            listOf(WeaveActiveFilter("status", state.filter.label))
        },
        onRemoveFilter = { state.filter = BillFilter.All },
        onClearFilters = { state.filter = BillFilter.All },
        onOpenFilters = { filterOpen = true },
        selection = selection,
        selectionActions = listOf(
            WeaveIconAction(
                icon = Weave.icons.archive,
                contentDescription = "Archive",
                onClick = {
                    val ids = selection.selected.mapNotNull { it as? Int }
                    if (state.archiveBills(ids, undoWindowMillis)) selection.clear()
                },
            ),
        ),
        onBack = onExit,
        actions = {
            WeaveIconButton(Weave.icons.filter, "Filter bills", { filterOpen = true })
            WeaveIconButton(Weave.icons.sliders, "Sort bills", { sortOpen = true })
        },
        section = { it.section },
        empty = {
            WeaveEmptyState(
                title = "No bills yet",
                message = "Add a bill and it will be listed here by month.",
                icon = Weave.icons.receipt,
            )
        },
        noResults = {
            WeaveEmptyState(
                title = "No bills match",
                message = "Try another search, or clear the filter.",
                icon = Weave.icons.search,
            )
        },
        item = { bill, selected ->
            WeaveListRow(
                title = bill.title,
                subtitle = "${WeaveFormat.amount(bill.amountMinor, "INR")} · ${bill.payee} · ${bill.dueLabel()}",
                leading = { WeaveIconTile(Weave.icons.receipt) },
                checked = if (selection.active) selected else null,
                onClick = {
                    if (selection.active) selection.toggle(bill.id as Any) else state.openBill(bill.id)
                },
                onLongClick = {
                    if (!selection.active) {
                        selection.enter()
                        selection.select(bill.id as Any)
                    } else {
                        selection.toggle(bill.id as Any)
                    }
                },
                a11yActions = listOf(
                    WeaveA11yAction(if (selected) "Deselect ${bill.title}" else "Select ${bill.title}") {
                        if (!selection.active) selection.enter()
                        selection.toggle(bill.id as Any)
                    },
                ),
                modifier = Modifier.testTag("bill-${bill.id}"),
            )
        },
    )
    WeaveSheet(
        visible = filterOpen,
        onDismiss = { filterOpen = false },
        title = "Filter bills",
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
        ) {
            WeaveText("Show", style = Weave.type.titleSmall, modifier = Modifier.weaveHeading())
            WeaveRadioList(
                options = BillFilter.entries,
                selected = state.filter,
                onSelect = { state.filter = it },
                label = { it.label },
            )
            WeaveButton("Done", { filterOpen = false })
        }
    }
    WeaveOptionSheet(
        visible = sortOpen,
        onDismiss = { sortOpen = false },
        title = "Sort bills",
        options = BillSort.entries,
        selected = state.sort,
        onSelect = {
            state.sort = it
            sortOpen = false
        },
        label = { it.label },
    )
}

@Composable
private fun BillDetail(state: RecordsCrudState, bill: Bill, undoWindowMillis: Long) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    WeaveDetailScreen(
        title = bill.title,
        onBack = { state.goBack() },
        hero = {
            WeaveHeroHeader(
                title = bill.title,
                subtitle = "${bill.payee} · ${bill.dueLabel()}",
                leading = { WeaveIconTile(Weave.icons.receipt) },
                meta = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveMetaChip(if (bill.paid) "Paid" else "Due", icon = Weave.icons.calendar)
                        WeaveMetaChip(bill.category, icon = Weave.icons.tag)
                    }
                },
            )
        },
        actions = {
            WeaveIconButton(Weave.icons.edit, "Edit bill", { state.openEdit() })
        },
        menu = { dismiss ->
            WeaveMenuItem("Edit", onClick = { dismiss(); state.openEdit() }, icon = Weave.icons.edit)
            WeaveMenuItem(
                "Archive bill",
                onClick = { dismiss(); state.archiveBills(listOf(bill.id), undoWindowMillis) },
                icon = Weave.icons.archive,
            )
        },
        bottomBar = {
            WeaveBottomActionBar(
                leading = {
                    Column {
                        WeaveText("Amount", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        WeaveAmountText(minor = bill.amountMinor, currency = "INR")
                    }
                },
                actions = {
                    WeaveButton("Edit", { state.openEdit() }, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Delete", { confirmDelete = true }, kind = WeaveButtonKind.Danger)
                },
            )
        },
        content = {
            item(key = "details", contentType = "details") {
                Column(Modifier.fillMaxWidth()) {
                    WeaveSectionHeader("Details")
                    WeaveDetailGroup(Modifier.padding(horizontal = Weave.space.space4)) {
                        row("Title", bill.title)
                        row("Paid to", bill.payee)
                        row("Amount", WeaveFormat.amount(bill.amountMinor, "INR"), emphasis = true)
                        row("Due", bill.dueLabel())
                        row("Status", if (bill.paid) "Paid" else "Due")
                        row("Category", bill.category)
                        if (bill.note.isNotBlank()) row("Note", bill.note)
                    }
                }
            }
        },
    )
    WeaveDialog(
        visible = confirmDelete,
        onDismiss = { confirmDelete = false },
        title = "Delete bill?",
        text = "“${bill.title}” will be removed from your bills. Undo in the list brings it back.",
        confirmText = "Delete",
        onConfirm = {
            confirmDelete = false
            state.deleteBillAndLeave(bill.id, undoWindowMillis)
        },
        danger = true,
        icon = Weave.icons.delete,
    )
}

@Composable
private fun BillEdit(state: RecordsCrudState, bill: Bill) {
    val form = rememberWeaveFormState()
    val titleField = form.field("title") { if (it.isBlank()) "Give the bill a title" else null }
    val payeeField = form.field("payee") { null }
    val noteField = form.field("note") { null }
    // A fresh form for the bill opened, filled here once — never while the sheet is closing, and never again
    // after a rotation (the form's own saved state and filledFor both survive it).
    var filledFor by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(bill.id) {
        if (filledFor != bill.id) {
            form.reset()
            titleField.value = bill.title
            payeeField.value = bill.payee
            noteField.value = bill.note
            filledFor = bill.id
        }
    }
    var discardAsk by rememberSaveable { mutableStateOf(false) }
    val formDirty = titleField.value != bill.title || payeeField.value != bill.payee || noteField.value != bill.note
    // Back on the form is this handler's, registered after the stack's: a dirty form asks here (the form's own
    // X asks the same question from inside), a clean one just pops, and a saving one refuses.
    BackHandler(enabled = true) {
        when {
            state.saving -> Unit
            formDirty -> discardAsk = true
            else -> state.cancelEdit()
        }
    }
    WeaveFormScreen(
        visible = true,
        title = "Edit bill",
        form = form,
        onSave = { state.requestSave(titleField.value, payeeField.value, noteField.value) },
        onDismiss = {
            state.cancelEdit()
            filledFor = null
        },
        saving = state.saving,
        dirty = formDirty,
    ) {
        WeaveTextField(
            titleField.value,
            { titleField.value = it },
            Modifier.weaveFormField(titleField).testTag("bill-title"),
            label = "Title",
            placeholder = "Bill title",
            error = titleField.error,
            maxLength = BillTitleMaxLength,
            clearable = true,
        )
        WeaveTextField(
            payeeField.value,
            { payeeField.value = it },
            Modifier.weaveFormField(payeeField).testTag("bill-payee"),
            label = "Paid to",
            placeholder = "Who is it paid to?",
            error = payeeField.error,
        )
        WeaveTextField(
            noteField.value,
            { noteField.value = it },
            Modifier.weaveFormField(noteField).testTag("bill-note"),
            label = "Note",
            placeholder = "Add a note",
            singleLine = false,
            minLines = 3,
            error = noteField.error,
            maxLength = BillNoteMaxLength,
        )
    }
    WeaveDialog(
        visible = discardAsk,
        onDismiss = { discardAsk = false },
        title = "Discard changes?",
        text = "Your changes to this bill have not been saved.",
        confirmText = "Discard",
        onConfirm = {
            discardAsk = false
            state.cancelEdit()
        },
        danger = true,
    )
}

/** The title limit the edit form carries, from the fake data's own constant. */
private val BillTitleMaxLength: Int = RecordsCrudState.TITLE_MAX_LENGTH

/** The note limit the edit form carries, from the fake data's own constant. */
private val BillNoteMaxLength: Int = RecordsCrudState.NOTE_MAX_LENGTH

/** "Due 28 Dec" for a bill, in the flow's plain English. */
private fun Bill.dueLabel(): String {
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return "Due ${due.dayOfMonth} ${months[due.monthValue - 1]}"
}