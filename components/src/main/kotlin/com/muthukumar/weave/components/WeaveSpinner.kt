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
import androidx.compose.ui.graphics.isSpecified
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
 * head, growing and shrinking each turn, over a track with round ends. On the default colour the track is the theme's
 * neutral track, matching [WeaveProgressRing] and [WeaveProgressBar]; when a caller gives [color] the track is that
 * colour at the theme's track opacity, so the spinner stays legible on a filled button or other coloured ground.
 * Prefer [WeaveSkeleton] for content that is loading into a known layout. Under reduce motion it stops turning
 * and fades slowly between [Weave.opacity.spinnerMin] and full strength instead of sitting frozen, keeping the arc
 * at least 3:1 against its ground; it always turns the same clockwise way right to left.
 *
 * A screen reader hears this as a progress indicator that is in progress, and nothing else: if the
 * work already has a spoken status nearby, this stays silent beside it rather than saying "Loading"
 * a second time.
 *
 * @param modifier applied to the spinner.
 * @param color the arc colour; [Color.Unspecified] uses the theme's accent and its neutral track.
 * @param size the diameter, an icon size.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["spinner", "loading", "indeterminate", "busy indicator", "please wait"])
@WeaveChanged("0.2.0", "The track is neutral on the default accent and follows a caller's colour; reduced motion fades within a readable range")
@Composable
public fun WeaveSpinner(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    size: Dp = Weave.size.iconMd,
) {
    val motion = Weave.motion
    val clock = rememberInfiniteTransition(label = "weave-spinner")
        .animateFloat(0f, 1f, motion.spin(), label = "weave-spinner-turn")
    val calm = if (motion.reduced) {
        rememberInfiniteTransition(label = "weave-spinner-calm")
            .animateFloat(Weave.opacity.spinnerMin, 1f, motion.calmFade(), label = "weave-spinner-calm-alpha")
    } else {
        null
    }
    val ink = if (color.isSpecified) color else Weave.colors.accent
    val track = if (color.isSpecified) ink.copy(alpha = ink.alpha * Weave.opacity.track) else weaveTrackColor()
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
        drawArc(ink, turn * 450f + tail - 90f, head - tail + MIN_ARC, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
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
