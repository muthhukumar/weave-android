package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveFullScreenSheet]: a task on this window (centred on a tablet) and a saving state. */
@Composable
internal fun WeaveFullScreenSheetDemo() {
    DemoColumn {
        DemoSection("Task") {
            OverlayDemo("New task") { open, close ->
                var title by remember { mutableStateOf("") }
                WeaveFullScreenSheet(
                    open, close, "New task", "Create", close, actionEnabled = title.isNotBlank(),
                    bottomBar = {
                        WeaveButton("Save & new", { title = "" }, kind = WeaveButtonKind.Secondary, enabled = title.isNotBlank(), fullWidth = true, size = WeaveButtonSize.Large)
                    },
                ) {
                    WeaveInlineTextField(title, { title = it }, placeholder = "What needs doing?", style = Weave.type.title, singleLine = false)
                    WeaveTextField("", {}, label = "Due date", helper = "Today")
                    WeaveSegmented(listOf("Low", "Normal", "High"), "Normal", {}, label = { it })
                }
            }
        }
        DemoSection("States") {
            OverlayDemo("Saving task") { open, close ->
                WeaveFullScreenSheet(
                    open, close, "Saving task", "Save", {}, actionLoading = true,
                    bottomBar = { WeaveButton("Save & new", {}, kind = WeaveButtonKind.Secondary, enabled = false, fullWidth = true, size = WeaveButtonSize.Large) },
                ) {
                    WeaveTextField("Water the plants", {}, label = "Title")
                    WeaveText("Changes are saved when you finish.")
                }
            }
        }
    }
}
