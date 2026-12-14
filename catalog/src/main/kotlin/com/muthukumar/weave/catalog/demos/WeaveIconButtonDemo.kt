package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveIconButton]. */
@Composable
internal fun WeaveIconButtonDemo() {
    WeaveIconButton(Weave.icons.close, "Close", {})
}
