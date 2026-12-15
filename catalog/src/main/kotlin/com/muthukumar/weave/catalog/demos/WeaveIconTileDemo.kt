package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveIconTile]. */
@Composable
internal fun WeaveIconTileDemo() {
    WeaveIconTile(Weave.icons.calendar)
}
