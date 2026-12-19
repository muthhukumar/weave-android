package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

private const val THUMB_HOLD_GROW = 1.24f

/**
 * A slider for a value in a range. Its track is the same track as progress bars and its thumb grows on hold,
 * follows the finger at once while dragging and settles on the theme's `snappy` spring; a tap jumps there.
 * With [steps] it snaps to evenly spaced values, each one a light haptic tick as the thumb reaches it. A
 * vertical drag lets a surrounding list scroll.
 *
 * @param value the current value.
 * @param onValueChange called while dragging.
 * @param modifier applied to the slider.
 * @param valueRange the allowed range.
 * @param steps how many values between the ends; 0 for continuous.
 * @param enabled false mutes it and ignores input.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0", keywords = ["slider", "range", "value", "drag", "steps"])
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
    var dragging by remember { mutableStateOf(false) }
    val thumb = remember { Animatable(fraction) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(fraction, dragging) {
        if (dragging) return@LaunchedEffect
        thumb.animateTo(fraction, motion.snappy())
    }
    val thumbScale = animateFloatAsState(
        if (dragging) THUMB_HOLD_GROW else 1f,
        motion.bouncy(),
        label = "weave-slider-scale",
    )
    val haloAlpha = animateFloatAsState(if (dragging) 1f else 0f, motion.enter(), label = "weave-slider-halo")
    val onChange by rememberUpdatedState(onValueChange)
    val haptics by rememberUpdatedState(Weave.haptics)
    val stop = remember { intArrayOf(0) }
    SideEffect { if (!dragging) stop[0] = (fraction * (steps + 1)).roundToInt() }
    val fill by animateWeaveColor(if (enabled) c.accent else c.textDisabled)
    val track = weaveTrackColor()
    val ringColor = c.background
    val haloColor = fill.copy(alpha = fill.alpha * Weave.opacity.focus)
    val tickColor = c.textTertiary
    val cutout = with(LocalDensity.current) { Weave.stroke.emphasis.toPx() }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
                if (!enabled) disabled()
                setProgress { v ->
                    onChange(v.coerceIn(valueRange))
                    true
                }
            }
            .pointerInput(enabled, steps, valueRange) {
                if (!enabled) return@pointerInput
                fun emit(raw: Float) {
                    var f = raw.coerceIn(0f, 1f)
                    if (steps > 0) {
                        val next = (f * (steps + 1)).roundToInt()
                        if (next != stop[0]) haptics.frequentTick()
                        stop[0] = next
                        f = next / (steps + 1).toFloat()
                    }
                    onChange(valueRange.start + f * span)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val id = down.id
                    val start = down.position
                    var horizontal = false
                    var active = true
                    dragging = true
                    while (active) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == id } ?: break
                        if (!change.pressed) {
                            if (!horizontal) emit(start.x / size.width.coerceAtLeast(1))
                            active = false
                            break
                        }
                        val dx = abs(change.position.x - start.x)
                        val dy = abs(change.position.y - start.y)
                        if (!horizontal) {
                            val slop = viewConfiguration.touchSlop
                            if (dx > slop || dy > slop) {
                                if (dx >= dy) {
                                    horizontal = true
                                    change.consume()
                                    val raw = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) { thumb.snapTo(raw) }
                                    emit(raw)
                                } else {
                                    active = false
                                    break
                                }
                            }
                        } else {
                            change.consume()
                            val raw = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { thumb.snapTo(raw) }
                            emit(raw)
                        }
                    }
                    dragging = false
                }
            },
    ) {
        val baseR = size.height * Weave.metrics.sliderThumbRatio
        val r = baseR * thumbScale.value
        val edge = baseR * THUMB_HOLD_GROW
        val y = size.height / 2
        val x = edge + (size.width - 2 * edge) * thumb.value
        val line = baseR / 2.5f
        drawLine(track, Offset(line, y), Offset(size.width - line, y), line * 2, StrokeCap.Round)
        drawLine(fill, Offset(line, y), Offset(x, y), line * 2, StrokeCap.Round)
        if (steps > 0) {
            val tickR = line * 0.55f
            for (i in 0..steps + 1) {
                val tx = edge + (size.width - 2 * edge) * (i / (steps + 1).toFloat())
                val passed = tx <= x
                drawCircle(if (passed) ringColor.copy(alpha = Weave.opacity.dimmed) else tickColor, tickR, Offset(tx, y))
            }
        }
        val halo = haloAlpha.value
        if (halo > 0f) {
            drawCircle(haloColor.copy(alpha = haloColor.alpha * halo), r * 1.6f, Offset(x, y))
        }
        drawCircle(ringColor, r + cutout * 0.75f, Offset(x, y))
        drawCircle(fill, r, Offset(x, y))
    }
}

@Preview
@Composable
private fun WeaveSliderPreview() {
    WeavePreview { WeaveSlider(0.4f, {}) }
}
