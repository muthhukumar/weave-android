package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Line widths: the one-pixel hairline, a selected edge, a focus ring, a chart line and an icon's stroke.
 * Read them as `Weave.stroke`. A border's colour is a [WeaveColors] role; its width is one of these.
 */
@Immutable
public class WeaveStroke internal constructor(density: Density) {
    /** One pixel at any screen density, so a hairline never thickens on a dense screen; one dp on a baselined screen. */
    public val hairline: Dp = with(density) { 1.toDp() }

    /** A selected or emphasised edge: checkbox, selected swatch, today's ring, a selected card. */
    public val emphasis: Dp = 2.dp

    /** The focus-visible ring, and a text field's focus and error border. */
    public val focus: Dp = 2.dp

    /** A chart's line. */
    public val chartLine: Dp = 2.dp

    /** A confirmation tick's stroke, heavier than a chart line so it reads at a glance. */
    public val tick: Dp = 2.5.dp

    /** An icon's stroke width on the 24-unit grid. */
    public val icon: Float = 1.75f
}
