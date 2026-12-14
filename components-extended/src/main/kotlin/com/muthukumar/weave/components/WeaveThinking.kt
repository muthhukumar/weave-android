package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlinx.coroutines.delay

/**
 * The "working on it" indicator for an assistant: a soft wave passes through three dots in the brand colour
 * (each rises a few dp and brightens, then settles level with the words) and a verb that changes every few seconds
 * ("Thinking", "Reading", …) with a short vertical slide.
 *
 * @param modifier applied to the row.
 * @param verbs the words to cycle through; one word stays put.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveThinking(
    modifier: Modifier = Modifier,
    verbs: List<String> = listOf("Thinking"),
) {
    val motion = Weave.motion
    // One linear clock per cycle; each dot rides the same wave a little after the one before.
    val phase = rememberInfiniteTransition(label = "weave-thinking")
        .animateFloat(0f, 1f, motion.spin(), label = "weave-thinking-phase")
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(verbs) {
        index = 0
        while (verbs.size > 1) {
            delay(VERB_HOLD_MS)
            index = (index + 1) % verbs.size
        }
    }
    val dot = Weave.colors.brand
    // The faintest a dot gets as the wave passes; it brightens to full as it rises.
    val faint = Weave.opacity.thinkingMin
    val rise = Weave.space.space1
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        // The dots rest on the canvas's centre, which the row centres on the words.
        Canvas(Modifier.testTag(THINKING_DOTS_TAG).size(Weave.space.space8, Weave.space.space4)) {
            val r = size.width / 11f
            val gap = (size.width - 6 * r) / 2f
            for (i in 0 until 3) {
                val lift = swell(phase.value - i * SWELL_LAG)
                val x = r + i * (2 * r + gap)
                val y = size.height / 2 - lift * rise.toPx()
                drawCircle(dot.copy(alpha = faint + (1f - faint) * lift), r * (1f + 0.15f * lift), Offset(x, y))
            }
        }
        AnimatedContent(verbs.getOrElse(index) { "" }, transitionSpec = { motion.sharedAxis(WeaveAxis.Y) }, label = "weave-thinking-verb") { verb ->
            WeaveText(verb, style = Weave.type.callout, color = Weave.colors.brand)
        }
    }
}

/**
 * How high a dot is at clock position [t], 0 to 1: a swell that leaves and lands with no speed, so the dot is never
 * kicked off or stopped dead. It fills most of the cycle: as one dot settles the next is already on its way, and
 * the three read as one wave passing through.
 */
private fun swell(t: Float): Float {
    val local = t.mod(1f) / SWELL_SHARE
    if (local >= 1f) return 0f
    return (1f - kotlin.math.cos(local * 2f * kotlin.math.PI.toFloat())) / 2f
}

/** The share of a cycle one dot is in motion for. */
private const val SWELL_SHARE = 0.8f

/** How far behind the dot before it each dot runs, as a share of the cycle. */
private const val SWELL_LAG = 0.15f

/** Test tag of the dots of [WeaveThinking]. */
internal const val THINKING_DOTS_TAG = "weave-thinking-dots"

/** How long each verb of [WeaveThinking] stays: a reading pause, not motion. */
private const val VERB_HOLD_MS = 2_400L

@Preview
@Composable
private fun WeaveThinkingPreview() {
    WeavePreview { WeaveThinking(verbs = listOf("Thinking", "Reading files")) }
}
