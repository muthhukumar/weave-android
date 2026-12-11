package com.muthukumar.weave.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A one-pixel horizontal line between rows or sections, full width.
 *
 * @param modifier applied to the line.
 * @param inset space before the line starts, e.g. to line up with row text past a leading icon
 *   (a `Weave.space` step).
 * @param color `Weave.colors.divider`, or `border` for a stronger line; changes cross-fade.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveDivider(
    modifier: Modifier = Modifier,
    inset: Dp = 0.dp,
    @WeaveAnimated color: Color = Weave.colors.divider,
) {
    val animated = animateColorAsState(color, Weave.motion.color(), label = "weave-divider-color")
    val onePixel = with(LocalDensity.current) { 1.toDp() }
    Box(modifier.padding(start = inset).fillMaxWidth().height(onePixel).background(animated.value))
}

@Preview
@Composable
private fun WeaveDividerPreview() {
    WeavePreview { WeaveDivider() }
}
