package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveHeatmap]. */
@Composable
internal fun WeaveHeatmapDemo() {
    WeaveHeatmap(List(28) { (it % 5) / 4f }, columns = 7)
}
