package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveFab]. */
@Composable
internal fun WeaveFabDemo() {
    WeaveFab(Weave.icons.add, "New task", {}, text = "New task")
}
