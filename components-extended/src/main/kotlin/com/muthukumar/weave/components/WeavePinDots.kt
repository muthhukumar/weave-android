package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/** The tag of a PIN dot, followed by its index. */
internal const val PIN_DOT_TAG = "weave-pin-dot"

/** The tag of the whole row of dots. */
internal const val PIN_DOTS_TAG = "weave-pin-dots"

private const val PIN_ERROR_KEY = "error"

/** How small a filling dot starts before it springs to full size. */
private const val PIN_DOT_START_SCALE = 0.6f

/**
 * A row of dots showing how much of a PIN or passcode has been entered; display only, never interactive.
 *
 * A dot fills with the theme's colour and a small scale motion, without moving its neighbours. Empty dots are a
 * hairline in `borderStrong`; filled dots are `text`. With [error] the dots turn `danger`, the row shakes sideways
 * once (skipped under reduce motion) and `Weave.haptics` plays `reject()` once when the error arrives; an error
 * present at the start, after rotation or on recomposition does not repeat. Many dots on a 320 dp screen shrink
 * their gaps first, then the dots if still too wide.
 *
 * A screen reader hears one sentence, "[label], N of M entered", and ", error" when [error], announced politely
 * when it changes. [filled] is clamped to 0..[length].
 *
 * Use it above [WeaveKeypad] on a lock screen. For a one-time code that is also edited in place use [WeaveCodeField].
 *
 * @param length the number of dots.
 * @param filled how many dots are filled; clamped to 0..[length].
 * @param modifier applied to the dot row.
 * @param error true turns the dots `danger`, adds "error" to the spoken state and shakes on arrival.
 * @param label what the dots are, read before the count ("PIN").
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["pin", "passcode", "dots", "pin entry", "lock screen", "pin dots"],
)
@Composable
public fun WeavePinDots(
    length: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    label: String = "PIN",
) {
    val total = length.coerceAtLeast(0)
    val count = filled.coerceIn(0, total)
    val haptics = Weave.haptics
    val spoken = buildString {
        append(label)
        append(", ")
        append(count)
        append(" of ")
        append(total)
        append(" entered")
        if (error) append(", error")
    }
    val dotSize = Weave.space.space3
    val dotGap = Weave.space.space2
    val policy = remember(total, dotSize, dotGap) { PinDotsPolicy(total, dotSize, dotGap) }
    Box(
        modifier
            .testTag(PIN_DOTS_TAG)
            .weaveShake(if (error) PIN_ERROR_KEY else null, onShake = { haptics.reject() })
            .clearAndSetSemantics {
                contentDescription = spoken
                // Without dots there is nothing to see and nothing to say.
                if (total > 0) {
                    liveRegion = LiveRegionMode.Polite
                }
            },
    ) {
        Layout(
            content = {
                for (i in 0 until total) {
                    PinDot(
                        filled = i < count,
                        error = error,
                        size = dotSize,
                        modifier = Modifier.testTag("$PIN_DOT_TAG-$i"),
                    )
                }
            },
            measurePolicy = policy,
        )
    }
}

@Composable
private fun PinDot(filled: Boolean, error: Boolean, size: Dp, modifier: Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val arrival = remember { Animatable(1f) }
    val seen = remember { FilledSeen(filled) }
    LaunchedEffect(filled) {
        val changed = filled != seen.value
        seen.value = filled
        if (!changed) return@LaunchedEffect
        if (!filled || motion.reduced) {
            arrival.snapTo(1f)
            return@LaunchedEffect
        }
        arrival.snapTo(0f)
        arrival.animateTo(1f, motion.snappy())
    }
    val ground = if (filled) (if (error) c.danger else c.text) else Color.Transparent
    val border = if (filled) Color.Transparent else (if (error) c.danger else c.borderStrong)
    WeaveSurface(
        modifier = modifier
            .graphicsLayer {
                val p = arrival.value.coerceIn(0f, 1f)
                val s = PIN_DOT_START_SCALE + (1f - PIN_DOT_START_SCALE) * p
                scaleX = s
                scaleY = s
                alpha = p
            },
        shape = Weave.shapes.round,
        ground = ground,
        border = border,
        borderWidth = Weave.stroke.hairline,
    ) {}
}

private class FilledSeen(var value: Boolean)

/** The dots row: 12 dp dots with equal gaps; on a narrow window the gaps shrink first, then the dots if needed. */
private class PinDotsPolicy(
    private val count: Int,
    private val dotSize: Dp,
    private val gap: Dp,
) : MeasurePolicy {
    private fun metrics(maxWidth: Int, bounded: Boolean, dotPx: Int, gapPx: Int): Pair<Int, Int> {
        if (count <= 0) return 0 to 0
        var dot = dotPx
        var gaps = gapPx
        if (!bounded) return dot to gaps
        if (count > 1) {
            val natural = count * dot + (count - 1) * gaps
            if (natural > maxWidth) {
                val roomForGaps = maxWidth - count * dot
                gaps = if (roomForGaps <= 0) 0 else minOf(gaps, roomForGaps / (count - 1))
            }
            if (count * dot + (count - 1) * gaps > maxWidth || count * dot > maxWidth) {
                dot = maxWidth / count
                gaps = 0
            }
        } else if (dot > maxWidth) {
            dot = maxWidth
        }
        return dot to gaps
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val dotPx = dotSize.roundToPx()
        val gapPx = gap.roundToPx()
        val (dot, gaps) = metrics(constraints.maxWidth, constraints.hasBoundedWidth, dotPx, gapPx)
        val row = if (count <= 0) 0 else count * dot + (count - 1) * gaps
        val width = row.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = if (count <= 0) constraints.minHeight else dot.coerceAtLeast(constraints.minHeight)
        val placeables = measurables.map { it.measure(Constraints.fixed(dot, dot)) }
        return layout(width, height) {
            placeables.forEachIndexed { i, placeable ->
                placeable.placeRelative(i * (dot + gaps), 0)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        maxIntrinsicWidth(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        if (count <= 0) return 0
        val dot = dotSize.roundToPx()
        val gapPx = gap.roundToPx()
        return count * dot + (count - 1) * gapPx
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        if (count <= 0) return 0
        val dotPx = dotSize.roundToPx()
        val gapPx = gap.roundToPx()
        val (dot, _) = metrics(width, width != Constraints.Infinity, dotPx, gapPx)
        return dot
    }
}

@Preview
@Composable
private fun WeavePinDotsPreview() {
    WeavePreview { WeavePinDots(length = 6, filled = 3) }
}

@Preview
@Composable
private fun WeavePinDotsErrorPreview() {
    WeavePreview { WeavePinDots(length = 6, filled = 2, error = true) }
}
