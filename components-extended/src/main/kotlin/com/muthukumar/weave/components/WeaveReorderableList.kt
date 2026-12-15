package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.zIndex
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveZ
import com.muthukumar.weave.animateWeaveItem
import kotlinx.coroutines.withTimeoutOrNull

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
            val layer = if (dragging) WeaveZ.dragging else WeaveZ.content // drawing order only, nothing visible changes
            Box(
                Modifier
                    .zIndex(layer)
                    .graphicsLayer {
                        translationY = if (dragging) dragOffset else 0f
                        val l = if (dragging) lift.value else 0f
                        scaleX = 1f + (Weave.metrics.reorderLiftScale - 1f) * l
                        scaleY = 1f + (Weave.metrics.reorderLiftScale - 1f) * l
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
