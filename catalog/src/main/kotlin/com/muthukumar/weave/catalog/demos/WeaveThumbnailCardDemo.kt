package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveThumbnailCard]. */
@Composable
internal fun WeaveThumbnailCardDemo() {
    WeaveThumbnailCard("Plan", meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) }
}
