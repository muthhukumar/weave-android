package com.muthukumar.weave.components

import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.navigationBars
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview

/**
 * The top of a screen: a round back button, the title (with an optional subtitle) and an action cluster.
 * With [largeTitle] the title is set large under the bar instead, for a screen's top level; it stays put
 * while the content scrolls (no collapsing). An optional [search] slot sits under it.
 *
 * @param title the screen title.
 * @param modifier applied to the bar.
 * @param subtitle a line under the title.
 * @param onBack shows a back button.
 * @param largeTitle shows the title large under the bar.
 * @param actions icon buttons at the end.
 * @param search a slot under the title, usually a [WeaveSearchField].
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    largeTitle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    search: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().background(Weave.colors.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
            Column(Modifier.weight(1f).padding(horizontal = Weave.space.space2)) {
                WeaveVisible(title.takeIf { !largeTitle }) {
                    WeaveText(it, Modifier.semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                }
                WeaveVisible(subtitle.takeIf { !largeTitle }) {
                    WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        WeaveVisible(title.takeIf { largeTitle }) {
            Column(Modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space2)) {
                WeaveText(it, Modifier.semantics { heading() }, style = Weave.type.headline, maxLines = 2)
                WeaveVisible(subtitle) { sub -> WeaveText(sub, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
            }
        }
        OptionalSlot(search, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2))
    }
}

@Preview
@Composable
private fun WeaveTopBarPreview() {
    WeavePreview { WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}) }
}

/** One destination of a [WeaveNavBar]. */
@Immutable
public data class WeaveNavItem(val icon: ImageVector, val label: String)

/**
 * The bottom navigation bar: a pill slides behind the selected destination. Destinations show icon and
 * label, or icons only when the theme says so (`style.navLabels`: then the bar sits on the background
 * with no divider, as in Quill). Taps do not ripple: the pill moving is the feedback. It collapses away
 * while the keyboard is open.
 *
 * @param items the destinations, three to five.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveNavBar(items: List<WeaveNavItem>, @WeaveAnimated selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val cell: Dp = with(density) { (width / items.size.coerceAtLeast(1)).toDp() }
    val x by animateDpAsState(cell * selected, motion.gentle(), label = "weave-navbar-pill")
    val labels = Weave.style.navLabels
    // The pill: the whole cell (inset) with labels; a fixed rounded square around the icon without.
    val pillWidth = if (labels) cell - Weave.space.space4 else Weave.space.space14 + Weave.space.space2
    val pillHeight = if (labels) Weave.space.space14 else Weave.space.space10 + Weave.space.space1
    val pillShape = if (labels) Weave.shapes.pill else Weave.shapes.container
    val barHeight = if (labels) Weave.space.space14 + Weave.space.space2 else Weave.space.space14
    AnimatedVisibility(!WindowInsets.isImeVisible, modifier, enter = motion.expand(), exit = motion.collapse(), label = "weave-navbar") {
        Column(Modifier.fillMaxWidth().background(if (labels) c.surface else c.background).navigationBarsPadding()) {
            WeaveVisible(Unit.takeIf { labels }) { WeaveDivider() }
            Box(Modifier.fillMaxWidth().height(barHeight).onSizeChanged { width = it.width }, contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier
                        .offset { IntOffset((x + (cell - pillWidth) / 2).roundToPx(), 0) }
                        .size(pillWidth, pillHeight)
                        .clip(pillShape)
                        .background(c.navSelected),
                )
                EqualWidthRow(Modifier.fillMaxSize()) {
                    WeaveForEach(items.withIndex().toList(), key = { it.index }) { (i, item) ->
                        val isSelected = i == selected
                        val ink by snappyColor(if (isSelected) c.onNavSelected else c.textSecondary, "weave-navbar-ink")
                        Column(
                            Modifier
                                .fillMaxHeight()
                                .selectable(isSelected, remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { haptics.tick(); onSelect(i) }
                                .semantics { contentDescription = item.label },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            WeaveIcon(item.icon, contentDescription = null, tint = ink)
                            WeaveVisible(item.label.takeIf { labels }) { WeaveText(it, style = Weave.type.caption, color = ink, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveNavBarPreview() {
    WeavePreview {
        WeaveNavBar(listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming"), WeaveNavItem(Weave.icons.search, "Search")), 0, {})
    }
}

/**
 * Tabs across the top of a section, equal width, with an underline that slides to the selected tab (no
 * ripple: the underline moving is the feedback).
 * Swap the content below with `AnimatedContent(selected, transitionSpec = { Weave.motion.sharedAxis(WeaveAxis.X, forward) })`.
 *
 * @param tabs the tab labels.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveTabs(tabs: List<String>, @WeaveAnimated selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val density = LocalDensity.current
    var width by remember { mutableIntStateOf(0) }
    val cell: Dp = with(density) { (width / tabs.size.coerceAtLeast(1)).toDp() }
    val x by animateDpAsState(cell * selected, motion.gentle(), label = "weave-tabs-indicator")
    Box(modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).onSizeChanged { width = it.width }) {
        EqualWidthRow(Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin)) {
            WeaveForEach(tabs.withIndex().toList(), key = { it.index }) { (i, text) ->
                val isSelected = i == selected
                val ink by snappyColor(if (isSelected) c.text else c.textSecondary, "weave-tab-ink")
                Box(
                    Modifier
                        .heightIn(min = Weave.size.touchMin)
                        .selectable(isSelected, remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(text, style = Weave.type.label, color = ink, maxLines = 1)
                }
            }
        }
        WeaveDivider(Modifier.align(Alignment.BottomStart))
        Box(Modifier.align(Alignment.BottomStart).offset { IntOffset(x.roundToPx(), 0) }.width(cell).height(Weave.space.space05).background(c.accent))
    }
}

@Preview
@Composable
private fun WeaveTabsPreview() {
    WeavePreview { WeaveTabs(listOf("Open", "Done"), 0, {}) }
}

/**
 * A push drawer: opening slides the drawer in from the start and pushes the screen aside under a scrim.
 * Tap the scrim or press back to close.
 *
 * @param open whether the drawer is open.
 * @param onOpenChange called with the new state (scrim tap, back).
 * @param drawerContent the drawer's content.
 * @param modifier applied to the whole layout.
 * @param content the screen.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveDrawer(
    @WeaveAnimated open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    drawerContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val progress by animateFloatAsState(if (open) 1f else 0f, motion.gentle(), label = "weave-drawer")
    val scrim = Weave.colors.scrim
    BackHandler(enabled = open) { onOpenChange(false) }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val drawerWidth = maxWidth * 0.87f
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = drawerWidth.toPx() * progress }) {
            content()
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = progress }
                    .background(scrim)
                    .pointerInput(open) { if (open) detectTapGestures { onOpenChange(false) } },
            )
        }
        Column(
            Modifier
                .width(drawerWidth)
                .fillMaxHeight()
                .graphicsLayer { translationX = -drawerWidth.toPx() * (1f - progress) }
                .background(Weave.colors.surfaceRaised)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(Weave.space.space4),
            content = drawerContent,
        )
    }
}

@Preview
@Composable
private fun WeaveDrawerPreview() {
    WeavePreview { WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }) { WeaveText("Screen") } }
}

/**
 * An app's screens as a stack: shows the last entry of [stack] and moves between screens with the
 * `inPlace` motion (the new screen fades in where it is and settles from a very slightly different size;
 * back is its calm counterpart). Nothing slides or changes size during the move.
 *
 * Every screen keeps its saved state while it is in the stack: its scroll position (`rememberLazyListState`,
 * `rememberScrollState`), text in fields, anything kept with `rememberSaveable`. Going back lands exactly
 * where the user left. A popped screen's state is dropped, so opening it again starts fresh. A screen for
 * which [keepState] is false starts fresh every time it is shown again (a form that should reset).
 *
 * ```
 * var stack by rememberSaveable { mutableStateOf(listOf<Screen>(Screen.List)) }
 * WeaveScreens(stack, onBack = { stack = stack.dropLast(1) }) { screen ->
 *     when (screen) { Screen.List -> ListScreen(open = { stack = stack + Screen.Detail(it) }) … }
 * }
 * ```
 *
 * @param stack the screens, root first; its last entry is shown. Entries must be stable values (data classes, ids).
 * @param modifier applied to the area the screens fill.
 * @param onBack called on system back while more than one screen is open (pop the stack there).
 * @param keepState whether a screen keeps its state while it is covered; true for every screen by default.
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    stack: List<T>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    keepState: (T) -> Boolean = { true },
    @WeaveAnimated screen: @Composable (T) -> Unit,
) {
    val motion = Weave.motion
    val holder = rememberSaveableStateHolder()
    // Popped screens forget their state; covered screens that should not keep it forget it too.
    val previous = remember { mutableListOf<T>().apply { addAll(stack) } }
    val keep by rememberUpdatedState(keepState)
    SideEffect {
        previous.forEachIndexed { i, entry ->
            val popped = i >= stack.size || stack[i] != entry
            val covered = !popped && i < stack.lastIndex && !keep(entry)
            if (popped || covered) holder.removeState(screenKey(i, entry))
        }
        previous.clear()
        previous.addAll(stack)
    }
    BackHandler(enabled = onBack != null && stack.size > 1) { onBack?.invoke() }
    // The ground behind the screens is the screens' own, so nothing but a screen is ever seen in the move.
    Box(modifier.background(Weave.colors.background)) {
        AnimatedContent(
            stack,
            Modifier.fillMaxSize(),
            transitionSpec = { motion.inPlace(forward = targetState.size >= initialState.size) },
            contentKey = { it.size to it.lastOrNull() },
            label = "weave-screens",
        ) { s ->
            Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                WeaveVisible(s.lastOrNull()) { entry -> holder.SaveableStateProvider(screenKey(s.lastIndex, entry)) { screen(entry) } }
            }
        }
    }
}

/** The saved-state key of the screen at [index]: the same entry at another depth is another screen. */
private fun screenKey(index: Int, entry: Any): String = "$index:${entry.hashCode()}:$entry"

@Preview
@Composable
private fun WeaveScreensPreview() {
    WeavePreview { WeaveScreens(listOf("Inbox", "Task")) { WeaveText(it) } }
}

/**
 * A screen's frame: top bar, content, bottom bar, a floating action at the bottom end and snackbars at
 * the bottom. Tab screens pass a [WeaveNavBar] as [bottomBar]; detail screens a [WeaveTopBar] with back.
 *
 * @param modifier applied to the screen.
 * @param topBar the top bar.
 * @param bottomBar the bottom bar.
 * @param floatingAction a [WeaveFab].
 * @param snackbarHostState where snackbars show; null for none.
 * @param content the screen's content.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingAction: @Composable () -> Unit = {},
    snackbarHostState: WeaveSnackbarHostState? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var barHeight by remember { mutableIntStateOf(0) }
    // The part of the navigation-bar inset the bottom bar does not already cover (all of it with no bar).
    val navInset = WindowInsets.navigationBars.getBottom(density)
    val lift = with(density) { (navInset - barHeight).coerceAtLeast(0).toDp() }
    Column(modifier.fillMaxSize().background(Weave.colors.background)) {
        topBar()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
            // The FAB sits above the snackbar; the host expands and collapses, so the FAB glides up and back.
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = lift), horizontalAlignment = Alignment.End) {
                Box(Modifier.padding(Weave.space.space4)) { floatingAction() }
                WeaveVisible(snackbarHostState, Modifier.fillMaxWidth()) { WeaveSnackbarHost(it) }
            }
        }
        Box(Modifier.onSizeChanged { barHeight = it.height }) { bottomBar() }
    }
}

@Preview
@Composable
private fun WeaveScaffoldPreview() {
    WeavePreview { WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content") } }
}
