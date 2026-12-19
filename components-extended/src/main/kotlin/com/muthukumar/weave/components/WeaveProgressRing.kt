package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveTrackColor

/** Chasing head/tail indeterminate sweep, matching [WeaveSpinner] so circular loading speaks one motion language. */
private const val INDETERMINATE_ARC = 270f
private const val INDETERMINATE_MIN_ARC = 60f

/** Smooth in-out over 0..1, matching [WeaveSpinner]. */
private fun easeSweep(t: Float): Float = t * t * (3f - 2f * t)

/**
 * A progress ring with the percentage, or a [center] of your own, inside. The ring fills from empty when it first appears; the number
 * rolls when it changes.
 *
 * A `null` [progress] is indeterminate: a chasing arc sweeps clockwise around the track, its head and tail
 * easing out to a three-quarter span and back like [WeaveSpinner], and the centre number is hidden (a [center] of
 * your own still shows). Passing between known and unknown hands over at the arc's head without a jump. Values
 * outside 0–1 clamp and `NaN` counts as unknown, so no value a calculation can produce crashes the ring. The
 * percentage says 100% only at the very end — 99.4% reads "99%" — and a screen reader hears it once, from the
 * ring's own progress node; the printed number beside it is not read again.
 *
 * @param progress the share done, 0 to 1; null means the length is not known yet. `NaN` is treated
 *   as null, anything else is clamped into 0–1.
 * @param modifier applied to the ring.
 * @param size the ring's diameter.
 * @param color the fill colour; changing it fades to the new colour.
 * @param showNumber false hides the percentage (small rings in rows).
 * @param center shown inside the ring instead of the percentage: an icon, a short count ("3/5"). Keep it well inside
 *   [size]; the ring's line takes a ninth of it.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["progress ring", "circular progress", "loading", "percent", "indeterminate"])
@WeaveChanged("0.2.0", "Adds an indeterminate spinning arc, floored percentages, and clamped values that never crash")
@Composable
public fun WeaveProgressRing(
    progress: Float?,
    modifier: Modifier = Modifier,
    size: Dp = Weave.space.space14,
    color: Color = Weave.colors.accent,
    showNumber: Boolean = true,
    center: (@Composable () -> Unit)? = null,
) {
    val target = progress.sanitised()
    val motion = Weave.motion
    val shown = remember { Animatable(0f) }
    val sweep = remember { RingSweep() }
    val loop: State<Float>? = if (target == null) {
        rememberInfiniteTransition(label = "weave-ring-sweep")
            .animateFloat(0f, 1f, motion.spin(), label = "weave-ring-turn")
    } else {
        null
    }
    // Where a handing-over arc starts: the exact head of the chasing arc that was on screen.
    val handoverStart = if (target != null && sweep.wasIndeterminate) sweep.headTurn else null

    LaunchedEffect(target) {
        if (target == null) {
            sweep.offset = turnForEnd(shown.value)
            sweep.headTurn = shown.value % 1f
            sweep.wasIndeterminate = true
        } else {
            if (sweep.wasIndeterminate) {
                shown.snapTo(handoverStart ?: sweep.headTurn)
                sweep.wasIndeterminate = false
            }
            shown.animateTo(target, motion.gentle())
        }
    }

    val track = weaveTrackColor()
    val fill = animateWeaveColor(color)
    val percent = target?.let { "${percentOf(it)}%" }
    Box(
        modifier.size(size).semantics {
            progressBarRangeInfo = if (target != null) ProgressBarRangeInfo(target, 0f..1f) else ProgressBarRangeInfo.Indeterminate
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension / 9f
            val inset = stroke / 2
            val arcSize = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (target != null) {
                val end = if (sweep.wasIndeterminate) (handoverStart ?: shown.value) else shown.value
                drawArc(fill.value, -90f, 360f * end, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            } else {
                val loopTurn = loop?.value ?: 0f
                val head = INDETERMINATE_ARC * easeSweep((loopTurn * 2f).coerceAtMost(1f))
                val tail = INDETERMINATE_ARC * easeSweep((loopTurn * 2f - 1f).coerceAtLeast(0f))
                val startDeg = -90f + sweep.offset * 360f + loopTurn * 450f + tail
                val spanDeg = (head - tail).coerceAtLeast(0f) + INDETERMINATE_MIN_ARC
                sweep.headTurn = (((startDeg + spanDeg + 90f) / 360f) % 1f + 1f) % 1f
                drawArc(fill.value, startDeg, spanDeg, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        WeaveVisible(center) { it() }
        // The digits roll one by one in a row, which right to left would reverse: a percentage
        // is written in its digits' order in every layout direction.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            WeaveVisible(percent.takeIf { showNumber && center == null }, Modifier.clearAndSetSemantics { }) { value ->
                WeaveRollingNumber(value, style = Weave.type.caption, color = Weave.colors.text)
            }
        }
    }
}

/** What a caller-supplied share means here: `NaN` is unknown, everything else clamps into 0–1. */
private fun Float?.sanitised(): Float? = this?.takeUnless { it.isNaN() }?.coerceIn(0f, 1f)

/**
 * The whole percent to show and say: 99.4% is 99, and 100 only at the very end. The hair on top is for Floats: 0.53f
 * times 100 is 52.999996.
 */
private fun percentOf(fraction: Float): Int = if (fraction >= 1f) 100 else (fraction * 100f + 0.001f).toInt().coerceAtMost(99)

/** The turn offset so the indeterminate arc starts at [end] of a full turn. */
private fun turnForEnd(end: Float): Float = ((end % 1f) + 1f) % 1f

/** The hand-over's plain fields. Written by effects and by the draw, read by the next draw: no recomposition. */
private class RingSweep {
    /** The turn offset that matched the filled arc's end when the ring turned unknown. */
    var offset = 0f

    /** The last head position drawn (0..1 from top), where a filled arc resumes when the ring turns known. */
    var headTurn = 0f

    /** True between turning unknown and the filled arc taking over. */
    var wasIndeterminate = false
}

@Preview
@Composable
private fun WeaveProgressRingPreview() {
    WeavePreview { WeaveProgressRing(0.42f) }
}
