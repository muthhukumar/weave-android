package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.components.WeaveCheckbox
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveFab
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveSnackbarHostState
import com.muthukumar.weave.components.WeaveSnackbarResult
import com.muthukumar.weave.components.WeaveSwipeAction
import com.muthukumar.weave.components.WeaveSwipeActions
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import kotlinx.coroutines.launch

/** A row of the sample data the recipes share. */
@Immutable
internal data class RecipeTask(val id: Int, val title: String, val due: String, val done: Boolean = false)

internal val sampleTasks: List<RecipeTask> = listOf(
    RecipeTask(1, "Book dentist appointment", "Today"),
    RecipeTask(2, "Review the design doc", "Today"),
    RecipeTask(3, "Pay electricity bill", "Tomorrow", done = true),
    RecipeTask(4, "Plan weekend trip", "Sat"),
    RecipeTask(5, "Call grandma", "Sun"),
    RecipeTask(6, "Renew passport", "Next week"),
)

/**
 * Recipe: a list screen. Pinned search, a filter, keyed rows that animate in and
 * out, swipe to delete with undo, an empty state, and a FAB.
 */
@Composable
internal fun ListRecipe(onBack: () -> Unit) {
    var tasks by remember { mutableStateOf(sampleTasks) }
    val filterLabels = listOf("All", "Open", "Done")
    var filter by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    val snackbar = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    val motion = Weave.motion
    val shown = tasks.filter { task ->
        task.title.contains(query.trim(), ignoreCase = true) &&
            when (filter) {
                1 -> !task.done
                2 -> task.done
                else -> true
            }
    }

    fun delete(task: RecipeTask) {
        val at = tasks.indexOf(task)
        if (at < 0) return
        tasks = tasks - task
        scope.launch {
            // Undo puts back this task only: the list may have changed while the message was up.
            if (snackbar.show("Deleted “${task.title}”", actionLabel = "Undo") == WeaveSnackbarResult.ActionPerformed) {
                tasks = tasks.toMutableList().apply { add(at.coerceAtMost(size), task) }
            }
        }
    }

    WeaveScaffold(
        topBar = {
            WeaveTopBar(
                "Tasks",
                subtitle = "${tasks.count { !it.done }} open",
                onBack = onBack,
                search = { WeaveSearchField(query, { query = it }, placeholder = "Search tasks") },
            )
        },
        floatingAction = {
            WeaveFab(Weave.icons.add, "New task", {
                val id = (tasks.maxOfOrNull { it.id } ?: 0) + 1
                tasks = listOf(RecipeTask(id, "New task $id", "Today")) + tasks
            }, text = "New task")
        },
        snackbarHostState = snackbar,
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = Weave.space.space2)) {
            item(key = "filter", contentType = "filter") {
                WeaveSegmented(
                    filterLabels.indices.toList(),
                    filter,
                    { filter = it },
                    label = { filterLabels[it] },
                    modifier = Modifier.animateWeaveItem(this, motion).padding(Weave.space.space4),
                )
            }
            items(shown, key = { it.id }, contentType = { "task" }) { task ->
                WeaveSwipeActions(
                    Modifier.animateWeaveItem(this, motion),
                    endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete", WeaveTone.Danger) { delete(task) }),
                ) {
                    WeaveListRow(
                        task.title,
                        subtitle = task.due,
                        leading = {
                            WeaveCheckbox(task.done, { done -> tasks = tasks.map { if (it.id == task.id) it.copy(done = done) else it } })
                        },
                        onClick = {},
                    )
                }
            }
            item(key = "empty", contentType = "empty") {
                WeaveVisible(Unit.takeIf { shown.isEmpty() }, Modifier.animateWeaveItem(this, motion)) {
                    WeaveEmptyState("Nothing here", message = "No task matches this filter.", icon = Weave.icons.check)
                }
            }
        }
    }
}
