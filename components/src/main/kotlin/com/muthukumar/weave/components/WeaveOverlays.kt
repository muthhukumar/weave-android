package com.muthukumar.weave.components

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.animateWeaveItem
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A full-screen window that stays while [visible]'s enter or exit transition runs. The system dim and
 * window animation are turned off: Weave draws its own scrim and motion.
 */
@Composable
private fun OverlayWindow(visible: Boolean, onDismiss: () -> Unit, content: @Composable (MutableTransitionState<Boolean>) -> Unit) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (state.currentState || state.targetState) {
        Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val window = (LocalView.current.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(0f)
                window?.setWindowAnimations(0)
            }
            content(state)
        }
    }
}

/** The scrim and a panel, entering and leaving together with the sheet motion. */
@Composable
private fun ScrimAndPanel(
    state: MutableTransitionState<Boolean>,
    onDismiss: () -> Unit,
    alignment: Alignment,
    panelEnter: EnterTransition,
    panelExit: ExitTransition,
    panel: @Composable () -> Unit,
) {
    val sheet = Weave.motion.sheet()
    val scrim = Weave.colors.scrim
    AnimatedVisibility(state, enter = EnterTransition.None, exit = ExitTransition.None, label = "weave-overlay") {
        Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
            Box(
                Modifier
                    .fillMaxSize()
                    .animateEnterExit(enter = sheet.scrimEnter, exit = sheet.scrimExit)
                    .background(scrim)
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
            Box(Modifier.animateEnterExit(enter = panelEnter, exit = panelExit)) { panel() }
        }
    }
}

/**
 * A bottom sheet over a scrim: a handle, a header with title, close or back and an optional action, then
 * the content. It slides up, follows a downward drag, and dismisses past a threshold or springs back.
 * For drill-in steps inside one sheet, put a [WeaveSheetPages] in the content.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to slide it away.
 * @param onDismiss called on scrim tap, drag down, back or close.
 * @param modifier applied to the sheet panel.
 * @param title the header title.
 * @param onBack shows a back button instead of close (inside drill-in pages).
 * @param action an optional header action (a [WeaveButton] of kind Text).
 * @param content the sheet's content.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    val sheetMotion = motion.sheet()
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
    OverlayWindow(visible, onDismiss) { state ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxSheet = maxHeight * 0.92f
            val dismissPx = constraints.maxHeight * 0.18f
            ScrimAndPanel(state, onDismiss, Alignment.BottomCenter, sheetMotion.enter, sheetMotion.exit) {
                Column(
                    modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheet)
                        .offset { IntOffset(0, drag.value.roundToInt()) }
                        .clip(Weave.shapes.sheet)
                        .background(Weave.colors.surfaceRaised)
                        .draggable(
                            rememberDraggableState { delta -> scope.launch { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) } },
                            Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (drag.value > dismissPx || velocity > dismissPx * 4) {
                                    haptics.gestureEnd()
                                    onDismiss()
                                } else {
                                    drag.animateTo(0f, motion.drag())
                                }
                            },
                        )
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    Box(Modifier.fillMaxWidth().padding(top = Weave.space.space2), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(Weave.space.space8, Weave.space.space1).clip(Weave.shapes.pill).background(Weave.colors.border))
                    }
                    WeaveVisible(title) { text ->
                        // Close or back at the start, the title centred, the action at the end.
                        Box(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space2), contentAlignment = Alignment.Center) {
                            AnimatedContent(onBack, Modifier.align(Alignment.CenterStart), transitionSpec = { motion.fadeThrough() }, label = "weave-sheet-lead") { back ->
                                WeaveIconButton(
                                    if (back != null) Weave.icons.back else Weave.icons.close,
                                    if (back != null) "Back" else "Close",
                                    onClick = back ?: onDismiss,
                                    ground = false,
                                )
                            }
                            WeaveText(
                                text,
                                Modifier.padding(horizontal = Weave.size.touchMin + Weave.space.space1),
                                style = Weave.type.titleSmall,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                            )
                            OptionalSlot(action, Modifier.align(Alignment.CenterEnd))
                        }
                    }
                    Column(Modifier.padding(Weave.space.sheetInset), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSheetPreview() {
    WeavePreview { WeaveSheet(visible = true, onDismiss = {}, title = "Sort by") { WeaveText("Sheet content") } }
}

/**
 * Drill-in pages inside one sheet: pushing a page slides it in from the side while the sheet stays put;
 * popping slides back. Keep the stack in state and show its last page.
 *
 * @param stack the pages, root first; its last entry is shown.
 * @param modifier applied to the page area.
 * @param page the content of one page.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun <T : Any> WeaveSheetPages(stack: List<T>, modifier: Modifier = Modifier, @WeaveAnimated page: @Composable (T) -> Unit) {
    val motion = Weave.motion
    AnimatedContent(
        stack,
        modifier,
        transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState.size >= initialState.size) },
        contentKey = { it.size to it.lastOrNull() },
        label = "weave-sheet-pages",
    ) { s -> s.lastOrNull()?.let { page(it) } }
}

@Preview
@Composable
private fun WeaveSheetPagesPreview() {
    WeavePreview { WeaveSheetPages(listOf("Settings", "Theme")) { WeaveText(it) } }
}

/**
 * A sheet listing many single-choice options (languages, time zones): scrolls, and marks the chosen one.
 *
 * @param visible whether the sheet shows.
 * @param onDismiss called when it is dismissed.
 * @param title the header title.
 * @param options the choices.
 * @param selected the chosen option, or null.
 * @param onSelect called with the tapped option (the sheet stays; dismiss it from here if you want).
 * @param label the text for an option.
 * @param modifier applied to the sheet panel.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun <T : Any> WeaveOptionSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val c = Weave.colors
    val motion = Weave.motion
    WeaveSheet(visible, onDismiss, modifier, title = title) {
        LazyColumn {
            items(options, key = { it }) { option ->
                val isSelected = option == selected
                val check by selectionColor(isSelected, if (isSelected) c.accent else Color.Transparent, "weave-option-check")
                WeaveListRow(
                    label(option),
                    Modifier.animateWeaveItem(this, motion),
                    trailing = { WeaveIcon(Weave.icons.check, null, tint = check) },
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}

@Preview
@Composable
private fun WeaveOptionSheetPreview() {
    WeavePreview { WeaveOptionSheet(true, {}, "Language", listOf("English", "Tamil"), "English", {}, { it }) }
}

/**
 * A centred dialog over a scrim: title, body text or custom content, an optional "don't ask again"
 * checkbox, and two equal buttons (dismiss outlined, confirm filled). It rises in with the sheet motion
 * and leaves the way it came.
 *
 * @param visible whether it shows.
 * @param onDismiss called on scrim tap, back, or the dismiss button.
 * @param title the question or statement.
 * @param modifier applied to the dialog card.
 * @param text the body.
 * @param confirmText the confirm button's label; null hides it.
 * @param onConfirm called by the confirm button.
 * @param dismissText the dismiss button's label; null hides it.
 * @param danger true makes the confirm button destructive.
 * @param checkboxLabel shows a checkbox with this label.
 * @param checked the checkbox state.
 * @param onCheckedChange called when the checkbox changes.
 * @param content optional custom content under the text.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    confirmText: String? = "OK",
    onConfirm: () -> Unit = {},
    dismissText: String? = "Cancel",
    danger: Boolean = false,
    checkboxLabel: String? = null,
    checked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {},
    content: (@Composable () -> Unit)? = null,
) {
    val sheetMotion = Weave.motion.sheet()
    OverlayWindow(visible, onDismiss) { state ->
        ScrimAndPanel(state, onDismiss, Alignment.Center, sheetMotion.enter, sheetMotion.exit) {
            Column(
                modifier
                    .padding(Weave.space.screenGutter)
                    .widthIn(max = Weave.space.space18 * 6)
                    .clip(Weave.shapes.dialog)
                    .background(Weave.colors.surfaceOverlay)
                    .padding(Weave.space.space5),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                WeaveText(title, style = Weave.type.titleSmall)
                WeaveVisible(text) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary) }
                OptionalSlot(content)
                WeaveVisible(checkboxLabel) { WeaveCheckbox(checked, onCheckedChange, label = it) }
                // Two equal buttons side by side: dismiss outlined, confirm filled.
                Row(Modifier.fillMaxWidth().padding(top = Weave.space.space2), horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveVisible(dismissText, Modifier.weight(1f)) { WeaveButton(it, onDismiss, kind = WeaveButtonKind.Secondary, fullWidth = true) }
                    WeaveVisible(confirmText, Modifier.weight(1f)) {
                        WeaveButton(it, onConfirm, kind = if (danger) WeaveButtonKind.Danger else WeaveButtonKind.Primary, fullWidth = true)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveDialogPreview() {
    WeavePreview { WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", danger = true) }
}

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

/** The menu's scale at the start of its enter and the end of its exit (the menuOriginScale preview). */
private const val MENU_START_SCALE = 0.8f

/**
 * A popover menu anchored to the element it sits next to: put it in the same `Box` as its trigger. It
 * grows out of the corner next to its trigger and shrinks back into it when it closes. Fill it with [WeaveMenuItem]s and [WeaveDivider]s.
 *
 * @param expanded whether it shows.
 * @param onDismiss called on outside tap or back.
 * @param modifier applied to the menu card.
 * @param content the items.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveMenu(expanded: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = expanded
    val motion = Weave.motion
    val shape = Weave.shapes.container
    val shadows = Weave.style.elevation == WeaveElevation.Shadows
    val position = remember { MenuPosition() }
    if (state.currentState || state.targetState) {
        Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
            // Grows out of the corner touching its trigger and shrinks back into it: never clipped while it moves.
            val origin = position.origin
            AnimatedVisibility(
                state,
                enter = scaleIn(motion.enter(), MENU_START_SCALE, origin) + fadeIn(motion.enter()),
                exit = scaleOut(motion.enter(), MENU_START_SCALE, origin) + fadeOut(motion.enter()),
                label = "weave-menu",
            ) {
                Column(
                    modifier
                        .padding(Weave.space.space1)
                        .widthIn(min = Weave.space.space18 * 2 + Weave.space.space14)
                        .then(if (shadows) Modifier.shadow(Weave.space.space2, shape) else Modifier)
                        .weaveGround(shape, Weave.colors.surfaceOverlay, Weave.colors.border)
                        .padding(Weave.space.space1),
                    content = content,
                )
            }
        }
    }
}

@Preview
@Composable
private fun WeaveMenuPreview() {
    WeavePreview { WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", onClick = {}, icon = Weave.icons.edit) } }
}

/**
 * One row of a [WeaveMenu]: an optional icon, the label and subtitle, and a check when selected.
 * Selected rows get a soft accent tint; danger rows are red.
 *
 * @param text the label.
 * @param onClick called on tap.
 * @param modifier applied to the row.
 * @param icon an optional leading icon.
 * @param subtitle an optional second line.
 * @param selected marks the current choice.
 * @param danger a destructive item ("Delete").
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    selected: Boolean = false,
    danger: Boolean = false,
) {
    val c = Weave.colors
    val ink = if (danger) c.danger else c.text
    val ground by selectionColor(selected, if (selected) c.accentSubtle else Color.Transparent, "weave-menu-item")
    val check by selectionColor(selected, if (selected) c.accent else Color.Transparent, "weave-menu-check")
    // Inset, rounded rows: the selected tint and the ripple sit inside the menu's padding, never on its edge.
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Weave.size.touchMin)
            .weaveTap(onClick, Weave.shapes.control, ink = ink, ground = ground, press = false)
            .padding(horizontal = Weave.space.space3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
    ) {
        WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = ink, size = Weave.size.iconSm) }
        Column(Modifier.weight(1f)) {
            WeaveText(text, color = ink, maxLines = 1)
            WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = c.textSecondary, maxLines = 1) }
        }
        WeaveIcon(Weave.icons.check, contentDescription = null, tint = check, size = Weave.size.iconSm)
    }
}

@Preview
@Composable
private fun WeaveMenuItemPreview() {
    WeavePreview { WeaveMenuItem("Sort by date", onClick = {}, icon = Weave.icons.sort, selected = true) }
}
