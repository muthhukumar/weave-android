package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onPlaced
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
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalMenuSelection
import kotlinx.coroutines.flow.first

/**
 * Below the anchor, end-aligned when there is no room to the right; above it when there is no room below.
 * Records which corner of the menu touches the anchor, so the menu grows out of (and back into) it.
 */
private class MenuPosition : PopupPositionProvider {
    var origin by mutableStateOf(TransformOrigin(0f, 0f))

    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val fitsRight = anchorBounds.left + popupContentSize.width <= windowSize.width
        val fitsBelow = anchorBounds.bottom + popupContentSize.height <= windowSize.height
        val x = if (fitsRight) anchorBounds.left else (anchorBounds.right - popupContentSize.width).coerceAtLeast(0)
        val y = if (fitsBelow) anchorBounds.bottom else (anchorBounds.top - popupContentSize.height).coerceAtLeast(0)
        val o = TransformOrigin(if (fitsRight) 0f else 1f, if (fitsBelow) 0f else 1f)
        if (o != origin) origin = o
        return IntOffset(x, y)
    }
}

/**
 * A popover menu anchored to the element it sits next to: put it in the same `Box` as its trigger. It
 * grows out of the corner next to its trigger and shrinks back into it when it closes. Fill it with [WeaveMenuItem]s and [WeaveDivider]s.
 *
 * @param expanded whether it shows.
 * @param onDismiss called on outside tap or back.
 * @param modifier applied to the menu card.
 * @param matchAnchorWidth true makes the card exactly as wide as its anchor: for the choices of a field
 *   (`WeaveDropdownField`), which should read as one control. False: as wide as its widest item.
 * @param content the items.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    matchAnchorWidth: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    val motion = Weave.motion
    val shape = Weave.shapes.container
    val position = remember { MenuPosition() }
    val density = LocalDensity.current
    var anchorWidth by remember { mutableIntStateOf(0) }
    // Measures the Box the menu is in before the menu opens, so its first frame already has the right width.
    if (matchAnchorWidth) Spacer(Modifier.onPlaced { anchorWidth = it.parentLayoutCoordinates?.size?.width ?: 0 })
    if (!state.isIdle || state.targetState) {
        Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
          CompositionLocalProvider(LocalDensity provides density) {
            // Grows out of the corner touching its trigger and shrinks back into it: never clipped while it moves.
            val (enter, exit) = motion.popover(position.origin)
            // Items register their selection as the menu opens (it appears at once); a change then hands over single-owner.
            val group = rememberSelectionGroup()
            AnimatedVisibility(
                state,
                enter = enter,
                exit = exit,
                label = "weave-menu",
            ) {
                WeaveSurface(
                    if (matchAnchorWidth) modifier.padding(vertical = Weave.space.space1) else modifier.padding(Weave.space.space1),
                    shape = shape,
                    ground = Weave.colors.surfaceOverlay,
                    lift = WeaveLift.Overlay,
                ) {
                    // As wide as its anchor, or as its widest item (never the whole window) and at least the minimum menu width.
                    CompositionLocalProvider(LocalMenuSelection provides group) {
                        Column(
                            Modifier
                                .then(
                                    if (matchAnchorWidth) {
                                        Modifier.width(with(density) { anchorWidth.toDp() })
                                    } else {
                                        Modifier.widthIn(min = Weave.space.space18 * 2 + Weave.space.space14).width(IntrinsicSize.Max)
                                    },
                                )
                                .padding(Weave.space.space1),
                            content = content,
                        )
                    }
                }
            }
          }
        }
    }
}

@Preview
@Composable
private fun WeaveMenuPreview() {
    WeavePreview { WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", onClick = {}, icon = Weave.icons.edit) } }
}
