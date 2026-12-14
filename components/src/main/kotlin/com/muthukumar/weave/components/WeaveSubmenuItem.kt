package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePopup
import com.muthukumar.weave.WeavePopupPanel
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay

/**
 * A menu row that opens a submenu: the label, an optional icon, and a chevron at the end.
 *
 * With a finger, tapping swaps the menu's content for the submenu, with a "Back" row first that names where it goes
 * back to; system Back goes one level up. With a pointer, staying on the row opens the submenu beside it (on the end
 * side, staying inside the window), and moving diagonally into it keeps it open. The Right and Left arrow keys go into
 * it and out again. On a device with both, the one used last decides. Choosing inside a submenu closes the whole menu,
 * like any other row. Closing the menu and opening it again starts at the top level.
 *
 * It is announced as a row that expands and collapses, with those actions offered by a screen reader.
 *
 * @param text the label.
 * @param modifier applied to the row.
 * @param icon an optional leading icon.
 * @param enabled false greys it out and ignores taps and hovers.
 * @param content the submenu's rows.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.2.0", keywords = ["submenu", "menu", "nested", "expand", "chevron"])
@Composable
public fun WeaveSubmenuItem(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Weave.colors
    val submenu = LocalMenuSubmenu.current
    val open = LocalMenuOpen.current
    val owner = remember { Any() }
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val rowHover = remember { MutableInteractionSource() }
    val popupHover = remember { MutableInteractionSource() }
    var hovered by remember { mutableStateOf(false) }
    var popupHovered by remember { mutableStateOf(false) }
    var pointerMode by remember { mutableStateOf(false) }
    var popupOpen by remember { mutableStateOf(false) }
    var rowWidth by remember { mutableIntStateOf(0) }
    val inPlace = submenu?.contains(owner) == true
    val expanded = inPlace || popupOpen

    // A pointer that stays opens the submenu; leaving waits a moment, so the pointer can travel diagonally into it.
    LaunchedEffect(hovered, popupHovered, enabled) {
        when {
            !enabled -> popupOpen = false
            hovered -> {
                delay(Weave.timing.tooltipHold / 3)
                pointerMode = true
                popupOpen = true
            }
            !hovered && !popupHovered && popupOpen -> {
                delay(Weave.timing.searchDebounce)
                popupOpen = false
            }
        }
    }
    LaunchedEffect(rowHover) {
        rowHover.interactions.collect {
            when (it) {
                is HoverInteraction.Enter -> hovered = true
                is HoverInteraction.Exit -> hovered = false
            }
        }
    }
    LaunchedEffect(popupHover) {
        popupHover.interactions.collect {
            when (it) {
                is HoverInteraction.Enter -> popupHovered = true
                is HoverInteraction.Exit -> popupHovered = false
            }
        }
    }

    val openSubmenu: (Boolean) -> Unit = { want ->
        if (open.value) {
            when {
                !want -> if (popupOpen) popupOpen = false else submenu?.pop(owner)
                pointerMode -> popupOpen = true
                else -> submenu?.push(owner, text, content)
            }
        }
    }
    // Keys always go into the card itself: they can't reach the rows of a popup beside it.
    val enter = {
        if (open.value && !inPlace) {
            popupOpen = false
            submenu?.push(owner, text, content)
        }
    }
    val entry = rememberMenuEntry(enabled = enabled, label = text, selected = false, activate = enter)
    val forward = if (direction == LayoutDirection.Ltr) Key.DirectionRight else Key.DirectionLeft
    val backward = if (direction == LayoutDirection.Ltr) Key.DirectionLeft else Key.DirectionRight

    Box(
        Modifier
            .onGloballyPositioned { rowWidth = it.size.width }
            .hoverable(rowHover, enabled)
            // What pressed last decides between the two ways: a finger takes the touch path, a pointer the popup.
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Press) continue
                        val type = event.changes.firstOrNull()?.type ?: continue
                        pointerMode = type != PointerType.Touch
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    forward -> {
                        enter()
                        true
                    }
                    backward -> {
                        popupOpen = false
                        true
                    }
                    else -> false
                }
            },
    ) {
        WeaveSurface(
            WeaveAction.Expand(expanded, openSubmenu),
            WeaveIndication.TonalRipple,
            modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).menuRow(entry),
            enabled = enabled,
            shape = Weave.shapes.control,
            contentColor = if (enabled) c.text else c.textDisabled,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
                WeaveText(text, Modifier.weight(1f), maxLines = 2)
                WeaveIcon(Weave.icons.chevron, contentDescription = null, size = Weave.size.iconSm)
            }
        }
        if (rowWidth > 0) {
            val width = with(density) { rowWidth.toDp() }
            // To the end side: right of the row left-to-right, left of it right-to-left.
            val offset = if (direction == LayoutDirection.Ltr) IntOffset(rowWidth, 0) else IntOffset(-rowWidth, 0)
            WeavePopup(
                expanded = popupOpen,
                onDismissRequest = { popupOpen = false },
                modifier = Modifier.width(width),
                position = WeavePopupPosition.AtOffset(offset),
                focusable = false,
            ) { transition ->
                WeavePopupPanel(transition, Modifier.hoverable(popupHover)) {
                    // The cascading card is the pointer's: its rows are not part of the main menu's key order, and a
                    // submenu opened from inside it would belong to another level. It scrolls like the main menu.
                    CompositionLocalProvider(LocalMenuNavigator provides null, LocalMenuSubmenu provides null) {
                        Column(
                            Modifier
                                .heightIn(max = (Weave.window.heightDp - Weave.space.screenGutter * 2).coerceAtLeast(Weave.space.space0))
                                .verticalScroll(rememberScrollState()),
                        ) { content() }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSubmenuItemPreview() {
    WeavePreview {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveSubmenuItem("Sort by", icon = Weave.icons.sort) {
                WeaveMenuItem("Newest first", {})
                WeaveMenuItem("Oldest first", {})
            }
        }
    }
}
