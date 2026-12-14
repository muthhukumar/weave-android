package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSkeleton]. */
@Composable
internal fun WeaveSkeletonDemo() {
    WeaveSkeleton(loading = true) { WeaveText("Loading title") }
}
