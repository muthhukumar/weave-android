package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.components.WeaveActiveFilter
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSnackbarHost
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveSnackbarResult
import com.muthukumar.weave.components.WeaveSwipeAction
import com.muthukumar.weave.components.WeaveSwipeActions
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.templates.WeaveFabSpec
import com.muthukumar.weave.templates.WeaveListScreen
import kotlinx.coroutines.launch

/** One task in the list-screen recipe. */
@Immutable
internal data class RecipeListTask(
    val id: Int,
    val title: String,
    val due: String,
    val section: String,
    val done: Boolean = false,
)

internal val recipeListTasks: List<RecipeListTask> = listOf(
    RecipeListTask(1, "Pay TNEB electricity bill", "Today · ₹1,240", "Today"),
    RecipeListTask(2, "Book dentist appointment", "Today · 4:30 PM", "Today"),
    RecipeListTask(3, "दवाई लेनी है", "Today · 6:00 PM", "Today"),
    RecipeListTask(4, "Call Amma", "Tomorrow", "Tomorrow"),
    RecipeListTask(5, "Recharge Jio — 98765 43210", "Tomorrow · ₹299", "Tomorrow"),
    RecipeListTask(6, "Plan weekend trip to Mahabalipuram", "Sat", "This week"),
    RecipeListTask(7, "Renew Metro card", "Sun · ₹200", "This week", done = true),
)

/**
 * Recipe: the list screen filled with a day's tasks. Check rows toggle done, swiping one way completes it and the
 * other deletes it, both with Undo in a snackbar; search, the Today filter, sections, the empty and no-results
 * states and the FAB are wired to real state. Copy this file and replace the sample data.
 */
@Composable
internal fun WeaveListScreenRecipe(onBack: () -> Unit = {}) {
    var tasks by remember { mutableStateOf(recipeListTasks) }
    var query by remember { mutableStateOf("") }
    var onlyToday by remember { mutableStateOf(false) }
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    val shown = tasks.filter { task ->
        (query.isBlank() || task.title.contains(query.trim(), ignoreCase = true) || task.section.contains(query.trim(), ignoreCase = true)) &&
            (!onlyToday || task.section == "Today")
    }

    fun showUndo(message: String, undo: () -> Unit) {
        scope.launch {
            if (snackbar.show(message, actionLabel = "Undo") == WeaveSnackbarResult.ActionPerformed) undo()
        }
    }

    fun addTask() {
        val id = (tasks.maxOfOrNull { it.id } ?: 0) + 1
        tasks = listOf(RecipeListTask(id, "New task $id", "Today", "Today")) + tasks
    }

    fun setDone(task: RecipeListTask, done: Boolean, withUndo: Boolean) {
        val before = tasks.firstOrNull { it.id == task.id } ?: return
        if (before.done == done) return
        tasks = tasks.map { if (it.id == task.id) it.copy(done = done) else it }
        if (withUndo) {
            showUndo(if (done) "Marked “${task.title}” done" else "Marked “${task.title}” open") {
                tasks = tasks.map { if (it.id == task.id) before else it }
            }
        }
    }

    fun delete(task: RecipeListTask) {
        val at = tasks.indexOfFirst { it.id == task.id }
        if (at < 0) return
        tasks = tasks.filterNot { it.id == task.id }
        showUndo("Deleted “${task.title}”") {
            if (tasks.none { it.id == task.id }) {
                tasks = tasks.toMutableList().apply { add(at.coerceIn(0, size), task) }
            }
        }
    }

    val actions = listOf(
        WeaveIconAction(Weave.icons.filter, "Filter today", onClick = { onlyToday = !onlyToday }),
    )

    Box(Modifier.fillMaxSize()) {
        WeaveListScreen(
            title = "Tasks",
            items = shown,
            key = { it.id },
            modifier = Modifier.fillMaxSize(),
            onBack = onBack,
            query = query,
            onQueryChange = { query = it },
            filters = if (onlyToday) listOf(WeaveActiveFilter("today", "Today")) else emptyList(),
            onRemoveFilter = { onlyToday = false },
            onClearFilters = { onlyToday = false },
            onOpenFilters = { onlyToday = !onlyToday },
            fab = WeaveFabSpec(Weave.icons.add, "New task", text = "New task", onClick = { addTask() }),
            actions = {
                actions.forEach { action ->
                    WeaveIconButton(action.icon, action.contentDescription, action.onClick)
                }
            },
            section = { it.section },
            empty = {
                WeaveEmptyState(
                    "No tasks yet",
                    message = "Add a task to start your day.",
                    icon = Weave.icons.check,
                    actionText = "Add a task",
                    onAction = { addTask() },
                )
            },
            noResults = {
                WeaveEmptyState(
                    "No tasks match",
                    message = "Try another search or clear the filter.",
                    icon = Weave.icons.search,
                )
            },
            skeletonItem = { WeaveListRow("Loading task", subtitle = "Today") },
            item = { task, _ ->
                WeaveSwipeActions(
                    Modifier.testTag("recipe-task-${task.id}"),
                    startActions = listOf(
                        WeaveSwipeAction(Weave.icons.check, "Complete", WeaveTone.Success) { setDone(task, true, withUndo = true) },
                    ),
                    endActions = listOf(
                        WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) { delete(task) },
                    ),
                ) {
                    WeaveListRow(
                        title = task.title,
                        subtitle = if (task.done) "Done · ${task.due}" else task.due,
                        checked = task.done,
                        onClick = { setDone(task, !task.done, withUndo = false) },
                    )
                }
            },
        )
        WeaveSnackbarHost(
            snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
        )
    }
}