package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDisclosureRow]. */
@Composable
internal fun WeaveDisclosureRowDemo() {
    var open by remember { mutableStateOf(false) }
    WeaveDisclosureRow("Ran 4 commands", open, { open = it }) { WeaveInlineCode("git status") }
}
