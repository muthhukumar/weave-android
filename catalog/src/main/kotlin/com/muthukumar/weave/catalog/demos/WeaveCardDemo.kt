package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCard]. */
@Composable
internal fun WeaveCardDemo() {
    WeaveCard { WeaveText("Weekly review", style = Weave.type.title) }
}
