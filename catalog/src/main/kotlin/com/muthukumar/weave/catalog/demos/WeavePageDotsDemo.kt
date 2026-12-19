package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.components.*

/** The catalog demo of [WeavePageDots]. */
@Composable
internal fun WeavePageDotsDemo() {
    WeavePageDots(count = 4, current = 1, modifier = Modifier.fillMaxWidth())
}
