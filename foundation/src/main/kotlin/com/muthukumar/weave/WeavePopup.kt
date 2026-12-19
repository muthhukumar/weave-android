package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/**
 * Where a [WeavePopup] sits beside the element it belongs to. Put the popup in the same `Box` as its anchor.
 */
@Immutable
public sealed interface WeavePopupPosition {
    /** Below the anchor when there is room, else above it. */
    public data object Auto : WeavePopupPosition

    /** Below the anchor when there is room, else above it. */
    public data object Below : WeavePopupPosition

    /** Above the anchor when there is room, else below it. */
    public data object Above : WeavePopupPosition

    /**
     * At a point inside the anchor, in pixels from its top-left corner — a pointer position, so it never mirrors.
     * The popup opens with that corner on the point, and flips to the other side of it when there is no room.
     */
    public data class AtOffset(val offset: IntOffset) : WeavePopupPosition
}

/** Where a popup goes and which corner of it touches the anchor, so it grows out of that corner. */
@Immutable
internal data class WeavePopupPlacement(val offset: IntOffset, val origin: TransformOrigin)

/**
 * One popup's placement: [position] by [alignment], inside [windowSize], with [popupSize] measured this frame and
 * [anchorBounds] in window pixels. [anchorInset] is the space between the anchor's layout bounds and its visible
 * edge (for a button its ground, for a flat icon button its circle); [popupInset] is the shadow margin around the
 * card inside the popup window; [gap] is the space between the visible anchor edge and the card. Every result keeps
 * the popup inside the window; the origin is the corner or edge of the popup that touches the anchor.
 */
internal fun weavePopupPlacement(
    anchorBounds: IntRect,
    windowSize: IntSize,
    popupSize: IntSize,
    position: WeavePopupPosition,
    alignment: Alignment.Horizontal,
    layoutDirection: LayoutDirection,
    anchorInset: PaddingValues = PaddingValues(0.dp),
    popupInset: PaddingValues = PaddingValues(0.dp),
    gap: Dp = 0.dp,
    density: Density = Density(1f),
): WeavePopupPlacement {
    val aLeft = with(density) { anchorInset.calculateLeftPadding(layoutDirection).roundToPx() }
    val aRight = with(density) { anchorInset.calculateRightPadding(layoutDirection).roundToPx() }
    val aTop = with(density) { anchorInset.calculateTopPadding().roundToPx() }
    val aBottom = with(density) { anchorInset.calculateBottomPadding().roundToPx() }
    val visLeft = anchorBounds.left + aLeft
    val visRight = (anchorBounds.right - aRight).coerceAtLeast(visLeft)
    val visTop = anchorBounds.top + aTop
    val visBottom = (anchorBounds.bottom - aBottom).coerceAtLeast(visTop)
    val pLeft = with(density) { popupInset.calculateLeftPadding(layoutDirection).roundToPx() }
    val pRight = with(density) { popupInset.calculateRightPadding(layoutDirection).roundToPx() }
    val pTop = with(density) { popupInset.calculateTopPadding().roundToPx() }
    val pBottom = with(density) { popupInset.calculateBottomPadding().roundToPx() }
    val cardW = (popupSize.width - pLeft - pRight).coerceAtLeast(0)
    val cardH = (popupSize.height - pTop - pBottom).coerceAtLeast(0)
    val gapPx = with(density) { gap.roundToPx() }
    val maxX = (windowSize.width - popupSize.width).coerceAtLeast(0)
    val maxY = (windowSize.height - popupSize.height).coerceAtLeast(0)
    if (position is WeavePopupPosition.AtOffset) {
        val pointX = anchorBounds.left + position.offset.x
        val pointY = anchorBounds.top + position.offset.y
        val openRight = pointX + cardW <= windowSize.width
        val openDown = pointY + cardH <= windowSize.height
        val rawX = if (openRight) pointX - pLeft else pointX - cardW - pLeft
        val rawY = if (openDown) pointY - pTop else pointY - cardH - pTop
        val x = rawX.coerceIn(0, maxX)
        val y = rawY.coerceIn(0, maxY)
        return WeavePopupPlacement(
            IntOffset(x, y),
            TransformOrigin(fraction(pointX - x, popupSize.width), fraction(pointY - y, popupSize.height)),
        )
    }
    val belowTop = visBottom + gapPx - pTop
    val aboveTop = visTop - gapPx - cardH - pTop
    val opensDown = when (position) {
        WeavePopupPosition.Above -> aboveTop < 0
        else -> belowTop + popupSize.height <= windowSize.height
    }
    val rawY = if (opensDown) belowTop else aboveTop
    val y = rawY.coerceIn(0, maxY)
    val ltr = layoutDirection == LayoutDirection.Ltr
    val startX = if (ltr) visLeft - pLeft else visRight - cardW - pLeft
    val endX = if (ltr) visRight - cardW - pLeft else visLeft - pLeft
    val startOrigin = if (ltr) fraction(pLeft, popupSize.width) else fraction(pLeft + cardW, popupSize.width)
    val endOrigin = if (ltr) fraction(pLeft + cardW, popupSize.width) else fraction(pLeft, popupSize.width)
    val (rawX, originX) = when {
        alignment == Alignment.Start -> if (fitsWindow(startX, popupSize.width, windowSize.width)) {
            startX to startOrigin
        } else {
            endX to endOrigin
        }
        alignment == Alignment.End -> if (fitsWindow(endX, popupSize.width, windowSize.width)) {
            endX to endOrigin
        } else {
            startX to startOrigin
        }
        else -> {
            val cardLeft = (visLeft + visRight) / 2 - cardW / 2
            val windowLeft = cardLeft - pLeft
            val centre = fraction(pLeft + cardW / 2, popupSize.width)
            windowLeft to centre
        }
    }
    val originY = if (opensDown) fraction(pTop, popupSize.height) else fraction(pTop + cardH, popupSize.height)
    return WeavePopupPlacement(IntOffset(rawX.coerceIn(0, maxX), y), TransformOrigin(originX, originY))
}

private fun fitsWindow(start: Int, width: Int, window: Int): Boolean = start >= 0 && start + width <= window


/** The point's place inside the popup, for its transform origin; 0 on a dimension of no size. */
private fun fraction(at: Int, size: Int): Float = if (size == 0) 0f else (at.toFloat() / size).coerceIn(0f, 1f)

/** Places each measured frame and records the corner to grow from. */
private class PopupPlacement(
    private val transition: WeaveOverlayTransition,
    private val position: WeavePopupPosition,
    private val alignment: Alignment.Horizontal,
    private val anchorInset: PaddingValues,
    private val popupInset: PaddingValues,
    private val gap: Dp,
    private val density: Density,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val placement = weavePopupPlacement(
            anchorBounds, windowSize, popupContentSize, position, alignment, layoutDirection,
            anchorInset, popupInset, gap, density,
        )
        transition.placeOrigin(placement.origin)
        return placement.offset
    }
}

/**
 * A popover in a window of its own: a menu, a tooltip, a contextual surface anchored to the element it belongs to.
 * Put it in the same `Box` as its trigger. It keeps itself on screen, grows out of the corner or edge that touches
 * its anchor, and shrinks back into it when it closes.
 *
 * The content goes in a [WeavePopupPanel], which draws the surface and the motion:
 * `WeavePopup(expanded, onDismiss) { transition -> WeavePopupPanel(transition) { … } }`.
 *
 * @param expanded whether it shows.
 * @param onDismissRequest called on an outside tap or system Back.
 * @param modifier applied to the popup's content.
 * @param position where it sits: below or above the anchor, or at a point inside it.
 * @param alignment which of the anchor's horizontal edges it lines up with: `Alignment.Start` (the default) or
 *   `Alignment.End`, switching to the other edge when the window leaves no room; `Alignment.CenterHorizontally`
 *   centres it, which is what a tooltip needs. Start and end mirror in a right-to-left layout.
 * @param matchAnchorWidth true makes the content exactly as wide as its anchor: for the choices of a field, which
 *   should read as one control. False sizes it from its content.
 * @param anchorInset space between the anchor's layout bounds and its visible edge: for a button its ground, for a
 *   flat icon button its circle, for a row its own edge. Zero for an ordinary full-bleed anchor.
 * @param popupInset the shadow margin around the card inside the popup window; pass the same margin the panel uses.
 * @param gap space between the anchor's visible edge and the card, space1 by default.
 * @param focusable true lets the popup take the keyboard focus and dismiss on an outside tap or Back; false for a
 *   tooltip, which must not steal the press that is exploring the control it explains.
 * @param content the popup's content, with its [WeaveOverlayTransition].
 */
@WeaveChanged("0.5.0", "Adds anchorInset, popupInset and gap so the card lines up with the anchor's visible edge.")
@Composable
public fun WeavePopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    position: WeavePopupPosition = WeavePopupPosition.Auto,
    alignment: Alignment.Horizontal = Alignment.Start,
    matchAnchorWidth: Boolean = false,
    anchorInset: PaddingValues = PaddingValues(0.dp),
    popupInset: PaddingValues = PaddingValues(Weave.space.space1),
    gap: Dp = Weave.space.space1,
    focusable: Boolean = true,
    content: @Composable (WeaveOverlayTransition) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    val transition = rememberWeaveOverlayTransition(state)
    val density = LocalDensity.current
    val placement = remember(transition, position, alignment, anchorInset, popupInset, gap, density) {
        PopupPlacement(transition, position, alignment, anchorInset, popupInset, gap, density)
    }
    var anchorWidth by remember { mutableIntStateOf(0) }
    // Measures the Box the popup is in before the popup opens, so its first frame already has the right width.
    if (matchAnchorWidth) Spacer(Modifier.onPlaced { anchorWidth = it.parentLayoutCoordinates?.size?.width ?: 0 })
    if (!transition.isIdleClosed) {
        Popup(popupPositionProvider = placement, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = focusable)) {
            CompositionLocalProvider(LocalDensity provides density) {
                Box(
                    modifier.then(if (matchAnchorWidth) Modifier.width(with(density) { anchorWidth.toDp() }) else Modifier),
                    propagateMinConstraints = matchAnchorWidth,
                ) {
                    content(transition)
                }
            }
        }
    }
}

/**
 * The card of a [WeavePopup]: a surface over everything else, in the theme's container shape, growing out of the corner
 * that touches the anchor and shrinking back into it. Fill it with the menu's items, or with the text of a tooltip.
 *
 * @param transition the popup's transition, which keeps the card mounted until its exit has finished and says which
 *   corner to grow from.
 * @param modifier applied to the outer surface.
 * @param minWidth the narrowest the card may be, for a menu whose items are shorter than its usual width;
 *   `Dp.Unspecified` sets no minimum.
 * @param shape the card's shape: the container shape by default, a pill for a tooltip.
 * @param ground the card's fill: the overlay surface by default, the text colour for a tooltip.
 * @param contentColor the ink of the card's content.
 * @param lift how the card separates from the page: over everything, with a shadow on shadow themes.
 * @param margin the space around the card, which the shadow is drawn in.
 * @param contentPadding the space between the card's edge and its content.
 * @param content the card's content; the card is as wide as its widest line, never the whole window.
 */
@Composable
public fun WeavePopupPanel(
    transition: WeaveOverlayTransition,
    modifier: Modifier = Modifier,
    minWidth: Dp = Dp.Unspecified,
    shape: Shape = Weave.shapes.container,
    ground: Color = Weave.colors.surfaceOverlay,
    contentColor: Color = Weave.contentColor,
    lift: WeaveLift = WeaveLift.Overlay,
    margin: PaddingValues = PaddingValues(Weave.space.space1),
    contentPadding: PaddingValues = PaddingValues(Weave.space.space1),
    content: @Composable ColumnScope.() -> Unit,
) {
    // Grows out of the corner touching its trigger and shrinks back into it: never clipped while it moves.
    val motion = Weave.motion.popover(transition.origin)
    AnimatedVisibility(transition.state, enter = motion.enter, exit = motion.exit, label = "weave-popup") {
        WeaveSurface(modifier.padding(margin), shape = shape, ground = ground, contentColor = contentColor, lift = lift) {
            Column(
                Modifier
                    .then(if (minWidth != Dp.Unspecified) Modifier.widthIn(min = minWidth) else Modifier)
                    .width(IntrinsicSize.Max)
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}
