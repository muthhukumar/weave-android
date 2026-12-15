package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.launch

/** The test tag of the round tile around the success check. */
internal const val WEAVE_SUCCESS_TILE_TAG = "weave-success-tile"

/**
 * A completed task or finished flow: a check in a raised tile, a heading, a line of confirmation and optional
 * actions ("Task created" · "View task").
 *
 * The layout is the shared state-view anatomy: a centred column capped at `Weave.size.contentMaxWidth` with
 * `space8` padding, a 64dp round `surfaceRaised` tile with the check in `successText`, a heading title, a
 * `callout` message, the primary action above the secondary one. Given a tall container (for example
 * `Modifier.fillMaxSize()`) it is centred vertically. It does not scroll itself: put it in a scrollable container
 * or a lazy item when the window is short.
 *
 * The check draws itself once when the view first appears, in `gentle()`. With [celebrate] true a one-shot ring
 * burst expands from the tile without being clipped and without taking any layout room; with [celebrate] false the
 * check still draws, but there is no burst. Reduce motion shows the whole check at once and no burst, and still
 * plays the `confirm()` haptic. The haptic is played once on the first composition; coming back after a rotation,
 * from a covered screen or after scrolling out of and back into a lazy list (the "seen" flag is saved) shows the
 * settled check with no second draw, burst or haptic. A blank message is ignored and actions appear only when both
 * their text is not blank and their callback is given.
 *
 * @param title what finished, in a few words; it is the heading of the state.
 * @param modifier applied to the outer layout.
 * @param message one sentence of confirmation; a blank message is ignored.
 * @param actionText the primary action's label, shown with [onAction].
 * @param onAction called when the primary action is tapped.
 * @param secondaryText the secondary action's label, shown with [onSecondary].
 * @param onSecondary called when the secondary action is tapped.
 * @param celebrate true plays the one-shot ring burst around the tile on first appearance; false draws the check
 *   without a burst. The check still draws in under normal motion when false.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.2.0", keywords = ["success", "done", "complete", "confirmation", "celebration"])
@Composable
public fun WeaveSuccessState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: (() -> Unit)? = null,
    celebrate: Boolean = true,
) {
    val space = Weave.space
    val motion = Weave.motion
    val haptics = Weave.haptics
    var appeared by rememberSaveable { mutableStateOf(false) }
    // Captured once: later recompositions (including the one that saves "appeared") must not restart or skip the
    // first appearance's draw and burst.
    val fresh = remember { !appeared }
    val burstOn = remember { fresh && celebrate && !motion.reduced }
    val check = remember { Animatable(if (fresh && !motion.reduced) 0f else 1f) }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!fresh) return@LaunchedEffect
        appeared = true
        haptics.confirm()
        if (!motion.reduced) {
            launch { check.animateTo(1f, motion.gentle()) }
            if (burstOn) launch { burst.animateTo(1f, motion.gentle()) }
        }
    }
    val action = if (actionText != null && onAction != null && actionText.isNotBlank()) actionText to onAction else null
    val secondary = if (secondaryText != null && onSecondary != null && secondaryText.isNotBlank()) secondaryText to onSecondary else null
    WeaveStateLayout(
        modifier = modifier,
        title = title,
        leading = {
            SuccessTile(check = { check.value }, burst = { burst.value }, burstOn = burstOn)
        },
        message = message,
        primaryAction = {
            WeaveVisible(action) { (text, click) ->
                WeaveStateButton(text, click, Modifier.padding(top = space.space2), kind = WeaveButtonKind.Primary)
            }
        },
        secondaryAction = {
            WeaveVisible(secondary) { (text, click) ->
                WeaveStateButton(text, click, kind = WeaveButtonKind.Text)
            }
        },
    )
}

/** The raised tile, the trimmed check and the one-shot burst drawn outwards from behind the tile. */
@Composable
private fun SuccessTile(check: () -> Float, burst: () -> Float, burstOn: Boolean) {
    val tile = weaveStateTileSize()
    val ringColor = Weave.colors.success
    val ringWidth = Weave.stroke.emphasis
    val reach = Weave.space.space4
    Box(
        Modifier
            .size(tile)
            .testTag(WEAVE_SUCCESS_TILE_TAG)
            .drawWithCache {
                val radius = size.minDimension / 2f
                val reachPx = reach.toPx()
                val widthPx = ringWidth.toPx()
                onDrawBehind {
                    if (!burstOn) return@onDrawBehind
                    val p = burst().coerceIn(0f, 1f)
                    if (p > 0f && p < 1f) {
                        drawCircle(
                            color = ringColor.copy(alpha = ringColor.alpha * (1f - p)),
                            radius = radius + reachPx * p,
                            style = Stroke(widthPx),
                        )
                    }
                }
            },
    ) {
        WeaveSurface(
            Modifier.matchParentSize(),
            shape = Weave.shapes.round,
            ground = Weave.colors.surfaceRaised,
            contentAlignment = Alignment.Center,
        ) {
            SuccessCheck(check, Modifier.size(Weave.size.iconXl))
        }
    }
}

/** The check drawn along its two arms as [progress] goes 0 to 1, with no allocation in the draw phase. */
@Composable
private fun SuccessCheck(progress: () -> Float, modifier: Modifier) {
    val ink = Weave.colors.successText
    val strokeWidth = Weave.stroke.emphasis
    val startInset = Weave.space.space2
    val midInset = Weave.space.space3
    Box(
        modifier.drawWithCache {
            val width = size.width
            val height = size.height
            val start = Offset(startInset.toPx(), height * 0.5f)
            val mid = Offset(midInset.toPx(), height - startInset.toPx())
            val end = Offset(width - startInset.toPx(), startInset.toPx())
            val firstLength = (mid - start).getDistance()
            val secondLength = (end - mid).getDistance()
            val total = firstLength + secondLength
            val strokePx = strokeWidth.toPx()
            onDrawBehind {
                val fraction = progress().coerceIn(0f, 1f)
                if (fraction <= 0f || total <= 0f) return@onDrawBehind
                val drawn = total * fraction
                if (drawn <= firstLength) {
                    val t = if (firstLength > 0f) drawn / firstLength else 1f
                    drawLine(
                        color = ink,
                        start = start,
                        end = Offset(start.x + (mid.x - start.x) * t, start.y + (mid.y - start.y) * t),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawLine(ink, start, mid, strokeWidth = strokePx, cap = StrokeCap.Round)
                    val t = if (secondLength > 0f) (drawn - firstLength) / secondLength else 1f
                    drawLine(
                        color = ink,
                        start = mid,
                        end = Offset(mid.x + (end.x - mid.x) * t, mid.y + (end.y - mid.y) * t),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }
        },
    )
}

@Preview
@Composable
private fun WeaveSuccessStatePreview() {
    WeavePreview {
        WeaveSuccessState(
            "Task created",
            message = "It's now in your Today list.",
            actionText = "View task",
            onAction = {},
            secondaryText = "Add another",
            onSecondary = {},
        )
    }
}

@Preview
@Composable
private fun WeaveSuccessStateQuietPreview() {
    WeavePreview { WeaveSuccessState("Backup finished", message = "Everything is saved.", celebrate = false) }
}
