package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.catalog.REFRESH_DEMO_MS
import com.muthukumar.weave.components.*
import kotlinx.coroutines.delay

/** The catalog demo of [WeaveDialog]: the states it is used in, the parts it can hold and the ways it is answered. */
@Composable
internal fun WeaveDialogDemo() {
    DemoColumn {
        DemoSection("States") {
            OverlayDemo("Plain") { open, close ->
                WeaveDialog(open, close, "Project archived", confirmText = "OK", onConfirm = close, dismissText = null)
            }
            OverlayDemo("With text") { open, close ->
                WeaveDialog(
                    open, close, "Leave this page?",
                    text = "Your draft is kept and you can come back to it.",
                    confirmText = "Leave",
                    onConfirm = close,
                    dismissText = "Stay",
                )
            }
            OverlayDemo("Danger") { open, close ->
                WeaveDialog(
                    open, close, "Delete project?",
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    onConfirm = close,
                    danger = true,
                )
            }
            OverlayDemo("Icon") { open, close ->
                WeaveDialog(
                    open, close, "Delete project?",
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    onConfirm = close,
                    danger = true,
                    icon = Weave.icons.warning,
                )
            }
        }
        DemoSection("Slots") {
            OverlayDemo("Checkbox") { open, close ->
                var quiet by remember { mutableStateOf(false) }
                WeaveDialog(
                    open, close, "Delete project?",
                    text = "Its 12 tasks go too.",
                    confirmText = "Delete",
                    onConfirm = close,
                    danger = true,
                    checkboxLabel = "Don't ask me again",
                    checked = quiet,
                    onCheckedChange = { quiet = it },
                )
            }
            OverlayDemo("Custom content") { open, close ->
                WeaveDialog(
                    open, close, "Delete project?",
                    text = "These go with it:",
                    confirmText = "Delete",
                    onConfirm = close,
                    danger = true,
                ) {
                    WeaveGroup {
                        item { WeaveListRow("12 tasks") }
                        item { WeaveListRow("4 notes") }
                    }
                }
            }
        }
        DemoSection("Answering") {
            OverlayDemo("Confirm until ticked") { open, close ->
                var understood by remember { mutableStateOf(false) }
                WeaveDialog(
                    open,
                    {
                        understood = false
                        close()
                    },
                    "Delete everything?",
                    text = "There is no undo.",
                    confirmText = "Delete",
                    onConfirm = close,
                    danger = true,
                    checkboxLabel = "I understand",
                    checked = understood,
                    onCheckedChange = { understood = it },
                    confirmEnabled = understood,
                )
            }
            OverlayDemo("Confirm loading") { open, close ->
                var deleting by remember { mutableStateOf(false) }
                // The work finishes on its own, as a real save would; until then nothing can close the dialog.
                LaunchedEffect(deleting) {
                    if (deleting) {
                        delay(REFRESH_DEMO_MS)
                        deleting = false
                        close()
                    }
                }
                WeaveDialog(
                    open, close, "Deleting project",
                    text = "This takes a moment.",
                    confirmText = "Delete",
                    onConfirm = { deleting = true },
                    danger = true,
                    confirmLoading = deleting,
                    icon = Weave.icons.delete,
                )
            }
        }
    }
}
