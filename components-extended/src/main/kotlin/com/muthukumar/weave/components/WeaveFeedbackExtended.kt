package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
/**
 * A progress ring with the percentage inside. The ring fills from empty when it first appears; the number
 * rolls when it changes.
 *
 * @param progress 0 to 1.
 * @param modifier applied to the ring.
 * @param size the ring's diameter.
 * @param color the fill colour.
 * @param showNumber false hides the percentage (small rings in rows).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveProgressRing(
    @WeaveAnimated progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = Weave.space.space14,
    color: Color = Weave.colors.accent,
    showNumber: Boolean = true,
) {
    val p = progress.coerceIn(0f, 1f)
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(p) { shown.animateTo(p, motion.gentle()) }
    val track = Weave.colors.surfaceRaised
    val percent = (p * 100).roundToInt()
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo(p, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension / 10f
            val inset = stroke / 2
            val arcSize = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(color, -90f, 360f * shown.value, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        WeaveVisible(percent.takeIf { showNumber }) { value ->
            RollingNumber("$value%", style = Weave.type.caption, color = Weave.colors.text)
        }
    }
}

@Preview
@Composable
private fun WeaveProgressRingPreview() {
    WeavePreview { WeaveProgressRing(0.42f) }
}

/**
 * The "working on it" indicator for an assistant: three dots in the brand colour hop one after another
 * (each rises, swells and brightens, then settles) and a verb that changes every few seconds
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
    // One linear clock per cycle; each dot takes its hop at its own moment within it.
    val phase by rememberInfiniteTransition(label = "weave-thinking")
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
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        Canvas(Modifier.size(Weave.space.space8, Weave.space.space4)) {
            val r = size.width / 11f
            val gap = (size.width - 6 * r) / 2f
            for (i in 0 until 3) {
                val hop = hop(phase - i * 0.16f)
                val x = r + i * (2 * r + gap)
                val y = size.height - r - hop * (size.height - 2 * r)
                drawCircle(dot.copy(alpha = 0.45f + 0.55f * hop), r * (1f + 0.25f * hop), Offset(x, y))
            }
        }
        AnimatedContent(verbs.getOrElse(index) { "" }, transitionSpec = { motion.sharedAxis(WeaveAxis.Y) }, label = "weave-thinking-verb") { verb ->
            WeaveText(verb, style = Weave.type.callout, color = Weave.colors.brand)
        }
    }
}

/**
 * A dot's hop at clock position [t]: rises and falls in the first half of the cycle (a smooth arc), rests
 * in the second, so the three dots take turns like a wave.
 */
private fun hop(t: Float): Float {
    val local = t.mod(1f)
    if (local >= 0.5f) return 0f
    return kotlin.math.sin(local * 2f * kotlin.math.PI.toFloat()).coerceAtLeast(0f)
}

/** How long each verb of [WeaveThinking] stays: a reading pause, not motion. */
private const val VERB_HOLD_MS = 2_400L

@Preview
@Composable
private fun WeaveThinkingPreview() {
    WeavePreview { WeaveThinking(verbs = listOf("Thinking", "Reading files")) }
}

/**
 * A small label that appears above [content] on long-press and hides again after a moment. Use for
 * icon-only controls whose meaning is not obvious.
 *
 * @param text the label.
 * @param modifier applied to the anchor box.
 * @param content the control the tooltip explains.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveTooltip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false) }
    val motion = Weave.motion
    val haptics = Weave.haptics
    LaunchedEffect(state.targetState) {
        if (state.targetState) {
            delay(TOOLTIP_MS)
            state.targetState = false
        }
    }
    // Watches the long-press before the content's own taps see it (an icon button's click would otherwise
    // take the gesture), and swallows the release once the tooltip shows so the button does not fire.
    Box(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        val c = e.changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                }
                if (released == null) {
                    haptics.pickUp()
                    state.targetState = true
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        e.changes.forEach { it.consume() }
                        if (e.changes.none { it.pressed }) break
                    }
                }
            }
        },
    ) {
        content()
        if (state.currentState || state.targetState) {
            Popup(popupPositionProvider = AboveAnchor, properties = PopupProperties(focusable = false)) {
                AnimatedVisibility(
                    state,
                    enter = scaleIn(motion.enter(), 0.8f, TransformOrigin(0.5f, 1f)) + fadeIn(motion.enter()),
                    exit = scaleOut(motion.enter(), 0.8f, TransformOrigin(0.5f, 1f)) + fadeOut(motion.enter()),
                    label = "weave-tooltip",
                ) {
                    Box(
                        Modifier
                            .padding(bottom = Weave.space.space1)
                            .clip(Weave.shapes.indicator)
                            .background(Weave.colors.text)
                            .padding(horizontal = Weave.space.space2, vertical = Weave.space.space1),
                    ) {
                        WeaveText(text, style = Weave.type.caption, color = Weave.colors.background)
                    }
                }
            }
        }
    }
}

/** How long a tooltip stays: reading time, not motion. */
private const val TOOLTIP_MS = 1_500L

/** Centred above the anchor, or below it when there is no room above. */
internal object AboveAnchor : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - popupContentSize.height
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom)
    }
}

@Preview
@Composable
private fun WeaveTooltipPreview() {
    WeavePreview { WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") } }
}
