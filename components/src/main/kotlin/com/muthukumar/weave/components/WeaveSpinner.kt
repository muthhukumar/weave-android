package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveTrackColor

/**
 * An indeterminate spinner for work of unknown length: an arc that turns while its tail chases its
 * head, growing and shrinking each turn, over a track in the arc colour at the theme's track opacity.
 * Prefer [WeaveSkeleton] for content that is loading into a known layout. Under reduce motion it stops turning
 * and fades slowly instead of sitting frozen; it always turns the same clockwise way right to left. Its track uses
 * the theme's track colour and round ends, matching [WeaveProgressRing] and [WeaveProgressBar].
 *
 * A screen reader hears this as a progress indicator that is in progress, and nothing else: if the
 * work already has a spoken status nearby, this stays silent beside it rather than saying "Loading"
 * a second time.
 *
 * @param modifier applied to the spinner.
 * @param color the arc colour.
 * @param size the diameter, an icon size.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["spinner", "loading", "indeterminate", "busy indicator", "please wait"])
@WeaveChanged("0.2.0", "The track takes its alpha from the theme's track opacity")
@Composable
public fun WeaveSpinner(
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
    size: Dp = Weave.size.iconMd,
) {
    val motion = Weave.motion
    val clock = rememberInfiniteTransition(label = "weave-spinner")
        .animateFloat(0f, 1f, motion.spin(), label = "weave-spinner-turn")
    val calm = if (motion.reduced) {
        rememberInfiniteTransition(label = "weave-spinner-calm")
            .animateFloat(Weave.opacity.thinkingMin, 1f, motion.calmFade(), label = "weave-spinner-calm-alpha")
    } else {
        null
    }
    val track = weaveTrackColor()
    Canvas(
        modifier
            .size(size)
            .graphicsLayer { alpha = calm?.value ?: 1f }
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val turn = clock.value
        val stroke = this.size.minDimension / 9f
        val inset = stroke / 2
        val arc = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
        // The head runs ahead in the first half of the loop and the tail catches up in the second, so the arc
        // stretches then shrinks. The base turns 450° per loop: with the tail's 270°, every loop ends where
        // the next begins, so the wrap never jumps.
        val head = ARC * ease((turn * 2f).coerceAtMost(1f))
        val tail = ARC * ease((turn * 2f - 1f).coerceAtLeast(0f))
        drawArc(track, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(color, turn * 450f + tail - 90f, head - tail + MIN_ARC, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

/** How far the spinner's head runs ahead of its tail, and the shortest the arc gets (degrees). */
private const val ARC = 270f
private const val MIN_ARC = 60f

/** Smooth in-out over 0..1, for the spinner's head and tail. */
private fun ease(t: Float): Float = t * t * (3f - 2f * t)

@Preview
@Composable
private fun WeaveSpinnerPreview() {
    WeavePreview { WeaveSpinner() }
}
