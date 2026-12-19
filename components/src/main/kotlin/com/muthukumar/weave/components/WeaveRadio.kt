package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectRole
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor

/**
 * A single-choice radio button: a 20dp circle in a 48dp touch target. The outline is 2dp; when selected the
 * ring turns the accent colour and an 8dp dot grows from 40% with a fade, with a tick haptic only when the choice
 * changes. No press wash.
 *
 * Use it inside a row of your own, or use [WeaveRadioList] for a plain list. Don't use it for an on/off
 * setting — use [WeaveCheckbox] instead.
 *
 * @param selected whether this option is the chosen one.
 * @param onClick called on a tap, even when it is already selected (the caller decides whether it changes).
 * @param modifier applied to the touch target.
 * @param enabled false mutes it, ignores taps and still shows whether it is selected.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["radio", "single choice", "option", "choose one", "radio button"],
)
@Composable
public fun WeaveRadio(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = Weave.haptics
    // NoRipple: the dot growing is the feedback. The keyboard ring goes around the touch target: on the circle itself it
    // would take the place of the outline that says whether this option is chosen.
    WeaveSurface(
        WeaveAction.Select(selected, { if (!selected) haptics.tick(); onClick() }, WeaveSelectRole.Radio),
        WeaveIndication.NoRipple,
        modifier.size(Weave.size.touchMin),
        enabled = enabled,
        shape = Weave.shapes.round,
        contentAlignment = Alignment.Center,
    ) {
        WeaveRadioMark(selected = selected, enabled = enabled, modifier = Modifier.size(Weave.size.iconMd))
    }
}

/**
 * The 20dp circle itself: a `round` outline and the dot inside it. A list row uses it without a tap or a
 * node of its own; [WeaveRadio] wraps it in the 48dp clickable target. When [fraction] is given, the dot is
 * drawn from that animated share instead of animating its own selection (a single-owner list hand-over).
 *
 * @param selected whether the outline takes the accent colour and the dot belongs to this option.
 * @param enabled false uses the disabled colour for the outline and dot.
 * @param modifier applied to the 20dp circle.
 * @param fraction the dot's 0..1 share, read while drawing; null animates the dot from [selected] on `snappy()`.
 */
@Composable
internal fun WeaveRadioMark(
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    fraction: (() -> Float)? = null,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val dot = remember { Animatable(if (selected) 1f else 0f) }
    if (fraction == null) {
        LaunchedEffect(selected) {
            dot.animateTo(if (selected) 1f else 0f, motion.snappy())
        }
    }
    val dotShare: () -> Float = fraction ?: { dot.value }
    val outline = when {
        !enabled -> c.textDisabled
        selected -> c.accent
        else -> c.borderStrong
    }
    val dotColor = animateWeaveColor(if (enabled) c.accent else c.textDisabled)
    val dotSize = Weave.space.space2
    WeaveSurface(
        modifier,
        shape = Weave.shapes.round,
        ground = Color.Transparent,
        border = outline,
        borderWidth = Weave.stroke.emphasis,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(dotSize).drawWithCache {
                val radius = size.minDimension / 2f
                onDrawBehind {
                    val share = dotShare().coerceIn(0f, 1f)
                    if (share > 0f) {
                        val dot = dotColor.value
                        drawCircle(dot.copy(alpha = dot.alpha * share), radius * (0.4f + 0.6f * share))
                    }
                }
            },
        )
    }
}

@Preview
@Composable
private fun WeaveRadioPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveRadio(selected = true, onClick = {})
            WeaveRadio(selected = false, onClick = {})
            WeaveRadio(selected = true, onClick = {}, enabled = false)
        }
    }
}
