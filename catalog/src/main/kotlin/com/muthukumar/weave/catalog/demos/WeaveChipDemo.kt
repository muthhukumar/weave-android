package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveChip]. */
@Composable
internal fun WeaveChipDemo() {
    var on by remember { mutableStateOf(false) }
    WeaveChip("Today", on, { on = !on })
}
