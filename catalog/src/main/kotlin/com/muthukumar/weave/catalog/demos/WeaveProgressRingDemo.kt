package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveProgressRing]. */
@Composable
internal fun WeaveProgressRingDemo() {
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
        WeaveProgressRing(0.42f)
        WeaveProgressRing(0.6f, center = { WeaveText("3/5", style = Weave.type.caption) })
    }
}
