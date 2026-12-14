package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive

/**
 * A round icon-only button on a control ground, at least the touch target in size. Use for toolbar
 * actions (close, back, more). Give every one a [contentDescription].
 *
 * @param icon a role from `Weave.icons`; changes fade through.
 * @param contentDescription what the button does, for screen readers ("Close").
 * @param onClick called on tap.
 * @param modifier applied to the button.
 * @param enabled false greys it out and ignores taps.
 * @param tint the icon colour; changes cross-fade.
 * @param ground false drops the round control ground (icon only, still the full touch target).
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = Weave.colors.text,
    ground: Boolean = true,
) {
    val c = Weave.colors
    val source = remember { MutableInteractionSource() }
    // The whole touch target takes the tap; the press and ripple stay inside the visible circle.
    Box(
        modifier
            .size(Weave.size.touchMin)
            .weaveInteractive(WeaveAction.Click(onClick, label = contentDescription), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(Weave.size.touchMin - Weave.space.space1),
            shape = Weave.shapes.pill,
            ground = if (ground) c.controlGround else Color.Transparent,
            contentColor = if (enabled) tint else c.textDisabled,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale) },
        ) {
            WeaveIcon(icon, contentDescription)
        }
    }
}

@Preview
@Composable
private fun WeaveIconButtonPreview() {
    WeavePreview { WeaveIconButton(Weave.icons.close, "Close", onClick = {}) }
}
