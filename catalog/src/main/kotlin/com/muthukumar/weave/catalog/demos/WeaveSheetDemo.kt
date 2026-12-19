package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSheet]: detents, a persistent panel over a page, and the adaptive width. */
@Composable
internal fun WeaveSheetDemo() {
    var sort by remember { mutableStateOf("Due date") }
    var filter by remember { mutableStateOf("All tasks") }
    var pageTap by remember { mutableStateOf("None") }
    DemoColumn {
        DemoSection("Detents") {
            OverlayDemo("Content sheet") { open, close ->
                WeaveSheet(open, close, title = "Sort by") {
                    WeaveRadioList(listOf("Due date", "Priority", "Title"), sort, { sort = it }, { it })
                    WeaveButton("Apply", close, fullWidth = true, size = WeaveButtonSize.Large)
                }
            }
            OverlayDemo("Half and Full sheet") { open, close ->
                WeaveSheet(
                    open, close, title = "Filters",
                    action = { WeaveButton("Reset", { filter = "All tasks" }, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small) },
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    WeaveRadioList(listOf("All tasks", "Tasks", "Projects"), filter, { filter = it }, { it })
                    WeaveButton("Show results", close, fullWidth = true, size = WeaveButtonSize.Large)
                }
            }
        }
        DemoSection("Persistent panel") {
            WeaveSurface(
                Modifier.fillMaxWidth().height(Weave.size.rowHeight * 8),
                shape = Weave.shapes.container,
                ground = Weave.colors.surface,
                contentColor = Weave.colors.text,
            ) {
                Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveListRow("Inbox", subtitle = "12 notes", onClick = { pageTap = "Inbox" })
                        WeaveListRow("Today", subtitle = "3 tasks", onClick = { pageTap = "Today" })
                        WeaveListRow("Completed", subtitle = pageTap + " selected", onClick = { pageTap = "Completed" })
                    }
                    WeaveSheet(
                        visible = true, onDismiss = {}, modal = false,
                        detents = setOf(WeaveSheetDetent.Content),
                    ) {
                        WeaveRadioList(listOf("All tasks", "Tasks", "Projects"), filter, { filter = it }, { it })
                    }
                }
            }
        }
        DemoSection("Adaptive") {
            OverlayDemo("Sheet on this window") { open, close ->
                WeaveSheet(
                    open, close, title = "Filters",
                    detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full),
                ) {
                    WeaveRadioList(listOf("All tasks", "Tasks", "Projects"), filter, { filter = it }, { it })
                    WeaveButton("Show results", close, fullWidth = true, size = WeaveButtonSize.Large)
                }
            }
        }
    }
}
