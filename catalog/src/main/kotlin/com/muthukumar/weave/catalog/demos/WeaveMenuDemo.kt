package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenu]: icons, a subtitle, a selected row, a shortcut, a disabled row and a danger row. */
@Composable
internal fun WeaveMenuDemo() {
    var open by remember { mutableStateOf(false) }
    Box {
        WeaveIconButton(Weave.icons.more, "More", { open = true })
        WeaveMenu(
            open,
            { open = false },
            anchor = WeaveMenuAnchor.FlatIconButton,
            alignment = Alignment.End,
        ) {
            WeaveMenuItem("Rename", { open = false }, icon = Weave.icons.edit, shortcut = "Ctrl+R")
            WeaveMenuItem("Duplicate", { open = false }, icon = Weave.icons.copy)
            WeaveMenuItem("Sort by date", { open = false }, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Move to…", { open = false }, icon = Weave.icons.archive, subtitle = "Choose a project")
            WeaveMenuItem("Share", { open = false }, icon = Weave.icons.share, enabled = false)
            WeaveMenuDivider()
            WeaveMenuItem("Delete", { open = false }, icon = Weave.icons.delete, danger = true)
        }
    }
}
