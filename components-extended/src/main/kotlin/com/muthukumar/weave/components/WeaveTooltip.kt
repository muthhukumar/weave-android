package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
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
        val density = LocalDensity.current
        if (!state.isIdle || state.targetState) {
            Popup(popupPositionProvider = AboveAnchor, properties = PopupProperties(focusable = false)) {
              CompositionLocalProvider(LocalDensity provides density) {
                // Grows up out of the bottom edge, which points at the anchor.
                val (enter, exit) = motion.popover(TransformOrigin(0.5f, 1f))
                AnimatedVisibility(
                    state,
                    enter = enter,
                    exit = exit,
                    label = "weave-tooltip",
                ) {
                    WeaveSurface(
                        Modifier.padding(bottom = Weave.space.space1),
                        shape = Weave.shapes.indicator,
                        ground = Weave.colors.text,
                        contentColor = Weave.colors.background,
                    ) {
                        WeaveText(text, Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space1), style = Weave.type.caption)
                    }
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
