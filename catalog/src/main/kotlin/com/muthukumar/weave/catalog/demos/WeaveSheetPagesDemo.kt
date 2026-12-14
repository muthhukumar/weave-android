package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSheetPages]. */
@Composable
internal fun WeaveSheetPagesDemo() {
    var stack by remember { mutableStateOf(listOf("Settings")) }
    WeaveSheetPages(stack) { page -> WeaveListRow(page, chevron = stack.size == 1, onClick = { stack = if (stack.size == 1) stack + "Theme" else listOf("Settings") }) }
}
