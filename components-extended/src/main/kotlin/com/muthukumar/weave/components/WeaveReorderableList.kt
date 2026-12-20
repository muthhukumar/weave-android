package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.setOutline
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveZ
import com.muthukumar.weave.animateWeaveItem
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveItemShape
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** How much of a row's lift makes its ground opaque before the platform shadow starts to grow. */
internal const val REORDER_LIFT_GROUND_SHARE = 0.4f

/** The ground turns opaque over the first share of lift, and the shadow fades over the remaining part. */
private fun reorderGroundAlpha(lift: Float): Float = (lift / REORDER_LIFT_GROUND_SHARE).coerceIn(0f, 1f)

private fun reorderShadowFraction(lift: Float): Float =
    ((lift - REORDER_LIFT_GROUND_SHARE) / (1f - REORDER_LIFT_GROUND_SHARE)).coerceIn(0f, 1f)

/** The lifted layer's shadow outline, made again only when the row's size changes, never every frame. */
private class ReorderLayerOutline {
    var width = -1f
    var height = -1f
    var outline: Outline? = null
}

/**
 * A lazy list whose rows can be dragged into a new order after a long press. The lifted row rises one tone,
 * scales to 1.02 and follows the finger; the other rows glide out of its way on the gentle spring, and on
 * release the lifted row settles exactly onto its slot while its scale, shadow and ground come down with the
 * settle. Each row also offers "Move up" and "Move down" to a screen reader.
 *
 * @param items the rows, in order.
 * @param key a stable id for a row.
 * @param onMove called with (from, to) indexes as the dragged row passes another; move the item in your list.
 * @param modifier applied to the list.
 * @param itemContent a row; `dragging` is true for the lifted one.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0", keywords = ["reorder", "drag", "sort", "move", "list"])
@WeaveChanged("0.5.0", "Scale, shadow and ground settle with the row instead of snapping off, and rows offer screen-reader move actions.")
@Composable
public fun <T : Any> WeaveReorderableList(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, dragging: Boolean) -> Unit,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var draggedKey by remember { mutableStateOf<Any?>(null) }
    // Only a lifted row records into and draws through this layer; a resting list allocates none.
    val draggedLayer = if (draggedKey != null) rememberGraphicsLayer() else null
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val dragOffset = remember { Animatable(0f) }
    val currentItems by rememberUpdatedState(items)
    val move by rememberUpdatedState(onMove)
    val lift = remember { Animatable(0f) }
    val liftPx = with(LocalDensity.current) { Weave.space.space3.toPx() }
    val shape = weaveItemShape()
    val layerOutline = remember(shape) { ReorderLayerOutline() }
    val elevation = Weave.style.elevation
    val liftedBorder = when (elevation) {
        WeaveElevation.Borders -> c.borderStrong
        WeaveElevation.Tonal -> c.border
        WeaveElevation.Shadows -> Color.Transparent
    }
    val liftedGround = c.surfaceOverlay
    fun settle() {
        val held = draggedKey
        if (held != null) haptics.gestureEnd()
        settleJob?.cancel()
        settleJob = scope.launch {
            coroutineScope {
                launch { dragOffset.animateTo(0f, motion.gentle()) }
                launch { lift.animateTo(0f, motion.gentle()) }
            }
            if (draggedKey == held) draggedKey = null
        }
    }
    LazyColumn(
        // The lifted row is recorded by its own drawWithContent and drawn from here, outside LazyColumn's
        // clip, so its scaled border, rounded corners and shadow are whole at every edge of the list.
        modifier
            .drawWithContent {
                drawContent()
                val key = draggedKey ?: return@drawWithContent
                val target = draggedLayer ?: return@drawWithContent
                val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return@drawWithContent
                val l = lift.value.coerceIn(0f, 1f)
                val width = target.size.width.toFloat()
                val height = target.size.height.toFloat()
                if (width <= 0f || height <= 0f) return@drawWithContent
                val itemSize = Size(width, height)
                target.topLeft = IntOffset(0, info.offset)
                target.pivotOffset = Offset(width / 2f, height / 2f)
                target.scaleX = 1f + (Weave.metrics.reorderLiftScale - 1f) * l
                target.scaleY = target.scaleX
                target.translationY = dragOffset.value
                target.shadowElevation = liftPx * reorderShadowFraction(l)
                target.clip = false
                if (layerOutline.width != width || layerOutline.height != height) {
                    layerOutline.outline = shape.createOutline(itemSize, layoutDirection, this)
                    layerOutline.width = width
                    layerOutline.height = height
                }
                layerOutline.outline?.let { target.setOutline(it) }
                drawLayer(target)
            }
            // The gesture is read before the list's own scrolling (Initial pass): after the long press the
            // lifted row owns the finger, and scrolling is off until it is dropped.
            .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val moved = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val ch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed || (ch.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                }
                if (moved != null) return@awaitEachGesture
                val start = listState.layoutInfo.visibleItemsInfo.firstOrNull { down.position.y.toInt() in it.offset..(it.offset + it.size) }
                    ?: return@awaitEachGesture
                settleJob?.cancel()
                settleJob = null
                scope.launch(start = CoroutineStart.UNDISPATCHED) { dragOffset.snapTo(0f) }
                draggedKey = start.key
                scope.launch { lift.animateTo(1f, motion.snappy()) }
                haptics.longPress()
                var last = down.position
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val ch = e.changes.firstOrNull { it.id == down.id }
                    e.changes.forEach { it.consume() }
                    if (ch == null || !ch.pressed) break
                    val next = dragOffset.value + (ch.position.y - last.y)
                    last = ch.position
                    scope.launch(start = CoroutineStart.UNDISPATCHED) { dragOffset.snapTo(next) }
                    val info = listState.layoutInfo.visibleItemsInfo
                    val dragged = info.firstOrNull { it.key == draggedKey } ?: continue
                    val center = dragged.offset + next + dragged.size / 2
                    val target = info.firstOrNull { it.key != draggedKey && center.toInt() in it.offset..(it.offset + it.size) } ?: continue
                    val from = currentItems.indexOfFirst { key(it) == draggedKey }
                    val to = currentItems.indexOfFirst { key(it) == target.key }
                    if (from >= 0 && to >= 0) {
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            dragOffset.snapTo(next + (dragged.offset - target.offset))
                        }
                        haptics.tick()
                        move(from, to)
                    }
                }
                settle()
            }
        },
        state = listState,
        userScrollEnabled = draggedKey == null,
    ) {
        itemsIndexed(items, key = { _, item -> key(item) }) { index, item ->
            val itemKey = key(item)
            val dragging = itemKey == draggedKey
            val layer = if (dragging) WeaveZ.dragging else WeaveZ.content
            val moves = buildList {
                if (index > 0) add(WeaveA11yAction("Move up") { haptics.tick(); move(index, index - 1) })
                if (index < items.lastIndex) add(WeaveA11yAction("Move down") { haptics.tick(); move(index, index + 1) })
            }
            Box(
                Modifier
                    .zIndex(layer)
                    // Keeps the item's own semantics and touch bounds on the lifted row. Translation is a
                    // placement, not a drawn layer, so the content recorded for the lifted layer stays at 1x and
                    // the list draws it with the scale, translation and shadow exactly once.
                    .offset {
                        val active = draggedKey == itemKey
                        IntOffset(0, if (active) dragOffset.value.roundToInt() else 0)
                    }
                    .then(
                        if (dragging) {
                            Modifier.drawWithContent {
                                val target = draggedLayer
                                if (draggedKey == itemKey && target != null) {
                                    target.record { this@drawWithContent.drawContent() }
                                } else {
                                    drawContent()
                                }
                            }
                        } else {
                            Modifier
                        },
                    )
                    .semantics(mergeDescendants = true) {}
                    .weaveA11yActions(moves)
                    .then(if (dragging) Modifier else Modifier.animateWeaveItem(this, motion)),
            ) {
                // The ground turns opaque first; the shadow fades before the ground starts to fade on the way back.
                Box(
                    Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val outline = shape.createOutline(size, layoutDirection, this)
                            val edge = Stroke(1f)
                            onDrawBehind {
                                val l = if (dragging) lift.value.coerceIn(0f, 1f) else 0f
                                val ground = reorderGroundAlpha(l)
                                if (ground > 0f) {
                                    drawOutline(outline, liftedGround.copy(alpha = liftedGround.alpha * ground))
                                    if (liftedBorder.alpha > 0f) {
                                        drawOutline(outline, liftedBorder.copy(alpha = liftedBorder.alpha * ground), style = edge)
                                    }
                                }
                            }
                        },
                )
                WeaveSurface(
                    Modifier.fillMaxWidth(),
                    shape = shape,
                    ground = Color.Transparent,
                    contentColor = c.text,
                ) { itemContent(item, dragging) }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveReorderableListPreview() {
    WeavePreview { WeaveReorderableList(listOf("One", "Two"), key = { it }, onMove = { _, _ -> }) { item, _ -> WeaveListRow(item) } }
}
