package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveText]. */
@Composable
internal fun WeaveTextDemo() {
    WeaveText("The quick brown fox", style = Weave.type.title)
}
