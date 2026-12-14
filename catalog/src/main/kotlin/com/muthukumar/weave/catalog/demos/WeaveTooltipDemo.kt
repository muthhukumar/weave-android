package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveTooltip]. */
@Composable
internal fun WeaveTooltipDemo() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveTooltip("Pin to top") { WeaveIconButton(Weave.icons.pin, "Pin", {}) }
        WeaveText("Long-press the pin", style = Weave.type.caption, color = Weave.colors.textSecondary)
    }
}
