package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

private class DemoTask(val title: String, val subtitle: String, val keys: Set<String>)

private val demoTaskList = listOf(
    DemoTask("Send invoice to முருகன்", "Work · Due today", setOf("today", "high")),
    DemoTask("Call कविता about renewal", "Work · Due today · Home", setOf("today", "high", "home")),
    DemoTask("Buy groceries for வீடு", "Home · Later this week", setOf("home")),
    DemoTask("Plan the weekend trip", "Home · Waiting for a reviewer", setOf("home", "review")),
    DemoTask("Water the plants", "Waiting for a reviewer", setOf("review")),
)

private val demoFilterChoices = listOf(
    WeaveActiveFilter("today", "Due today"),
    WeaveActiveFilter("high", "High priority"),
    WeaveActiveFilter("home", "வீடு"),
    WeaveActiveFilter("review", "Waiting for a reviewer"),
)

/** The catalog demo of [WeaveFilterSummary]: a task list that filters in both styles, with empty and long states. */
@Composable
internal fun WeaveFilterSummaryDemo() {
    var style by remember { mutableStateOf(WeaveFilterSummaryStyle.Chips) }
    var activeKeys by remember { mutableStateOf(setOf("today", "high")) }
    var chooserOpen by remember { mutableStateOf(false) }
    val active = demoFilterChoices.filter { (it.key as String) in activeKeys }
    val tasks = demoTaskList.filter { task -> activeKeys.all { it in task.keys } }
    DemoColumn {
        DemoSection("Task list") {
            WeaveSegmented(
                options = listOf(WeaveFilterSummaryStyle.Chips, WeaveFilterSummaryStyle.Link),
                selected = style,
                onSelect = { style = it },
                label = { if (it == WeaveFilterSummaryStyle.Chips) "Chips" else "Link" },
            )
            WeaveFilterSummary(
                filters = active,
                onRemove = { activeKeys = activeKeys - (it.key as String) },
                onClearAll = {
                    activeKeys = emptySet()
                    chooserOpen = false
                },
                onOpenFilters = { chooserOpen = !chooserOpen },
                style = style,
            )
            if (chooserOpen) {
                WeaveChipRow {
                    demoFilterChoices.forEach { filter ->
                        key(filter.key) {
                            WeaveChip(
                                text = filter.label,
                                selected = (filter.key as String) in activeKeys,
                                onClick = {
                                    val key = filter.key as String
                                    activeKeys = if (key in activeKeys) activeKeys - key else activeKeys + key
                                },
                            )
                        }
                    }
                }
            }
            WeaveText(
                "${tasks.size} of ${demoTaskList.size} tasks",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
            WeaveGroup {
                tasks.forEach { task ->
                    item { WeaveListRow(task.title, subtitle = task.subtitle, onClick = {}) }
                }
            }
        }
        DemoSection("States") {
            WeaveFootnote("No filters: the summary takes no room at all.")
            WeaveFilterSummary(emptyList(), {}, {}, {})
            WeaveFootnote("One filter, in the singular:")
            WeaveFilterSummary(
                filters = listOf(WeaveActiveFilter("overdue", "Overdue")),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
            )
            WeaveFilterSummary(
                filters = listOf(WeaveActiveFilter("overdue", "Overdue")),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                style = WeaveFilterSummaryStyle.Link,
            )
            WeaveFootnote("A long label is shortened with an ellipsis:")
            WeaveFilterSummary(
                filters = listOf(WeaveActiveFilter("review", "Waiting for a reviewer before Friday")),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
            )
        }
    }
}
