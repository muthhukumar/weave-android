package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDropdownField]. */
@Composable
internal fun WeaveDropdownFieldDemo() {
    var repeat by remember { mutableStateOf("Weekly") }
    var open by remember { mutableStateOf(false) }
    Box {
        WeaveDropdownField(repeat, { open = true }, label = "Repeat")
        WeaveMenu(open, { open = false }, matchAnchorWidth = true) {
            listOf("Never", "Daily", "Weekly", "Monthly").forEach { WeaveMenuItem(it, { repeat = it; open = false }, selected = it == repeat) }
        }
    }
}
