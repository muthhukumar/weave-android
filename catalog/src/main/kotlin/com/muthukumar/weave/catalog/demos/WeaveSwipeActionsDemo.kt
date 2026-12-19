package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSwipeAction
import com.muthukumar.weave.components.WeaveSwipeActions
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone

/** The catalog demo of [WeaveSwipeActions]: one action per side, two stages, and the TalkBack menu. */
@Composable
internal fun WeaveSwipeActionsDemo() {
    var last by remember { mutableStateOf("Nothing yet") }
    var rows by remember { mutableStateOf(listOf("Plan the launch", "Review the budget", "Call the printer")) }
    val archive = WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) { last = "Archived" }
    val schedule = WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) { last = "Scheduled" }
    val delete = WeaveSwipeAction(Weave.icons.delete, "Delete") { last = "Deleted" }
    DemoColumn {
        DemoSection("One action per side") {
            WeaveSwipeActions(startActions = listOf(archive), endActions = listOf(delete)) {
                WeaveListRow("Swipe me", subtitle = "Archive one way, delete the other")
            }
            WeaveText("Last action: " + last)
        }
        DemoSection("Two stages") {
            WeaveSwipeActions(startActions = listOf(archive, schedule), endActions = listOf(schedule, delete)) {
                WeaveListRow("Swipe further for more", subtitle = "Short swipe: Archive or Schedule · Long: Schedule or Delete")
            }
            WeaveText("Last action: " + last)
        }
        DemoSection("Deleting closes the gap on gentle") {
            LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 3)) {
                items(rows, key = { it }) { row ->
                    WeaveSwipeActions(
                        modifier = Modifier.animateWeaveItem(this, Weave.motion),
                        endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") { rows = rows - row }),
                    ) {
                        WeaveListRow(row, subtitle = "Swipe left and let go past the threshold")
                    }
                }
            }
            if (rows.isEmpty()) WeaveText("All done")
        }
        DemoSection("TalkBack actions") {
            WeaveSwipeActions(startActions = listOf(archive), endActions = listOf(schedule, delete)) {
                WeaveListRow("Every action is in the actions menu", subtitle = "Archive, Schedule and Delete without swiping")
            }
        }
    }
}