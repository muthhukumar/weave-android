package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveTrackColor

/** The indeterminate segment's share of the track: the still segment under reduce motion is this wide. */
private const val INDETERMINATE_SEGMENT = 0.3f

/** One sweep, segment-end first: the end travels from the start edge to a segment-length past the end edge. */
private const val SWEEP = 1.3f

/**
 * A horizontal progress bar on a track, optionally labelled and valued above it.
 *
 * It fills from empty when it first appears (at once under reduce motion), then follows [progress]
 * smoothly. A `null` [progress] is indeterminate: a segment sweeps the track while the length is
 * unknown, and passing from unknown to known — or back — hands over without a frame where the bar
 * is empty or full. Values outside 0–1 clamp (infinity is full, a negative is empty) and `NaN`
 * counts as unknown, so no value a calculation can produce crashes the bar.
 *
 * The whole bar is one accessibility node: a screen reader hears the [label] and then the
 * percentage once, or "<label>, in progress" while the length is unknown. It is not a live region
 * and never announces every step: announce the end yourself where it happens, with a live region
 * on the status text that changes then (`Modifier.weaveLiveRegion()`).
 *
 * Use it for a known or unknown amount of work in a row of its own. Don't use it for work of
 * unknown length *inside* a button or a small space — use [WeaveSpinner] there — and don't use
 * it to show a share of a whole with a number of its own beside a ring: use [WeaveProgressRing]
 * (in the extended tier) when the space is square.
 *
 * @param progress the share done, 0 to 1; null means the length is not known yet. `NaN` is treated
 *   as null, anything else is clamped into 0–1.
 * @param modifier applied to the whole bar, label included; the bar fills the width it is given.
 * @param color the fill colour; changing it fades to the new colour.
 * @param buffer a second fill behind [progress], for work already received but not yet applied
 *   (a download's buffered share), drawn in the strong border colour so it reads against the
 *   track in every mode. Clamped like [progress]; a buffer at or below progress draws nothing
 *   extra, and null draws none.
 * @param label words above the start of the bar, in the caption role; the label gives way to the
 *   value when both are tight and takes at most two lines. A blank label is no label. Adding or
 *   removing it animates.
 * @param showValue true shows the percentage above the end of the bar, in equal-width digits. It
 *   says 100% only when the work is done — 99.4% reads "99%" — and shows nothing while the length
 *   is unknown.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["progress bar", "loading", "upload", "download", "percent", "buffered", "indeterminate"])
@WeaveChanged("0.2.0", "Adds indeterminate and buffered fills, a label and value above the bar, and clamped values that never crash")
@Composable
public fun WeaveProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.accent,
    buffer: Float? = null,
    label: String? = null,
    showValue: Boolean = false,
) {
    val target = progress.sanitised()
    val bufferedTarget = buffer.sanitised()
    val shownLabel = label?.takeIf { it.isNotBlank() }
    val valueText = if (showValue) target?.let { WeaveFormat.percent(percentOf(it) / 100.0) } else null
    val header = if (shownLabel != null || valueText != null) shownLabel to valueText else null

    val motion = Weave.motion
    val shown = remember { Animatable(0f) }
    val shownBuffer = remember { Animatable(0f) }
    val sweep = remember { SweepState() }
    // The sweep exists only while the length is unknown: a known bar at rest asks for no frames,
    // and one scrolled out of a lazy list is not composed at all.
    val loop: State<Float>? = if (target == null) {
        rememberInfiniteTransition(label = "weave-progress-sweep")
            .animateFloat(0f, 1f, motion.ambientLoop(), label = "weave-progress-sweep-run")
    } else {
        null
    }
    // Where a handing-over fill starts: the segment end that was on screen, read from the last draw.
    val handoverStart = if (target != null && sweep.wasIndeterminate) handoverEnd(sweep.phase) else null

    LaunchedEffect(target) {
        if (target == null) {
            // Start the sweep where the fill's end is, so the hand-over does not jump.
            sweep.offset = shown.value / SWEEP
            sweep.phase = sweep.offset
            sweep.lastLoop = 0f
            sweep.wasIndeterminate = true
        } else {
            if (sweep.wasIndeterminate) {
                shown.snapTo(handoverStart ?: handoverEnd(sweep.phase))
                sweep.wasIndeterminate = false
            }
            shown.animateTo(target, motion.gentle())
        }
    }
    LaunchedEffect(bufferedTarget) {
        shownBuffer.animateTo(bufferedTarget ?: 0f, motion.gentle())
    }

    val track = weaveTrackColor()
    val fill = animateWeaveColor(color)
    val buffered = animateWeaveColor(Weave.colors.borderStrong)
    val reduced = motion.reduced
    Column(
        modifier.clearAndSetSemantics {
            if (shownLabel != null) this[SemanticsProperties.ContentDescription] = listOf(shownLabel)
            progressBarRangeInfo = if (target != null) ProgressBarRangeInfo(target, 0f..1f) else ProgressBarRangeInfo.Indeterminate
        },
    ) {
        WeaveVisible(header) { (text, value) ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = Weave.space.space1),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                verticalAlignment = Alignment.Top,
            ) {
                if (text != null) {
                    WeaveText(
                        text,
                        Modifier.weight(1f),
                        style = Weave.type.caption,
                        color = Weave.colors.textSecondary,
                        maxLines = 2,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (value != null) {
                    WeaveText(
                        value,
                        style = Weave.type.caption.withTabularFigures(),
                        color = Weave.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
        WeaveSurface(
            Modifier.fillMaxWidth().height(Weave.space.space1),
            shape = Weave.shapes.pill,
            ground = track,
        ) {
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val fromStart = layoutDirection != LayoutDirection.Rtl
                    fun x(fraction: Float): Float = if (fromStart) size.width * fraction else size.width * (1f - fraction)
                    val bufferEnd = shownBuffer.value
                    if (bufferEnd > 0f) {
                        val left = minOf(x(0f), x(bufferEnd))
                        val width = size.width * bufferEnd
                        val radius = minOf(size.height, width) / 2
                        drawRoundRect(
                            buffered.value,
                            topLeft = Offset(left, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    }
                    val known = target
                    if (known != null) {
                        val end = if (sweep.wasIndeterminate) (handoverStart ?: shown.value) else shown.value
                        val left = minOf(x(0f), x(end))
                        val width = size.width * end
                        val radius = minOf(size.height, width) / 2
                        drawRoundRect(
                            fill.value,
                            topLeft = Offset(left, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    } else if (reduced) {
                        // Still, in the middle (the owner's choice): a capsule of the segment's width, rounded at both
                        // ends where a fill's far end is square, so it never reads as a share done.
                        val left = size.width * (1f - INDETERMINATE_SEGMENT) / 2f
                        val width = size.width * INDETERMINATE_SEGMENT
                        val radius = minOf(size.height, width) / 2
                        drawRoundRect(
                            fill.value,
                            topLeft = Offset(left, 0f),
                            size = Size(width, size.height),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    } else {
                        val phase = sweep.phaseAt(loop?.value ?: 0f)
                        sweep.phase = phase
                        val endFractions = (phase * SWEEP - INDETERMINATE_SEGMENT) to (phase * SWEEP)
                        val first = x(endFractions.first).coerceIn(0f, size.width)
                        val second = x(endFractions.second).coerceIn(0f, size.width)
                        val left = minOf(first, second)
                        val width = maxOf(first, second) - left
                        if (width > 0f) {
                            val radius = minOf(size.height, width) / 2
                            drawRoundRect(
                                fill.value,
                                topLeft = Offset(left, 0f),
                                size = Size(width, size.height),
                                cornerRadius = CornerRadius(radius, radius),
                            )
                        }
                    }
                },
            )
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

/**
 * Where a fill starts when it takes over from the segment at [phase]: the segment's end, or its
 * start once the end has left the track — never empty, never full, for a phase inside the sweep.
 */
private fun handoverEnd(phase: Float): Float {
    val end = phase * SWEEP
    return if (end <= 1f) end else (end - INDETERMINATE_SEGMENT).coerceIn(0f, 1f)
}

/** The hand-over's plain fields. Written by effects and by the draw, read by the next draw: no recomposition. */
private class SweepState {
    /** The phase at which the segment's end matched the fill when the bar turned unknown. */
    var offset = 0f

    /** The last phase drawn, where a fill takes over when the bar turns known. */
    var phase = 0f

    /** The last loop value drawn: once it falls, the first run has reached the end. */
    var lastLoop = 0f

    /** True between turning unknown and the fill taking over. */
    var wasIndeterminate = false

    /**
     * The phase for a loop value. The first run goes from where the fill ended to the far end; the loop then runs back
     * and forth over the whole track. Both meet at the far end, so nothing jumps.
     */
    fun phaseAt(loop: Float): Float {
        if (loop < lastLoop) offset = 0f
        lastLoop = loop
        return offset + (1f - offset) * loop
    }
}

@Preview
@Composable
private fun WeaveProgressBarPreview() {
    WeavePreview { WeaveProgressBar(0.6f) }
}
