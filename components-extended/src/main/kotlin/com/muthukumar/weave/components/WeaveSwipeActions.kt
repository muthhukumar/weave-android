package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.LocalGroupPosition
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** An action revealed by swiping a [WeaveSwipeActions] row. */
@Immutable
public data class WeaveSwipeAction(
    val icon: ImageVector,
    val label: String,
    val tone: WeaveTone = WeaveTone.Danger,
    val onTrigger: () -> Unit,
)

/**
 * A row that reveals an action when swiped: crossing the threshold blends the action's colour in with a
 * haptic tick; letting go past it slides the row off and triggers the action (remove the item in
 * [WeaveSwipeAction.onTrigger] and the list closes the gap). Letting go before it springs the row back.
 *
 * @param modifier applied to the row.
 * @param startAction revealed by swiping towards the end (e.g. archive).
 * @param endAction revealed by swiping towards the start (e.g. delete).
 * @param content the row.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveSwipeActions(
    modifier: Modifier = Modifier,
    startAction: WeaveSwipeAction? = null,
    endAction: WeaveSwipeAction? = null,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var width by remember { mutableFloatStateOf(1f) }
    var armed by remember { mutableStateOf(false) }
    // 0 → 1 as the row crosses the threshold: the colours and icon blend instead of switching.
    val armedness = remember { Animatable(0f) }
    LaunchedEffect(armed) { armedness.animateTo(if (armed) 1f else 0f, motion.snappy()) }
    val threshold = width * Weave.metrics.swipeThreshold
    val startColors = startAction?.tone?.colors()
    val endColors = endAction?.tone?.colors()
    val iconSize = with(LocalDensity.current) { Weave.size.iconMd.toPx() }
    val gutter = with(LocalDensity.current) { Weave.space.space5.toPx() }
    val startPainter = startAction?.icon?.let { androidx.compose.ui.graphics.vector.rememberVectorPainter(it) }
    val endPainter = endAction?.icon?.let { androidx.compose.ui.graphics.vector.rememberVectorPainter(it) }
    // The row slides over its own ground: the group's surface inside a WeaveGroup, the background elsewhere.
    val ground = if (LocalGroupPosition.current != null) Weave.colors.surface else Weave.colors.background
    Box(
        modifier
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { width = it.width.toFloat() }
            .drawBehind {
                val x = offset.value
                val colors = (if (x > 0) startColors else endColors) ?: return@drawBehind
                val painter = (if (x > 0) startPainter else endPainter) ?: return@drawBehind
                val a = armedness.value
                drawRect(lerp(colors.ground, colors.content, a))
                val s = iconSize * (1f + Weave.metrics.swipeIconGrowth * a)
                val left = if (x > 0) gutter else size.width - gutter - s
                translate(left, (size.height - s) / 2) {
                    with(painter) { draw(androidx.compose.ui.geometry.Size(s, s), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(lerp(colors.content, colors.ground, a))) }
                }
            },
    ) {
        WeaveSurface(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    rememberDraggableState { delta ->
                        val next = offset.value + delta
                        val allowed = (next > 0 && startAction != null) || (next < 0 && endAction != null)
                        // At once, not queued: a step running after the finger lifts would cancel the slide and leave the row hanging.
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(if (allowed) next else 0f) }
                        val nowArmed = abs(next) >= threshold && allowed
                        if (nowArmed != armed) { armed = nowArmed; haptics.threshold() }
                    },
                    Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val x = offset.value
                        if (abs(x) >= threshold) {
                            // Off the edge the way it was going, then the action (which usually removes the row).
                            haptics.confirm()
                            offset.animateTo(sign(x) * width, motion.snappy(), initialVelocity = velocity)
                            (if (sign(x) > 0) startAction else endAction)?.onTrigger?.invoke()
                            // Still here after the list had time to remove it: glide back. Disarmed only after the fade, or the
                            // effect above would animate the same value, cancel this and leave the row off screen.
                            armedness.animateTo(0f, motion.enter())
                            armed = false
                            offset.animateTo(0f, motion.gentle())
                        } else {
                            armed = false
                            offset.animateTo(0f, motion.snappy(), initialVelocity = velocity)
                        }
                    },
                ),
            ground = ground,
        ) { content() }
    }
}

@Preview
@Composable
private fun WeaveSwipeActionsPreview() {
    WeavePreview { WeaveSwipeActions(endAction = WeaveSwipeAction(Weave.icons.delete, "Delete") {}) { WeaveListRow("Swipe me") } }
}
