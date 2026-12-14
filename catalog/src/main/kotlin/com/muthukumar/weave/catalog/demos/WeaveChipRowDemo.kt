package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveChipRow]. */
@Composable
internal fun WeaveChipRowDemo() {
    // Single choice: tapping a chip hands the selection over (one owner, never two lit at once).
    var picked by remember { mutableIntStateOf(0) }
    WeaveChipRow(singleChoice = true) {
        listOf("All", "Open", "Done", "Flagged").forEachIndexed { i, label -> WeaveChip(label, picked == i, { picked = i }) }
    }
}
