package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMenu]. */
@Composable
internal fun WeaveMenuDemo() {
    var open by remember { mutableStateOf(false) }
    Box {
        WeaveIconButton(Weave.icons.more, "More", { open = true })
        WeaveMenu(open, { open = false }) { WeaveMenuItem("Rename", { open = false }, icon = Weave.icons.edit) }
    }
}
