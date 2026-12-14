package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveIcon]. */
@Composable
internal fun WeaveIconDemo() {
    WeaveIcon(Weave.icons.search, contentDescription = "Search")
}
