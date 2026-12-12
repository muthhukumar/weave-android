package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.zIndex
import com.muthukumar.weave.LocalGroupPosition
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveItem
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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
    val threshold = width * 0.35f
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
                val s = iconSize * (1f + 0.2f * a)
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

/**
 * A lazy list whose rows can be dragged into a new order after a long press. The lifted row follows the
 * finger; the others glide out of its way.
 *
 * @param items the rows, in order.
 * @param key a stable id for a row.
 * @param onMove called with (from, to) indexes as the dragged row passes another; move the item in your list.
 * @param modifier applied to the list.
 * @param itemContent a row; `dragging` is true for the lifted one.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun <T : Any> WeaveReorderableList(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, dragging: Boolean) -> Unit,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    val listState = rememberLazyListState()
    var draggedKey by remember { mutableStateOf<Any?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val currentItems by rememberUpdatedState(items)
    val move by rememberUpdatedState(onMove)
    val lift = remember { Animatable(0f) }
    LaunchedEffect(draggedKey != null) { lift.animateTo(if (draggedKey != null) 1f else 0f, motion.snappy()) }
    val liftPx = with(LocalDensity.current) { Weave.space.space2.toPx() }
    val shape = Weave.shapes.control
    fun drop() {
        if (draggedKey != null) haptics.gestureEnd()
        draggedKey = null
        dragOffset = 0f
    }
    LazyColumn(
        // The gesture is read before the list's own scrolling (Initial pass): after the long press the
        // lifted row owns the finger, and scrolling is off until it is dropped.
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val moved = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                }
                if (moved != null) return@awaitEachGesture
                val start = listState.layoutInfo.visibleItemsInfo.firstOrNull { down.position.y.toInt() in it.offset..(it.offset + it.size) }
                    ?: return@awaitEachGesture
                draggedKey = start.key
                dragOffset = 0f
                haptics.longPress()
                var last = down.position
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val c = e.changes.firstOrNull { it.id == down.id }
                    e.changes.forEach { it.consume() }
                    if (c == null || !c.pressed) break
                    dragOffset += c.position.y - last.y
                    last = c.position
                    val info = listState.layoutInfo.visibleItemsInfo
                    val dragged = info.firstOrNull { it.key == draggedKey } ?: continue
                    val center = dragged.offset + dragOffset + dragged.size / 2
                    val target = info.firstOrNull { it.key != draggedKey && center.toInt() in it.offset..(it.offset + it.size) } ?: continue
                    val from = currentItems.indexOfFirst { key(it) == draggedKey }
                    val to = currentItems.indexOfFirst { key(it) == target.key }
                    if (from >= 0 && to >= 0) {
                        dragOffset += (dragged.offset - target.offset).toFloat()
                        haptics.tick()
                        move(from, to)
                    }
                }
                drop()
            }
        },
        state = listState,
        userScrollEnabled = draggedKey == null,
    ) {
        itemsIndexed(items, key = { _, item -> key(item) }) { _, item ->
            val dragging = key(item) == draggedKey
            val layer = if (dragging) 1f else 0f // drawing order only, nothing visible changes
            Box(
                Modifier
                    .zIndex(layer)
                    .graphicsLayer {
                        translationY = if (dragging) dragOffset else 0f
                        val l = if (dragging) lift.value else 0f
                        scaleX = 1f + 0.02f * l
                        scaleY = 1f + 0.02f * l
                        shadowElevation = liftPx * l
                        this.shape = shape
                    }
                    // The lifted row follows the finger exactly; only the others glide.
                    .then(if (dragging) Modifier else Modifier.animateWeaveItem(this, motion)),
            ) { itemContent(item, dragging) }
        }
    }
}

@Preview
@Composable
private fun WeaveReorderableListPreview() {
    WeavePreview { WeaveReorderableList(listOf("One", "Two"), key = { it }, onMove = { _, _ -> }) { item, _ -> WeaveListRow(item) } }
}

/**
 * Pull down at the top of [content] to refresh: a spinner follows the pull, and letting go past the
 * threshold calls [onRefresh] and keeps it spinning while [refreshing].
 *
 * @param refreshing true while the refresh runs.
 * @param onRefresh called when the user pulls past the threshold.
 * @param modifier applied to the container.
 * @param content the scrolling content (a lazy list or a vertically scrolling column).
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeavePullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    val threshold = with(LocalDensity.current) { (Weave.space.space18).toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val refresh by rememberUpdatedState(onRefresh)
    val isRefreshing by rememberUpdatedState(refreshing)
    LaunchedEffect(refreshing) {
        val target = if (refreshing) threshold else 0f
        animate(pull, target, animationSpec = motion.gentle()) { v, _ -> pull = v }
    }
    val connection = remember(threshold) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && pull > 0f && source == NestedScrollSource.UserInput) {
                    val before = pull
                    pull = (pull + available.y).coerceAtLeast(0f)
                    return Offset(0f, pull - before)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0 && source == NestedScrollSource.UserInput) {
                    val before = pull
                    pull = (pull + available.y * 0.5f).coerceAtMost(threshold * 1.5f)
                    if (before < threshold && pull >= threshold) haptics.threshold()
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull <= 0f) return Velocity.Zero
                if (pull >= threshold) {
                    refresh()
                    withFrameNanos { } // let the app start refreshing; if it does not, the spinner goes away
                    animate(pull, if (isRefreshing) threshold else 0f, animationSpec = motion.gentle()) { v, _ -> pull = v }
                } else {
                    animate(pull, 0f, animationSpec = motion.gentle()) { v, _ -> pull = v }
                }
                return available
            }
        }
    }
    Box(modifier.nestedScroll(connection).clipToBounds()) {
        Box(Modifier.graphicsLayer { translationY = pull }) { content() }
        WeaveSpinner(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = Weave.space.space4)
                .graphicsLayer {
                    translationY = pull - size.height * 2
                    alpha = (pull / threshold).coerceIn(0f, 1f)
                    rotationZ = pull
                },
        )
    }
}

@Preview
@Composable
private fun WeavePullToRefreshPreview() {
    WeavePreview { WeavePullToRefresh(refreshing = false, onRefresh = {}) { WeaveText("Pull me") } }
}
