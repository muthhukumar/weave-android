package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSegmented]. */
@Composable
internal fun WeaveSegmentedDemo() {
    var i by remember { mutableIntStateOf(0) }
    WeaveSegmented(listOf("Day", "Week", "Month"), i, { i = it })
}
