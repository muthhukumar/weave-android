package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveStatus
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.label

/**
 * A small coloured dot that says where a job, a device or a person stands, with its word beside it.
 * Use it for the status of a run, a presence, a subscription or a connection, where a full status row is too much.
 *
 * The colour is the status's own: idle and cancelled read neutral, pending and running informational, done a
 * success, warning and blocked a warning, failed a danger. Colour alone never carries the meaning: keep the
 * visible [label] on, or write the status in words near a dot that has none.
 *
 * When [pulse] is on, a soft halo breathes out of the dot on `Weave.motion.pulse`; it is drawn outside the dot's
 * 8dp box, so it never changes the layout, and reduce motion leaves the dot still and haloes nothing.
 *
 * @param status the status to show; it decides the colour and, unless [label] says otherwise, the word.
 * @param modifier applied to the dot and its label.
 * @param label the visible word after the dot; null shows no text and the status is only announced by a screen
 *   reader, so put the status in words somewhere else on screen as well.
 * @param pulse true breathes a halo for a live status; on by default only while [status] is [WeaveStatus.Running].
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["status", "presence", "online", "health", "indicator"])
@Composable
public fun WeaveStatusDot(
    status: WeaveStatus,
    modifier: Modifier = Modifier,
    label: String? = status.label,
    pulse: Boolean = status == WeaveStatus.Running,
) {
    val c = Weave.colors
    val dot = when (status) {
        WeaveStatus.Idle, WeaveStatus.Cancelled -> c.borderStrong
        else -> status.tone.fill()
    }
    StatusDotLayout(
        color = dot,
        label = label,
        description = if (label == null) status.label else null,
        pulse = pulse,
        modifier = modifier,
    )
}

/**
 * A dot in any colour: a project, a tag, a calendar, a chart legend. It names nothing on its own, so use it only
 * beside a visible [label] that says what the colour means.
 *
 * @param color the dot's colour, e.g. `Weave.colors.paletteColor(index)`.
 * @param modifier applied to the dot and its label.
 * @param label the visible word after the dot; null draws a decorative dot that a screen reader skips entirely,
 *   so keep the meaning in visible words beside it.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["color dot", "tag", "project", "legend", "presence"])
@Composable
public fun WeaveStatusDot(
    color: Color,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    StatusDotLayout(color = color, label = label, description = null, pulse = false, modifier = modifier)
}

@Composable
private fun StatusDotLayout(
    color: Color,
    label: String?,
    description: String?,
    pulse: Boolean,
    modifier: Modifier,
) {
    val dotSize = Weave.space.space2
    val caption = Weave.type.caption
    val colors = Weave.colors
    // The dot sits on the middle of the label's first line, not of the whole block: a two-line label keeps it at
    // the top. The caption's line height is in sp, so it grows with the font scale exactly as the first line does.
    val lineHeight = with(LocalDensity.current) { if (caption.lineHeight.isSp) caption.lineHeight.toDp() else 0.dp }
    val top = if (label == null) 0.dp else ((lineHeight - dotSize) * 0.5f).coerceAtLeast(0.dp)
    val halo = rememberHalo(pulse)
    val glow = Weave.opacity.track
    val reach = with(LocalDensity.current) { Weave.space.space1.toPx() }
    val haloDraw = if (halo == null) {
        Modifier
    } else {
        Modifier.drawBehind {
            val p = halo.value
            drawCircle(
                color = color.copy(alpha = glow * (1f - p)),
                radius = size.minDimension * 0.5f + reach * p,
                center = center,
            )
        }
    }
    Row(
        modifier = if (description == null) {
            modifier.semantics(mergeDescendants = true) {}
        } else {
            modifier.semantics(mergeDescendants = true) { contentDescription = description }
        },
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        verticalAlignment = Alignment.Top,
    ) {
        WeaveSurface(
            Modifier.padding(top = top).size(dotSize).then(haloDraw),
            shape = Weave.shapes.round,
            ground = color,
        ) {}
        if (label != null) {
            WeaveText(label, style = caption, color = colors.textSecondary)
        }
    }
}

/** The halo's breathing value while [pulsing], read only while drawing; null under reduce motion, where nothing pulses. */
@Composable
private fun rememberHalo(pulsing: Boolean): State<Float>? {
    if (!pulsing || Weave.motion.reduced) return null
    val transition = rememberInfiniteTransition(label = "weave-status-dot")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = Weave.motion.pulse(),
        label = "weave-status-halo",
    )
}

@Preview
@Composable
private fun WeaveStatusDotPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveStatusDot(WeaveStatus.Running)
            WeaveStatusDot(WeaveStatus.Success, label = "Backup")
            WeaveStatusDot(Weave.colors.paletteColor(0), label = "Design")
        }
    }
}
