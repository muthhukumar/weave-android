package com.muthukumar.weave.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * Page indicator dots; the current page's dot widens into a pill.
 *
 * @param count the number of pages.
 * @param current the current page.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeavePageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
        WeaveForEach((0 until count).toList(), key = { it }) { i ->
            val selected = i == current
            val width = animateDpAsState(if (selected) Weave.space.space5 else Weave.space.space2, motion.snappy(), label = "weave-dot-width")
            WeaveSurface(Modifier.height(Weave.space.space2).animatedWidth(width), shape = Weave.shapes.pill, ground = if (selected) Weave.colors.text else Weave.colors.border) {}
        }
    }
}

/** Reads [width] while measuring: the dots resize without recomposing. */
private fun Modifier.animatedWidth(width: State<Dp>): Modifier = layout { measurable, constraints ->
    val w = width.value.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    layout(w, placeable.height) { placeable.place(0, 0) }
}

@Preview
@Composable
private fun WeavePageDotsPreview() {
    WeavePreview { WeavePageDots(count = 4, current = 1) }
}
