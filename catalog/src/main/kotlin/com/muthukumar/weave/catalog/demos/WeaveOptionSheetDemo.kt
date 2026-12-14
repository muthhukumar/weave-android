package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.OverlayDemo
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveOptionSheet]. */
@Composable
internal fun WeaveOptionSheetDemo() {
    OverlayDemo("Choose language") { open, close ->
        var language by remember { mutableStateOf("English") }
        WeaveOptionSheet(open, close, "Language", listOf("English", "Tamil"), language, { language = it; close() }, { it })
    }
}
