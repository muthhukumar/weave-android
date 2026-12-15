package com.muthukumar.weave.components

import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveA11yActions

/**
 * Pull down at the top of [content] to refresh: a spinner follows the pull, and letting go past
 * the threshold calls [onRefresh] and keeps it spinning while [refreshing] is true, however the
 * app got there. Pulling again while it refreshes does not call [onRefresh] again, and if the app
 * never answers, the spinner goes away rather than staying up. Pushing back up before letting go
 * cancels the pull.
 *
 * Accessibility: TalkBack offers a custom action named [refreshLabel] (it does nothing while a
 * refresh runs), and "Refreshing" is announced once when a refresh starts. The spinner itself is
 * hidden from accessibility so it is not announced a second time.
 *
 * @param refreshing true while the refresh runs.
 * @param onRefresh called when the user pulls past the threshold and no refresh is running.
 * @param modifier applied to the container.
 * @param refreshLabel name of the TalkBack custom action that refreshes without a pull.
 * @param content the scrolling content (a lazy list or a vertically scrolling column).
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0", keywords = ["pull to refresh", "refresh list", "reload", "overscroll"])
@Composable
public fun WeavePullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    refreshLabel: String = "Refresh",
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    val threshold = with(LocalDensity.current) { (Weave.space.space18).toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val refresh by rememberUpdatedState(onRefresh)
    val isRefreshing by rememberUpdatedState(refreshing)
    // Counts the moves of the finger. A glide that began before the latest one has lost the list to the finger.
    val moves = remember { object { var count = 0 } }
    suspend fun glideTo(target: Float) {
        val began = moves.count
        animate(pull, target, animationSpec = motion.gentle()) { v, _ -> if (moves.count == began) pull = v }
    }
    LaunchedEffect(refreshing) { glideTo(if (refreshing) threshold else 0f) }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && pull > 0f && source == NestedScrollSource.UserInput) {
                    val before = pull
                    moves.count++
                    pull = (pull + available.y).coerceAtLeast(0f)
                    return Offset(0f, pull - before)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0 && source == NestedScrollSource.UserInput) {
                    val before = pull
                    moves.count++
                    pull = (pull + available.y * Weave.metrics.pullResistance).coerceAtMost(threshold * Weave.metrics.pullMaxOvershoot)
                    if (before < threshold && pull >= threshold) haptics.threshold()
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull <= 0f) return Velocity.Zero
                if (pull >= threshold) {
                    if (!isRefreshing) {
                        refresh()
                        // Let the app start refreshing: it may answer after a round-trip rather than in this
                        // frame, and the spinner holds at the threshold meanwhile instead of bouncing down
                        // and back up. If it never answers within the pause, the spinner goes away.
                        // Frame timestamps, not a timer: the wait ends on the same clock as the pull.
                        // A finger that is back on the list ends the wait too: it decides from here.
                        val began = moves.count
                        var startNanos = 0L
                        var waited = false
                        while (!isRefreshing && moves.count == began) {
                            val now = withFrameNanos { it }
                            if (!waited) { startNanos = now; waited = true }
                            if (now - startNanos >= Weave.timing.searchDebounce * 1_000_000L) break
                        }
                        if (moves.count != began) return available
                    }
                    glideTo(if (isRefreshing) threshold else 0f)
                } else {
                    glideTo(0f)
                }
                return available
            }
        }
    }
    Box(
        modifier
            .nestedScroll(connection)
            .clipToBounds()
            .weaveA11yActions(listOf(WeaveA11yAction(refreshLabel) { if (!refreshing) onRefresh() })),
    ) {
        Box(Modifier.graphicsLayer { translationY = pull }) { content() }
        // The spinner's own node is cleared away: while the list refreshes this box says "Refreshing" once, and at
        // rest it is hidden. A box without a size would never be offered to a screen reader.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = Weave.space.space4)
                .graphicsLayer {
                    translationY = pull - size.height * 2
                    alpha = (pull / threshold).coerceIn(0f, 1f)
                    rotationZ = pull
                }
                .clearAndSetSemantics {
                    if (refreshing) {
                        text = AnnotatedString("Refreshing")
                        liveRegion = LiveRegionMode.Polite
                    } else {
                        hideFromAccessibility()
                    }
                },
        ) {
            Box(Modifier.semantics(mergeDescendants = true) { hideFromAccessibility() }) { WeaveSpinner() }
        }
    }
}

@Preview
@Composable
private fun WeavePullToRefreshPreview() {
    WeavePreview { WeavePullToRefresh(refreshing = false, onRefresh = {}) { WeaveText("Pull me") } }
}

@Preview
@Composable
private fun WeavePullToRefreshRefreshingPreview() {
    WeavePreview { WeavePullToRefresh(refreshing = true, onRefresh = {}) { WeaveText("Pull me") } }
}
