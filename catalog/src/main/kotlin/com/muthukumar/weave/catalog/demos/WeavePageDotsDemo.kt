package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeavePageDots

/** The catalog demo of [WeavePageDots]: first, middle and last page of four. */
@Composable
internal fun WeavePageDotsDemo() {
    DemoColumn {
        DemoSection("Current page") {
            WeavePageDots(count = 4, current = 0, modifier = Modifier.fillMaxWidth())
            WeavePageDots(count = 4, current = 1, modifier = Modifier.fillMaxWidth())
            WeavePageDots(count = 4, current = 3, modifier = Modifier.fillMaxWidth())
        }
    }
}