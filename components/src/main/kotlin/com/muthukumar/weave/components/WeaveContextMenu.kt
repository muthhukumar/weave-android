package com.muthukumar.weave.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.positionOnScreen
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveHaptics
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.weaveA11yActions
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Opens a menu at the press: a long press with a finger, or a right click with a pointer. It changes nothing about
 * ordinary taps, which still reach the element, and a finger that moves (a scroll) cancels the press instead of
 * opening it. A second long press elsewhere moves the open menu there.
 *
 * A screen reader gets the same menu as a custom action named [label], opened at the element (never at the corner
 * of the window). If the element already has a long press of its own, a finger's long press runs both: give it one or
 * the other. A right click belongs to the menu.
 *
 * The menu is part of this call site, so near a window edge it stays inside, and in a right-to-left layout it opens
 * from the same physical point (a pointer position never mirrors). When the element leaves its list while the menu
 * is open, the menu goes with it.
 *
 * @param enabled false leaves the element alone.
 * @param label the name of the screen reader action.
 * @param content the menu's rows; [dismiss] closes the menu.
 */
@Composable
public fun Modifier.weaveContextMenu(
    enabled: Boolean = true,
    label: String = "More options",
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
): Modifier {
    val state = remember { ContextMenuState() }
    val haptics = Weave.haptics
    // A row that leaves the list takes its menu with it; the registry is told so a later menu does not close a gone one.
    DisposableEffect(state) { onDispose { state.release() } }
    val action = remember(label, state) { WeaveA11yAction(label) { state.openAtAnchor() } }
    // In a window of its own, which takes no place here: a menu beside the element would be one more child for its parent,
    // and a spaced column would jump by a gap as it opens.
    WeaveOverlayWindow(state.visible, { state.dismiss() }, behindStatusBar = Weave.colors.background) {
        var origin by remember { mutableStateOf<Offset?>(null) }
        Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionOnScreen() }) {
            origin?.let { corner ->
                WeaveMenu(
                    expanded = state.visible,
                    onDismiss = { state.dismiss() },
                    position = WeavePopupPosition.AtOffset((state.point - corner).round()),
                ) {
                    content { state.dismiss() }
                }
            }
        }
    }
    return this
        .onGloballyPositioned { state.anchor = it.positionOnScreen() }
        .then(if (enabled) Modifier.weaveA11yActions(listOf(action)) else Modifier)
        .contextMenuGestures(
            enabled = enabled,
            onLongPress = { state.open(it) },
            onSecondary = { state.open(it) },
            haptics = haptics,
            anchor = { state.anchor },
        )
}

/** Where the context menu is: open at [point], for an element at [anchor], both on the screen. */
@Stable
private class ContextMenuState {
    var visible by mutableStateOf(false)
    var point by mutableStateOf(Offset.Zero)
    var anchor = Offset.Zero

    fun open(at: Offset) {
        point = anchor + at
        visible = true
        ContextMenuHost.request(this)
    }

    fun openAtAnchor() {
        point = anchor
        visible = true
        ContextMenuHost.request(this)
    }

    fun dismiss() {
        visible = false
    }

    fun release() {
        dismiss()
        ContextMenuHost.release(this)
    }
}

/** One context menu on screen at a time: opening one closes the others, so a second press moves the menu. */
private object ContextMenuHost {
    private val open = mutableSetOf<ContextMenuState>()

    fun request(state: ContextMenuState) {
        open.toList().forEach { if (it !== state) it.dismiss() }
        open += state
    }

    fun release(state: ContextMenuState) {
        open -= state
    }
}

/** Takes the long press or the secondary click in the Initial pass, so a row's own tap can never also fire. */
private fun Modifier.contextMenuGestures(
    enabled: Boolean,
    onLongPress: (Offset) -> Unit,
    onSecondary: (Offset) -> Unit,
    haptics: WeaveHaptics,
    anchor: () -> Offset,
): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val buttons = currentEvent.buttons
        // A touch has no button bits: it is always the primary press.
        val touch = down.type == PointerType.Touch
        if (!touch && buttons.isSecondaryPressed) {
            down.consume()
            onSecondary(down.position)
            var pressed = true
            while (pressed) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                pressed = event.changes.any { it.pressed }
            }
            return@awaitEachGesture
        }
        if (!touch && !buttons.isPrimaryPressed) return@awaitEachGesture
        // A hold that does not move is a long press; a finger that moves is a scroll and keeps its gesture. A list
        // scrolls the row under the finger too, so the element's own place is watched as well as the finger's.
        val start = anchor()
        val longPressed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                if (!change.pressed) return@withTimeoutOrNull false
                // All the way since the press, not the last step: a slow drag has only short steps.
                val element = anchor() - start
                val finger = element + change.position - down.position
                if (maxOf(element.getDistance(), finger.getDistance()) > viewConfiguration.touchSlop) return@withTimeoutOrNull false
            }
            false
        } == null
        if (!longPressed) return@awaitEachGesture
        haptics.longPress()
        onLongPress(down.position)
        // The release belongs to the menu: consume it so the element's own tap never fires.
        var pressed = true
        while (pressed) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
            pressed = event.changes.any { it.pressed }
        }
    }
}

private fun Offset.round(): IntOffset = IntOffset(x.roundToInt(), y.roundToInt())
