package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveDatePicker
import com.muthukumar.weave.components.WeaveDropdownField
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveOptionSheet
import com.muthukumar.weave.components.WeaveRadioList
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.components.weaveFormField
import com.muthukumar.weave.templates.WeaveFormScreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The choices in the recipe's list picker. */
private val recipeTaskLists = listOf("Personal", "Work", "Errands", "Shopping")

/** The choices in the recipe's repeat picker. */
private val recipeRepeats = listOf("Never", "Daily", "Weekly", "Monthly")

/** When the recipe reminds the person: a reminder after the due date is refused. */
private enum class ReminderTiming(val label: String, val detail: String, val daysAfterDue: Int) {
    DayBefore("Day before", "9:00 AM the day before", -1),
    OnDue("On the due date", "9:00 AM on the due date", 0),
    DayAfter("Day after", "9:00 AM the day after", 1),
}

/** One task shown behind the new-task form in the recipe. */
@Immutable
internal data class RecipeFormTask(
    val id: Int,
    val title: String,
    val subtitle: String,
)

internal val recipeFormTasks: List<RecipeFormTask> = listOf(
    RecipeFormTask(1, "Pay TNEB electricity bill", "Personal · Today · ₹1,240"),
    RecipeFormTask(2, "दवाई लेनी है", "Personal · Tomorrow · 9:00 AM"),
    RecipeFormTask(3, "Call the plumber for the kitchen tap", "Home · Thu"),
)

/**
 * Recipe: creating a task. The task list stays behind while [WeaveFormScreen] rises over it with a title, notes, a
 * list picker ([WeaveOptionSheet]), a due date ([WeaveDatePicker]) with Today, Tomorrow and Next week quick picks, a
 * repeat picker and a reminder section that appears only with a due date.
 *
 * Opening a picker or the date dialog over the form works and returns to the form. Saving validates the title (not
 * empty) and the reminder (not after the due date), clears the form before the next opening (never while the sheet is
 * closing), adds the task to the list and closes the sheet. The sample copy uses Indian English, ₹ amounts, an
 * Indian mobile number and Hindi text.
 */
@Composable
internal fun WeaveFormScreenRecipe(onBack: () -> Unit = {}) {
    val form = rememberWeaveFormState()
    val today = remember { LocalDate.now() }
    var visible by rememberSaveable { mutableStateOf(true) }
    var tasks by remember { mutableStateOf(recipeFormTasks) }
    var list by rememberSaveable { mutableStateOf("Personal") }
    var due by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var repeat by rememberSaveable { mutableStateOf("Never") }
    var remind by rememberSaveable { mutableStateOf(false) }
    var timing by rememberSaveable { mutableStateOf(ReminderTiming.OnDue) }
    var listOpen by rememberSaveable { mutableStateOf(false) }
    var repeatOpen by rememberSaveable { mutableStateOf(false) }
    var dateOpen by rememberSaveable { mutableStateOf(false) }

    val title = form.field("title") { if (it.isBlank()) "Give the task a title" else null }
    val notes = form.field("notes") { null }
    val dirty = title.value.isNotBlank() || notes.value.isNotBlank() || list != "Personal" ||
        due != null || repeat != "Never" || remind

    fun openNew() {
        form.reset()
        list = "Personal"
        due = null
        repeat = "Never"
        remind = false
        timing = ReminderTiming.OnDue
        visible = true
    }

    WeaveScaffold(
        topBar = { WeaveTopBar("Tasks", onBack = onBack) },
        floatingAction = { WeaveFab(Weave.icons.add, "New task", { openNew() }, text = "New task") },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
        ) {
            WeaveGroup {
                for (task in tasks) {
                    item(task.id) {
                        WeaveListRow(task.title, subtitle = task.subtitle)
                    }
                }
            }
        }
    }

    WeaveFormScreen(
        visible = visible,
        title = "New task",
        form = form,
        onSave = {
            val id = (tasks.maxOfOrNull { it.id } ?: 0) + 1
            val dueLabel = due?.let { WeaveFormat.relativeDate(it, today) }
            val parts = buildList {
                add(list)
                if (dueLabel != null) add(dueLabel)
                if (repeat != "Never") add(repeat)
                if (due != null && remind) add("${timing.label} · 9:00 AM")
            }
            tasks = listOf(RecipeFormTask(id, title.value.trim(), parts.joinToString(" · "))) + tasks
            visible = false
        },
        onDismiss = { visible = false },
        dirty = dirty,
        saving = false,
    ) {
        WeaveTextField(
            title.value,
            { title.value = it },
            Modifier.weaveFormField(title).testTag("task-title"),
            label = "Title",
            placeholder = "What needs doing?",
            error = title.error,
        )
        WeaveTextField(
            notes.value,
            { notes.value = it },
            Modifier.weaveFormField(notes).testTag("task-notes"),
            label = "Notes",
            placeholder = "Add a phone number like 98765 43210 or an amount like ₹1,240",
            singleLine = false,
            minLines = 3,
            helper = "Optional",
            error = notes.error,
        )
        WeaveDropdownField(list, { listOpen = true }, Modifier.testTag("task-list"), label = "List")
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveDropdownField(
                due?.let { WeaveFormat.relativeDate(it, today) },
                { dateOpen = true },
                Modifier.testTag("task-due"),
                label = "Due date",
                placeholder = "No date",
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                val quickPicks = listOf(
                    "Today" to today,
                    "Tomorrow" to today.plusDays(1),
                    "Next week" to today.plusWeeks(1),
                )
                for ((label, date) in quickPicks) {
                    WeaveChip(
                        text = label,
                        selected = due == date,
                        onClick = { due = if (due == date) null else date },
                        modifier = Modifier.testTag("quick-$label"),
                    )
                }
            }
        }
        WeaveDropdownField(repeat, { repeatOpen = true }, Modifier.testTag("task-repeat"), label = "Repeat")
        WeaveVisible(due) {
            val reminder = form.field("reminder") {
                if (remind && timing.daysAfterDue > 0) "Choose a reminder before the due date" else null
            }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveListRow(
                    title = "Remind me",
                    subtitle = if (remind) "${timing.label} · 9:00 AM" else "At 9:00 AM on the due date",
                    trailing = {
                        WeaveSwitch(remind, { remind = it }, Modifier.testTag("task-remind"), label = "Remind me")
                    },
                )
                WeaveVisible(if (remind) timing else null) { selected ->
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        WeaveRadioList(
                            options = ReminderTiming.entries,
                            selected = selected,
                            onSelect = { timing = it },
                            label = { it.label },
                            subtitle = { it.detail },
                            modifier = Modifier.weaveFormField(reminder).testTag("task-reminder"),
                        )
                        WeaveVisible(reminder.error) { message ->
                            WeaveText(
                                message,
                                Modifier.padding(horizontal = Weave.space.space4),
                                style = Weave.type.caption,
                                color = Weave.colors.dangerText,
                            )
                        }
                    }
                }
            }
        }
        WeaveOptionSheet(
            visible = listOpen,
            onDismiss = { listOpen = false },
            title = "List",
            options = recipeTaskLists,
            selected = list,
            onSelect = { list = it; listOpen = false },
            label = { it },
        )
        WeaveOptionSheet(
            visible = repeatOpen,
            onDismiss = { repeatOpen = false },
            title = "Repeat",
            options = recipeRepeats,
            selected = repeat,
            onSelect = { repeat = it; repeatOpen = false },
            label = { it },
        )
        WeaveDatePicker(
            visible = dateOpen,
            onDismiss = { dateOpen = false },
            onConfirm = { millis ->
                if (millis != null) {
                    due = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                }
                dateOpen = false
            },
            initialMillis = due?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            title = "Due date",
        )
    }
}
