package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveStackedBar]. */
@Composable
internal fun WeaveStackedBarDemo() {
    WeaveStackedBar(
        listOf(
            WeaveSegment("Rent", 1200f),
            WeaveSegment("Food", 400f),
            WeaveSegment("Fun", 3f),
        ),
    )
}
