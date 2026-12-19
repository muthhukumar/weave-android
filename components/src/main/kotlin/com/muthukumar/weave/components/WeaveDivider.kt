package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupDividerState
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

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
    color: Color = Weave.colors.divider,
) {
    val onePixel = with(LocalDensity.current) { 1.toDp() }
    WeaveSurface(modifier.padding(start = inset).fillMaxWidth().height(onePixel), ground = color) {}
}

/** A divider inside a group whose start follows the group rows' reported text start, read while drawing. */
@Composable
internal fun WeaveGroupDividerLine(
    state: WeaveGroupDividerState,
    explicit: Dp,
    fallback: Dp,
    modifier: Modifier = Modifier,
) {
    val color = Weave.colors.divider
    val hairline = Weave.stroke.hairline
    Box(
        modifier.fillMaxWidth().height(hairline).drawBehind {
            val inset = state.resolvedInset(explicit, fallback).toPx().coerceIn(0f, size.width)
            drawRect(color, Offset(inset, 0f), Size(size.width - inset, size.height))
        },
    )
}

@Preview
@Composable
private fun WeaveDividerPreview() {
    WeavePreview { WeaveDivider() }
}
