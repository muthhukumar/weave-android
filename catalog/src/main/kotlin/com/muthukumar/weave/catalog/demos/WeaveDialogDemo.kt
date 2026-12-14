package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDialog]. */
@Composable
internal fun WeaveDialogDemo() {
    OverlayDemo("Delete project") { open, close -> WeaveDialog(open, close, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = close, danger = true) }
}
