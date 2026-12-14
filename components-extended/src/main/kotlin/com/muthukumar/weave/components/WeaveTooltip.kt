package com.muthukumar.weave.components

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePopup
import com.muthukumar.weave.WeavePopupPanel
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.WeavePreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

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
    val haptics = Weave.haptics
    LaunchedEffect(state.targetState) {
        if (state.targetState) {
            delay(Weave.timing.tooltipHold)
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
                    haptics.longPress()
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
        WeavePopup(
            expanded = state.targetState,
            // A tooltip never takes the press it explains: no focus, no outside dismissal.
            onDismissRequest = {},
            position = WeavePopupPosition.Above,
            alignment = Alignment.CenterHorizontally,
            focusable = false,
        ) { transition ->
            // Grows up out of the bottom edge, which points at the anchor.
            WeavePopupPanel(
                transition,
                shape = Weave.shapes.indicator,
                ground = Weave.colors.text,
                contentColor = Weave.colors.background,
                lift = WeaveLift.None,
                margin = PaddingValues(bottom = Weave.space.space1),
                contentPadding = PaddingValues(horizontal = Weave.space.space2, vertical = Weave.space.space1),
            ) {
                WeaveText(text, style = Weave.type.caption)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveTooltipPreview() {
    WeavePreview { WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") } }
}
