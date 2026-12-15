package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveDatePicker
import com.muthukumar.weave.components.WeaveDayPicker
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveDropdownField
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveFullScreenSheet
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val repeats = listOf("Never", "Daily", "Weekly", "Monthly")
private val projects = listOf("Inbox", "Home", "Work", "Errands")

/**
 * Recipe: creating something. The list stays put and the form rises over it in a [WeaveFullScreenSheet], because it
 * has several fields, a keyboard and pickers of its own: a menu, an option sheet and a date dialog all open over
 * it. Validation shows once a field was touched, a section appears only for weekly repeats, the action shows
 * progress, and closing with unsaved text asks first.
 */
@Composable
internal fun FormRecipe(onBack: () -> Unit) {
    var tasks by remember { mutableStateOf(sampleTasks) }
    var open by remember { mutableStateOf(false) }
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    WeaveScaffold(
        topBar = { WeaveTopBar("Tasks", onBack = onBack) },
        floatingAction = { WeaveFab(Weave.icons.add, "New task", { open = true }, text = "New task") },
        snackbarHostState = snackbar,
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
        ) {
            WeaveGroup { tasks.forEach { task -> item(task.id) { WeaveListRow(task.title, subtitle = task.due) } } }
        }
    }
    CreateTaskSheet(open, onClose = { open = false }) { title, due ->
        tasks = listOf(RecipeTask(tasks.maxOf { it.id } + 1, title, due)) + tasks
        open = false
        scope.launch { snackbar.show("Created “$title”") }
    }
}

@Composable
private fun CreateTaskSheet(open: Boolean, onClose: () -> Unit, onCreate: (title: String, due: String) -> Unit) {
    // A fresh form every time the sheet opens; while it closes it keeps what it shows.
    var draft by remember { mutableStateOf(TaskDraft()) }
    LaunchedEffect(open) { if (open) draft = TaskDraft() }
    val form = draft
    var discard by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    WeaveFullScreenSheet(
        open,
        onDismiss = {
            when {
                form.saving -> Unit
                form.title.isBlank() && form.notes.isBlank() -> onClose()
                else -> discard = true
            }
        },
        title = "New task",
        actionText = "Create",
        onAction = {
            form.touched = true
            if (form.title.isBlank()) {
                haptics.reject()
            } else {
                form.saving = true
                scope.launch {
                    delay(SAVE_DEMO_MS)
                    haptics.confirm()
                    onCreate(form.title.trim(), form.dueText ?: "No date")
                    form.saving = false
                }
            }
        },
        actionLoading = form.saving,
    ) {
        TaskForm(form)
        WeaveDialog(
            discard, { discard = false }, "Discard this task?", text = "What you typed is lost.",
            confirmText = "Discard", dismissText = "Keep editing", onConfirm = { discard = false; onClose() }, danger = true,
        )
    }
}

@Composable
private fun TaskForm(form: TaskDraft) {
    var projectOpen by remember { mutableStateOf(false) }
    var repeatOpen by remember { mutableStateOf(false) }
    var dateOpen by remember { mutableStateOf(false) }
    val priorities = listOf("Low", "Normal", "High")
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
        WeaveTextField(
            form.title, { form.title = it; form.touched = true }, label = "Title", placeholder = "What needs doing?",
            error = "Give the task a title".takeIf { form.touched && form.title.isBlank() },
        )
        WeaveTextField(form.notes, { form.notes = it }, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
        Box {
            WeaveDropdownField(form.project, { projectOpen = true }, label = "Project")
            WeaveMenu(projectOpen, { projectOpen = false }, matchAnchorWidth = true) {
                projects.forEach { WeaveMenuItem(it, { form.project = it; projectOpen = false }, selected = it == form.project) }
            }
        }
        WeaveDropdownField(form.dueText, { dateOpen = true }, label = "Due", placeholder = "No date")
        WeaveDropdownField(form.repeat, { repeatOpen = true }, label = "Repeat")
        WeaveVisible(form.repeat.takeIf { it == "Weekly" }) { WeaveDayPicker(form.days, { form.days = it }) }
        WeaveSegmented(priorities.indices.toList(), form.priority, { form.priority = it }, label = { priorities[it] })
        WeaveGroup {
            item { WeaveListRow("Remind me", subtitle = "At 9:00 on the due date", trailing = { WeaveSwitch(form.remind, { form.remind = it }) }) }
        }
    }
    WeaveOptionSheet(repeatOpen, { repeatOpen = false }, "Repeat", repeats, form.repeat, { form.repeat = it; repeatOpen = false }, { it })
    WeaveDatePicker(dateOpen, { dateOpen = false }, { form.date = it; dateOpen = false })
}

/** How long the demo pretends to save. */
private const val SAVE_DEMO_MS = 900L

/** What the form holds. */
@Stable
private class TaskDraft {
    var title by mutableStateOf("")
    var touched by mutableStateOf(false)
    var notes by mutableStateOf("")
    var project by mutableStateOf("Inbox")
    var repeat by mutableStateOf("Never")
    var date by mutableStateOf<Long?>(null)
    var days by mutableStateOf(setOf(DayOfWeek.MONDAY))
    var priority by mutableIntStateOf(1)
    var remind by mutableStateOf(true)
    var saving by mutableStateOf(false)

    val dueText: String?
        get() = date?.let { DateTimeFormatter.ofPattern("EEE, d MMM").format(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC)) }
}
