package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveTrackColor
import kotlin.math.roundToInt

/**
 * A slider for a value in a range. The thumb follows the finger with the drag spring; a tap jumps there.
 * With [steps] it snaps to evenly spaced values, each one a light haptic tick as the thumb reaches it.
 *
 * @param value the current value.
 * @param onValueChange called while dragging.
 * @param modifier applied to the slider.
 * @param valueRange the allowed range.
 * @param steps how many values between the ends; 0 for continuous.
 * @param enabled false mutes it and ignores input.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    // The thumb follows the finger directly while dragging; a tap or a value set from outside settles on snappy.
    var dragging by remember { mutableStateOf(false) }
    val thumb = remember { Animatable(fraction) }
    LaunchedEffect(fraction, dragging) { if (dragging) thumb.snapTo(fraction) else thumb.animateTo(fraction, motion.snappy()) }
    val onChange by rememberUpdatedState(onValueChange)
    val haptics by rememberUpdatedState(Weave.haptics)
    // The stop the thumb is at: a finger dragging across moves calls in before the new value comes back.
    val stop = remember { intArrayOf(0) }
    SideEffect { if (!dragging) stop[0] = (fraction * (steps + 1)).roundToInt() }
    fun pick(x: Float, width: Int) {
        var f = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (steps > 0) {
            val next = (f * (steps + 1)).roundToInt()
            if (next != stop[0]) haptics.frequentTick()
            stop[0] = next
            f = next / (steps + 1).toFloat()
        }
        onChange(valueRange.start + f * span)
    }
    val fill by animateWeaveColor(if (enabled) c.accent else c.textDisabled)
    val track = weaveTrackColor()
    val thumbColor = c.background
    val edge = c.border
    // The ring around the thumb: one pixel, from the stroke token.
    val hairline = with(LocalDensity.current) { Weave.stroke.hairline.toPx() }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                setProgress { v -> onChange(v.coerceIn(valueRange)); true }
            }
            .pointerInput(enabled, steps, valueRange) {
                if (enabled) detectTapGestures { pick(it.x, size.width) }
            }
            .pointerInput(enabled, steps, valueRange) {
                if (enabled) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ -> pick(change.position.x, size.width) }
                }
            },
    ) {
        val r = size.height * Weave.metrics.sliderThumbRatio
        val y = size.height / 2
        val x = r + (size.width - 2 * r) * thumb.value
        val line = r / 2.5f
        // The track's round ends touch the slider's edges, so it lines up with the content around it.
        drawLine(track, Offset(line, y), Offset(size.width - line, y), line * 2, StrokeCap.Round)
        drawLine(fill, Offset(line, y), Offset(x, y), line * 2, StrokeCap.Round)
        drawCircle(edge, r + hairline, Offset(x, y))
        drawCircle(thumbColor, r, Offset(x, y))
    }
}

@Preview
@Composable
private fun WeaveSliderPreview() {
    WeavePreview { WeaveSlider(0.4f, {}) }
}
