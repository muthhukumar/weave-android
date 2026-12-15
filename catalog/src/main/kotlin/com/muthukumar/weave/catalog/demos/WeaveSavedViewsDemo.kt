package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveSavedView
import com.muthukumar.weave.components.WeaveSavedViews
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField

private val demoInitialViews = listOf(
    WeaveSavedView("overdue", "Overdue", count = 4),
    WeaveSavedView("chai", "Chai", count = 2),
)

/** The catalog demo of [WeaveSavedViews]: choosing, saving, renaming and deleting saved filters. */
@Composable
internal fun WeaveSavedViewsDemo() {
    var views by remember { mutableStateOf(demoInitialViews) }
    var selected by remember { mutableStateOf<Any?>("overdue") }
    var renaming by remember { mutableStateOf<WeaveSavedView?>(null) }
    var renameText by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(1) }
    val selectedName = views.firstOrNull { it.key == selected }?.name
    DemoColumn {
        DemoSection("Saved views") {
            WeaveSavedViews(
                views = views,
                selected = selected,
                onSelect = { selected = if (selected == it.key) null else it.key },
                onSaveCurrent = {
                    val key = "view-${nextId++}"
                    views = views + WeaveSavedView(key, "New view", count = 0)
                    selected = key
                },
                onRename = { view ->
                    renaming = view
                    renameText = view.name
                },
                onDelete = { view ->
                    views = views - view
                    if (selected == view.key) selected = null
                },
            )
            WeaveText(
                if (selectedName == null) "No view selected" else "Selected: $selectedName",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
        }
    }
    val editing = renaming
    if (editing != null) {
        WeaveDialog(
            visible = true,
            onDismiss = { renaming = null },
            title = "Rename view",
            confirmText = "Save",
            onConfirm = {
                views = views.map { if (it.key == editing.key) it.copy(name = renameText) else it }
                renaming = null
            },
            dismissText = "Cancel",
        ) {
            WeaveTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = "View name",
                singleLine = true,
            )
        }
    }
}
