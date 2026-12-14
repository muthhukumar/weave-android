package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSheet]. */
@Composable
internal fun WeaveSheetDemo() {
    OverlayDemo("Open sheet") { open, close -> WeaveSheet(open, close, title = "Sort by") { WeaveText("Due date") } }
}
