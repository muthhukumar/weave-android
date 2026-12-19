package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveInteractive
import kotlin.math.roundToInt

/**
 * An on/off switch. The thumb slides with a spring and the track takes its colour as the thumb crosses it; turning it gives a
 * toggle haptic. No ripple. A disabled switch keeps showing its state, muted. In a right-to-left layout the thumb
 * starts at the right and slides left when turned on.
 *
 * @param checked whether it is on.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the switch (a full touch target).
 * @param enabled false mutes it and ignores taps.
 * @param label accessibility-only name for a switch that stands alone ("Notifications"); nothing is drawn. Leave it
 *   null inside a row whose own text already names the setting.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0", keywords = ["switch", "toggle", "on off", "setting"])
@WeaveChanged("0.2.0", "Adds `label`, a name for TalkBack when the switch stands alone")
@Composable
public fun WeaveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: String? = null,
) {
    val c = Weave.colors
    val dark = Weave.mode.isDark
    val motion = Weave.motion
    val haptics = Weave.haptics
    val trackH = Weave.space.space6
    val trackW = Weave.space.space10 + Weave.space.space1
    val thumb = trackH - Weave.space.space1
    val inset = Weave.space.space05
    val shape = Weave.shapes.pill
    // One progress drives the thumb, stretch and track so colour never lags travel.
    val position = animateFloatAsState(if (checked) 1f else 0f, motion.snappy(), label = "weave-switch")
    val on = animateWeaveColor(if (enabled) c.accent else c.accentSubtle)
    val off = if (dark) c.controlGround else c.borderStrong
    val offThumb = if (!enabled) c.textDisabled else if (dark) c.text else c.onAccent
    val onThumb = if (enabled) c.onAccent else c.background
    val border = if (dark && !checked) c.borderStrong else Color.Transparent
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            // As wide as it looks, so it lines up with the content edge of its row; Compose extends the touch
            // target sideways to the minimum on its own.
            .size(trackW, Weave.size.touchMin)
            // NoRipple: the thumb sliding across is the feedback.
            .weaveInteractive(WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Switch), source, enabled),
        contentAlignment = Alignment.Center,
    ) {
        // The track is the shape a person presses, so it draws the keyboard ring and the pointer's layer: the tap stays on
        // the whole touch target above, and both draw in the track's own pill rather than in the air around it.
        WeaveSurface(
            Modifier
                .size(trackW, trackH)
                // The label lives on the child the way a button's text does, so Android's accessibility tree
                // and Compose's merged node both carry it once; nothing is drawn.
                .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })
                .drawWithCache {
                val track = shape.createOutline(size, layoutDirection, this)
                onDrawBehind { drawOutline(track, lerp(off, on.value, position.value.coerceIn(0f, 1f))) }
            },
            shape = shape,
            ground = Color.Transparent,
            border = border,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.NoRipple) },
        ) {
            WeaveSurface(
                Modifier
                    .offset { IntOffset(lerp(inset.toPx(), (trackW - thumb - inset).toPx(), position.value).roundToInt(), 0) }
                    .graphicsLayer {
                        val p = position.value.coerceIn(0f, 1f)
                        scaleX = 1f + sin(p * PI.toFloat()) * 0.14f
                    }
                    .align(Alignment.CenterStart)
                    .size(thumb)
                    .drawWithCache {
                        val dot = shape.createOutline(size, layoutDirection, this)
                        onDrawBehind {
                            val p = position.value.coerceIn(0f, 1f)
                            drawOutline(dot, lerp(offThumb, onThumb, p))
                        }
                    },
                shape = shape,
                ground = Color.Transparent,
            ) {}
        }
    }
}

@Preview
@Composable
private fun WeaveSwitchPreview() {
    WeavePreview { WeaveSwitch(checked = true, onCheckedChange = {}) }
}
