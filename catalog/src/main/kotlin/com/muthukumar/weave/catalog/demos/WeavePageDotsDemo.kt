package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeavePageDots]. */
@Composable
internal fun WeavePageDotsDemo() {
    WeavePageDots(count = 4, current = 1)
}
