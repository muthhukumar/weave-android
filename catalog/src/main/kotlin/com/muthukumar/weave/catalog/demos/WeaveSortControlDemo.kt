package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSortDirection
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

private class DemoSortTask(val title: String, val due: String, val dueOrder: Int, val priority: String, val priorityOrder: Int)

private val demoSortTasks = listOf(
    DemoSortTask("Send invoice to முருகன்", "Tomorrow", dueOrder = 2, priority = "High", priorityOrder = 1),
    DemoSortTask("Call कविता about renewal", "Today", dueOrder = 1, priority = "Medium", priorityOrder = 2),
    DemoSortTask("Book cab for 6:30", "Today", dueOrder = 1, priority = "Low", priorityOrder = 3),
    DemoSortTask("Buy groceries for வீடு", "Friday", dueOrder = 3, priority = "High", priorityOrder = 1),
)

/** The catalog demo of [WeaveSortControl]: a task list that really sorts, and its direction and empty states. */
@Composable
internal fun WeaveSortControlDemo() {
    var selected by remember { mutableStateOf("Due date") }
    var direction by remember { mutableStateOf(WeaveSortDirection.Ascending) }
    val sorted = when (selected) {
        "Priority" -> demoSortTasks.sortedBy { it.priorityOrder }
        "Title" -> demoSortTasks.sortedBy { it.title }
        else -> demoSortTasks.sortedBy { it.dueOrder }
    }
    val tasks = if (direction == WeaveSortDirection.Descending) sorted.reversed() else sorted
    DemoColumn {
        DemoSection("Task list") {
            WeaveSortControl(
                options = listOf("Due date", "Priority", "Title"),
                selected = selected,
                onSelect = { selected = it },
                direction = direction,
                onDirectionChange = { direction = it },
                label = { it },
            )
            WeaveText(
                "Sorted by ${selected.lowercase()} · ${if (direction == WeaveSortDirection.Ascending) "ascending" else "descending"}",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
            WeaveGroup {
                tasks.forEach { task ->
                    item { WeaveListRow(task.title, subtitle = "${task.priority} priority", value = task.due, onClick = {}) }
                }
            }
        }
        DemoSection("States") {
            WeaveFootnote("A long option name shortens the words and keeps the arrow whole.")
            WeaveSortControl(
                options = listOf("An option name far too long for one line on a phone", "Due date"),
                selected = "An option name far too long for one line on a phone",
                onSelect = {},
                direction = WeaveSortDirection.Descending,
                onDirectionChange = {},
                label = { it },
            )
            WeaveFootnote("With no options the menu still offers the direction.")
            WeaveSortControl(
                options = emptyList<String>(),
                selected = "Nothing",
                onSelect = {},
                direction = WeaveSortDirection.Descending,
                onDirectionChange = {},
                label = { it },
            )
        }
    }
}
