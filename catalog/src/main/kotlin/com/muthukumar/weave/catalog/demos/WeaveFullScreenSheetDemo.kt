package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveFullScreenSheet]. */
@Composable
internal fun WeaveFullScreenSheetDemo() {
    OverlayDemo("New task") { open, close ->
        var title by remember { mutableStateOf("") }
        WeaveFullScreenSheet(
            open, close, "New task", "Create", close, actionEnabled = title.isNotBlank(),
            bottomBar = { WeaveButton("Save & new", { title = "" }, kind = WeaveButtonKind.Secondary, enabled = title.isNotBlank(), fullWidth = true) },
        ) {
            WeaveInlineTextField(title, { title = it }, placeholder = "What needs doing?", style = Weave.type.title, singleLine = false)
        }
    }
}
