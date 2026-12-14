package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveVisible]. */
@Composable
internal fun WeaveVisibleDemo() {
    WeaveVisible("Shown while the value is set") { WeaveText(it) }
}
