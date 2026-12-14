package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveStatRow]. */
@Composable
internal fun WeaveStatRowDemo() {
    WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d")))
}
