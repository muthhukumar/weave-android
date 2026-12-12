package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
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
import androidx.core.view.WindowCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveOverlayMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * A full-screen window that opens with [visible] and stays until the exit transition has finished its last
 * frame. The system's dim and window animation are turned off: Weave draws its own scrim and motion, so
 * closing looks like opening played back instead of the window being cut away.
 *
 * The window has status-bar icons of its own: they are dark or light, whichever is easier to read on [behindStatusBar]
 * (the page under the scrim, unless the panel itself covers the bar).
 *
 * With [leavesFieldBelow] the field being typed in underneath loses its focus as the window opens: its keyboard goes
 * away for good, instead of coming back up when the window closes.
 */
@Composable
internal fun OverlayWindow(
    visible: Boolean,
    onSystemBack: () -> Unit,
    behindStatusBar: Color = Weave.colors.scrim.compositeOver(Weave.colors.background),
    leavesFieldBelow: Boolean = false,
    content: @Composable (MutableTransitionState<Boolean>) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val own = remember { OpenWindow() }
    val below by rememberUpdatedState(LocalFocusManager.current)
    LaunchedEffect(visible) {
        if (visible && leavesFieldBelow) {
            // The caller may sit beside the window it opens over, not in it: every Weave window underneath lets go.
            openWindows.forEach { if (it !== own) it.focus?.clearFocus(force = true) }
            below.clearFocus(force = true)
        }
    }
    // A window takes its density from the system: hand it the caller's, so an app-level font scale reaches it.
    val density = LocalDensity.current
    if (!state.isIdle || state.targetState) {
        // While it leaves, Back has nothing left to do here.
        Dialog({ if (visible) onSystemBack() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            val view = LocalView.current
            val window = (view.parent as? DialogWindowProvider)?.window
            SideEffect {
                window?.setDimAmount(0f)
                window?.setWindowAnimations(0)
                // Black beats white on anything lighter than this luminance.
                if (window != null) WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = behindStatusBar.luminance() > 0.18f
            }
            val focus = LocalFocusManager.current
            DisposableEffect(focus) {
                own.focus = focus
                openWindows += own
                onDispose { openWindows -= own }
            }
            CompositionLocalProvider(LocalDensity provides density) { content(state) }
        }
    }
}

/** The overlay windows on screen, each with the focus of its own content. Main thread only, like all of composition. */
private val openWindows = mutableListOf<OpenWindow>()

private class OpenWindow {
    var focus: FocusManager? = null
}

/**
 * `imePadding()` for a sheet's panel, for this window's own keyboard only.
 *
 * A new window is told the height of the keyboard that is still up for the field *underneath*. Plain `imePadding()`
 * follows it: the sheet opens lifted by a keyboard that is not its own, then falls as that one slides away. So the
 * keyboard counts only once a field in here has taken focus, or once the old keyboard is gone and the sheet has arrived
 * ([state] is idle). A field in here that takes focus while the old keyboard is still up lifts the sheet smoothly.
 */
@Composable
internal fun Modifier.ownImePadding(state: MutableTransitionState<Boolean>): Modifier {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val lift = Weave.motion.gentle<Float>()
    val share = remember { Animatable(0f) }
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(ime) {
        snapshotFlow { typing || (state.isIdle && ime.getBottom(density) == 0) }.first { it }
        if (ime.getBottom(density) == 0) share.snapTo(1f) else share.animateTo(1f, lift)
    }
    val own = remember(ime) { SharedIme(ime) { share.value } }
    return onFocusChanged { if (it.hasFocus) typing = true }.windowInsetsPadding(own)
}

/** [share] of the keyboard's height; read while measuring, so a moving keyboard never recomposes the sheet. */
private class SharedIme(private val ime: WindowInsets, private val share: () -> Float) : WindowInsets {
    override fun getBottom(density: Density): Int = (ime.getBottom(density) * share()).roundToInt()
    override fun getTop(density: Density): Int = 0
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = 0
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = 0
}

/** The scrim and a panel, entering and leaving together with [motion]. */
@Composable
internal fun ScrimAndPanel(
    state: MutableTransitionState<Boolean>,
    onDismiss: () -> Unit,
    alignment: Alignment,
    motion: WeaveOverlayMotion,
    panel: @Composable () -> Unit,
) {
    val scrim = Weave.colors.scrim
    val dismiss by rememberUpdatedState(onDismiss)
    AnimatedVisibility(state, enter = EnterTransition.None, exit = ExitTransition.None, label = "weave-overlay") {
        Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
            WeaveSurface(
                Modifier
                    .fillMaxSize()
                    .animateEnterExit(enter = motion.scrimEnter, exit = motion.scrimExit)
                    .pointerInput(Unit) { detectTapGestures { dismiss() } },
                ground = scrim,
            ) {}
            Box(Modifier.animateEnterExit(enter = motion.enter, exit = motion.exit)) { panel() }
        }
    }
}

/** Keeps taps on a panel's empty areas in the panel: without it they reach the scrim underneath and close it. */
internal fun Modifier.keepTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

/**
 * A bottom sheet over a scrim: a handle, a header with title, close or back and an optional action, then
 * the content. It slides up, follows a downward drag, and dismisses past a threshold or springs back.
 * For drill-in steps inside one sheet, put a [WeaveSheetPages] in the content.
 *
 * For quick, light choices: a few options, toggles, filters. Anything with a keyboard form, more than one field,
 * long scrolling content or pickers opening over it is a [WeaveFullScreenSheet]; a short confirmation is a
 * [WeaveDialog].
 *
 * Opening it takes the focus from a field underneath, wherever the sheet is called from: the keyboard drops away
 * behind it and the sheet rises to its place without moving for it. Do not hide the keyboard by hand first.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to slide it away.
 * @param onDismiss called on scrim tap, drag down, close, or system Back when there is no [onBack].
 * @param modifier applied to the sheet panel.
 * @param title the header title.
 * @param onBack shows a back button instead of close (inside drill-in pages), and system Back does the same: one page
 * back, not the whole sheet away. Null on the first page, where both close it.
 * @param action an optional header action (a small [WeaveButton] of kind Text).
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
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
    OverlayWindow(visible, onBack ?: onDismiss, leavesFieldBelow = true) { state ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxSheet = maxHeight * 0.92f
            val dismissPx = constraints.maxHeight * 0.18f
            ScrimAndPanel(state, onDismiss, Alignment.BottomCenter, motion.modalSheet()) {
                WeaveSurface(
                    modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheet)
                        .offset { IntOffset(0, drag.value.roundToInt()) }
                        .keepTaps()
                        .draggable(
                            rememberDraggableState { delta ->
                                // At once, not queued: a step running after the finger lifts would cancel the glide back and leave the sheet hanging.
                                scope.launch(start = CoroutineStart.UNDISPATCHED) { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
                            },
                            Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (drag.value > dismissPx || velocity > dismissPx * 4) {
                                    haptics.gestureEnd()
                                    onDismiss()
                                } else {
                                    drag.animateTo(0f, motion.snappy())
                                }
                            },
                        ),
                    shape = Weave.shapes.sheet,
                    ground = Weave.colors.sheetGround,
                    lift = WeaveLift.Overlay,
                    propagateMinConstraints = true,
                ) {
                Column(Modifier.navigationBarsPadding().ownImePadding(state)) {
                    Box(Modifier.fillMaxWidth().padding(top = Weave.space.space2), contentAlignment = Alignment.Center) {
                        WeaveSurface(Modifier.size(Weave.space.space8, Weave.space.space1), shape = Weave.shapes.pill, ground = Weave.colors.border) {}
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
                            // Out and in on the same beat as the button beside it and the pages below ([WeaveSheetPages]).
                            AnimatedContent(
                                text,
                                Modifier.padding(horizontal = Weave.size.touchMin + Weave.space.space1),
                                transitionSpec = { motion.fadeThrough() },
                                contentAlignment = Alignment.Center,
                                label = "weave-sheet-title",
                            ) { WeaveText(it, Modifier.fillMaxWidth(), style = Weave.type.titleSmall, maxLines = 1, textAlign = TextAlign.Center) }
                            WeaveVisible(action, Modifier.align(Alignment.CenterEnd)) { it() }
                        }
                    }
                    Column(Modifier.padding(Weave.space.sheetInset), verticalArrangement = Arrangement.spacedBy(Weave.space.space2), content = content)
                }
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
 * popping slides back. Keep the stack in state and show its last page. Pass the sheet's `onBack` while there is more
 * than one page (`{ pages = pages.dropLast(1) }.takeIf { pages.size > 1 }`): its back button and system Back then pop
 * one page.
 *
 * @param stack the pages, root first; its last entry is shown.
 * @param modifier applied to the page area.
 * @param page the content of one page.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun <T : Any> WeaveSheetPages(stack: List<T>, modifier: Modifier = Modifier, page: @Composable (T) -> Unit) {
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
 * A centred dialog over a scrim: title, body text or custom content, an optional "don't ask again"
 * checkbox, and two equal buttons (dismiss outlined, confirm filled). It settles up from just under full size
 * as it fades in, and leaves the same way.
 *
 * For short confirmations and destructive alerts with one or two actions, never for typing: forms go in a
 * [WeaveFullScreenSheet], light choices in a [WeaveSheet].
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
    val motion = Weave.motion.dialog()
    val haptics = Weave.haptics
    OverlayWindow(visible, onDismiss) { state ->
        ScrimAndPanel(state, onDismiss, Alignment.Center, motion) {
            WeaveSurface(
                modifier
                    .padding(Weave.space.screenGutter)
                    .widthIn(max = Weave.space.space18 * 6)
                    .keepTaps(),
                shape = Weave.shapes.dialog,
                ground = Weave.colors.surfaceOverlay,
                lift = WeaveLift.Overlay,
                propagateMinConstraints = true,
            ) {
            Column(Modifier.padding(Weave.space.space5), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveText(title, style = Weave.type.titleSmall)
                WeaveVisible(text) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary) }
                WeaveVisible(content) { it() }
                WeaveVisible(checkboxLabel) { WeaveCheckbox(checked, onCheckedChange, label = it) }
                // Two equal buttons side by side: dismiss outlined, confirm filled.
                Row(Modifier.fillMaxWidth().padding(top = Weave.space.space2), horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveVisible(dismissText, Modifier.weight(1f)) { WeaveButton(it, onDismiss, kind = WeaveButtonKind.Secondary, fullWidth = true) }
                    WeaveVisible(confirmText, Modifier.weight(1f)) {
                        WeaveButton(it, { if (danger) haptics.reject(); onConfirm() }, kind = if (danger) WeaveButtonKind.Danger else WeaveButtonKind.Primary, fullWidth = true)
                    }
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
    // Outside a menu an item owns its selection alone.
    val group = LocalMenuSelection.current ?: rememberSelectionGroup()
    val key = group.member(selected)
    // Inset, rounded rows: the selected tint and the ripple sit inside the menu's padding, never on its edge.
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.TonalRipple,
        ground = { group.color(key, c.accentSubtle, Color.Transparent) },
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        contentColor = if (danger) c.danger else c.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
            Column(Modifier.weight(1f)) {
                WeaveText(text, maxLines = 1)
                WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = c.textSecondary, maxLines = 1) }
            }
            WeaveIcon(Weave.icons.check, contentDescription = null, tint = { group.color(key, c.accent, Color.Transparent) }, size = Weave.size.iconSm)
        }
    }
}

@Preview
@Composable
private fun WeaveMenuItemPreview() {
    WeavePreview { WeaveMenuItem("Sort by date", onClick = {}, icon = Weave.icons.sort, selected = true) }
}

/** The single-owner selection shared by the [WeaveMenuItem]s of one open [WeaveMenu]. */
private val LocalMenuSelection = staticCompositionLocalOf<SelectionGroup?> { null }
