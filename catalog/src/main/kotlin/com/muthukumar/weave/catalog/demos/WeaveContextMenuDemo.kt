package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.ColorPainter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

/** The catalog demo of [weaveContextMenu]: on a row and on an image, with what was chosen under it. */
@Composable
internal fun WeaveContextMenuDemo() {
    DemoColumn {
        DemoSection("On a row") {
            var chosen by remember { mutableStateOf("Long press the row") }
            WeaveCard(
                Modifier.weaveContextMenu { dismiss ->
                    WeaveMenuItem("Copy", { dismiss(); chosen = "Copied" }, icon = Weave.icons.copy)
                    WeaveMenuItem("Share", { dismiss(); chosen = "Shared" }, icon = Weave.icons.share)
                    WeaveMenuDivider()
                    WeaveMenuItem("Delete", { dismiss(); chosen = "Deleted" }, icon = Weave.icons.delete, danger = true)
                },
            ) {
                WeaveText("Weekly review", style = Weave.type.title)
                WeaveText(chosen, style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
        DemoSection("On an image") {
            var chosen by remember { mutableStateOf("Long press the picture") }
            Box(
                Modifier.weaveContextMenu { dismiss ->
                    WeaveMenuItem("Save", { dismiss(); chosen = "Saved" }, icon = Weave.icons.download)
                    WeaveMenuItem("Share", { dismiss(); chosen = "Shared" }, icon = Weave.icons.share)
                },
            ) {
                WeaveImage(
                    ColorPainter(Weave.colors.accentSubtle),
                    contentDescription = "A colour swatch",
                    modifier = Modifier.size(Weave.size.avatarXl),
                )
            }
            WeaveText(chosen, style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
    }
}
