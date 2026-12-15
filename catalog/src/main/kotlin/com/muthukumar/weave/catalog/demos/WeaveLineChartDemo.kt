package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveLineChart]. */
@Composable
internal fun WeaveLineChartDemo() {
    WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f))))
}
