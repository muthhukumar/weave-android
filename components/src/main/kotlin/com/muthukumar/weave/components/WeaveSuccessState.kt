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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithCache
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
 * The layout is the shared state-view anatomy: a column centred horizontally, capped at `Weave.size.contentMaxWidth` with
 * `space8` padding, one 56dp `surfaceRaised` tile with `container` corners and a 24dp check drawn from the
 * theme's check icon at [Weave.stroke.tick], the same path and trim as [WeaveCheckbox], a heading title, a
 * `callout` message, and the actions below it. Given a tall container (for example `Modifier.fillMaxSize()`)
 * it sits at about 40% of the free height. It does not scroll itself: put it in a scrollable container or a lazy
 * item when the window is short.
 *
 * On first appearance the tile's fill scales from 0.8 on `bouncy`, the check draws on `enter`, and the title and
 * message fade in from nothing while rising 8dp on `snappy`; all of it starts together and plays once in about
 * 500 ms. The title and message are in the accessibility tree from the first frame, so a screen reader hears them
 * at once. With [celebrate] true a one-shot ring burst expands from the tile without being clipped and without
 * taking any layout room; with [celebrate] false the check still draws, but there is no burst. Reduce motion shows
 * the whole check at once and no burst, and still plays the `confirm()` haptic. The haptic is played once on the
 * first composition; coming back after a rotation, from a covered screen or after scrolling out of and back into a
 * lazy list (the "seen" flag is saved)
 * shows the settled check with no second draw, burst or haptic. A blank message is ignored and actions appear only
 * when both their text is not blank and their callback is given.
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
    val animated = fresh && !motion.reduced
    val burstOn = remember { fresh && celebrate && !motion.reduced }
    val tileScale = remember { Animatable(if (animated) 0.8f else 1f) }
    val check = remember { Animatable(if (animated) 0f else 1f) }
    val rise = remember { Animatable(if (animated) 0f else 1f) }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (!fresh) return@LaunchedEffect
        appeared = true
        haptics.confirm()
        if (animated) {
            launch { tileScale.animateTo(1f, motion.bouncy()) }
            if (burstOn) launch { burst.animateTo(1f, motion.gentle()) }
            launch { check.animateTo(1f, motion.enter<Float>()) }
            launch { rise.animateTo(1f, motion.snappy<Float>()) }
        }
    }
    val action = if (actionText != null && onAction != null && actionText.isNotBlank()) actionText to onAction else null
    val secondary = if (secondaryText != null && onSecondary != null && secondaryText.isNotBlank()) secondaryText to onSecondary else null
    WeaveStateLayout(
        modifier = modifier,
        title = title,
        leading = {
            SuccessTile(
                check = { check.value },
                tileScale = { tileScale.value },
                burst = { burst.value },
                burstOn = burstOn,
            )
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
        textReveal = { rise.value },
    )
}

/** The raised tile, the trimmed check and the one-shot burst drawn outwards from behind the tile. */
@Composable
private fun SuccessTile(check: () -> Float, tileScale: () -> Float, burst: () -> Float, burstOn: Boolean) {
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
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    val scale = tileScale().coerceIn(0.8f, 1.1f)
                    scaleX = scale
                    scaleY = scale
                },
            shape = Weave.shapes.container,
            ground = Weave.colors.surfaceRaised,
            contentAlignment = Alignment.Center,
        ) {
            WeaveCheckMark(check, Modifier.size(Weave.size.iconMd))
        }
    }
}

/** The check drawn along its icon path with the shared checkbox trim and the tick stroke, read while drawing. */
@Composable
private fun WeaveCheckMark(progress: () -> Float, modifier: Modifier) {
    val icon = Weave.icons.check
    val mark = remember(icon) { CheckPath(icon) }
    val ink = Weave.colors.successText
    val strokeWidth = Weave.stroke.tick
    Box(
        modifier.drawWithCache {
            onDrawBehind {
                drawWeaveCheckMark(mark, icon, progress().coerceIn(0f, 1f), ink, strokeWidth)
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
