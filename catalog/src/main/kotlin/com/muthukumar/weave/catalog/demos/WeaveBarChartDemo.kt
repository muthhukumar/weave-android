package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveBarChart]. */
@Composable
internal fun WeaveBarChartDemo() {
    WeaveBarChart(listOf(3f, 5f, 2f), listOf("M", "T", "W"))
}
