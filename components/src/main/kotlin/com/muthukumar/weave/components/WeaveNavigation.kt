package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive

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
 * @param leading a slot before the title and subtitle, centred on both: a progress ring, an avatar.
 * @param titleLeading a slot on the title's own line, right before its text: a project's colour dot, a small icon.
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
    leading: (@Composable () -> Unit)? = null,
    titleLeading: (@Composable () -> Unit)? = null,
) {
    WeaveSurface(modifier.fillMaxWidth(), ground = Weave.colors.background, propagateMinConstraints = true) {
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
            WeaveVisible(leading.takeIf { !largeTitle }, Modifier.padding(start = Weave.space.space2)) { it() }
            Column(Modifier.weight(1f).padding(horizontal = Weave.space.space2)) {
                WeaveVisible(title.takeIf { !largeTitle }) { text ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                    }
                }
                WeaveVisible(subtitle.takeIf { !largeTitle }) {
                    WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        WeaveVisible(title.takeIf { largeTitle }) { text ->
            Row(
                Modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveVisible(leading, Modifier.padding(end = Weave.space.space3)) { it() }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.headline, maxLines = 2)
                    }
                    WeaveVisible(subtitle) { sub -> WeaveText(sub, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
                }
            }
        }
        WeaveVisible(search, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { it() }
    }
    }
}

@Preview
@Composable
private fun WeaveTopBarPreview() {
    WeavePreview { WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}) }
}

/** One destination of a [WeaveNavBar]. [badge] marks something waiting there; null for nothing. */
@Immutable
public data class WeaveNavItem(val icon: ImageVector, val label: String, val badge: WeaveNavBadge? = null)

/** What a [WeaveNavItem] shows at the corner of its icon. Screen readers hear it after the label. */
@Immutable
public sealed interface WeaveNavBadge {
    /** A dot: something needs a look. */
    public data object Dot : WeaveNavBadge

    /** How many, up to "99+". Zero or less shows nothing. */
    public data class Count(public val value: Int) : WeaveNavBadge
}

/**
 * The bottom navigation bar: a pill slides behind the selected destination. Destinations show icon and
 * label, or icons only when the theme says so (`style.navLabels`: then the bar sits on the background
 * with no divider, as in Quill). Taps do not ripple: the pill moving, with a haptic tick, is the feedback. It collapses away
 * while the keyboard is open. Labels grow with the system font size up to 1.3×; a screen reader always gets them whole.
 *
 * @param items the destinations, three to five, each with an optional [WeaveNavBadge].
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveNavBar(items: List<WeaveNavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    // Which destination the pill is over, not where that is in pixels: the bar starts with the pill in place
    // however often it is created, and only a change of destination moves it.
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-navbar-pill")
    val selection = rememberWeaveSelection(selected)
    val labels = Weave.style.navLabels
    // The pill: the whole cell (inset) with labels; a fixed rounded square around the icon without.
    val pillInset = Weave.space.space4
    val iconPillWidth = Weave.space.space14 + Weave.space.space2
    val pillHeight = if (labels) Weave.space.space14 else Weave.space.space10 + Weave.space.space1
    val pillShape = if (labels) Weave.shapes.pill else Weave.shapes.container
    val barHeight = if (labels) Weave.space.space14 + Weave.space.space2 else Weave.space.space14
    // The bar has a fixed height and shares its width: its labels stop growing where the content goes on.
    val density = LocalDensity.current
    val labelDensity = if (density.fontScale > MAX_LABEL_SCALE) Density(density.density, MAX_LABEL_SCALE) else density
    val reveal = motion.expandCollapse()
    AnimatedVisibility(!WindowInsets.isImeVisible, modifier, enter = reveal.enter, exit = reveal.exit, label = "weave-navbar") {
        WeaveSurface(Modifier.fillMaxWidth(), ground = if (labels) c.surface else c.background, propagateMinConstraints = true) {
        Column(Modifier.navigationBarsPadding()) {
            WeaveVisible(Unit.takeIf { labels }) { WeaveDivider() }
            Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = Alignment.CenterStart) {
                WeaveSurface(
                    Modifier
                        .cellMark(items.size, { position.value }) { cell -> if (labels) cell - pillInset.roundToPx() else iconPillWidth.roundToPx() }
                        .testTag(SELECTION_MARK_TAG)
                        .height(pillHeight),
                    shape = pillShape,
                    ground = c.navSelected,
                ) {}
                WeaveEqualWidthRow(Modifier.fillMaxSize()) {
                    WeaveForEach(items.withIndex().toList(), key = { it.index }) { (i, item) ->
                        val source = remember { MutableInteractionSource() }
                        val badge = item.badge.text()
                        // NoRipple: the pill moving is the feedback; the ink hands over single-owner.
                        Column(
                            Modifier
                                .fillMaxHeight()
                                .weaveInteractive(WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source)
                                .semantics {
                                    contentDescription = item.label
                                    badge?.let { stateDescription = if (it.isEmpty()) "New" else "$it new" }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            val ink = ColorProducer { selection.color(i, on = c.onNavSelected, off = c.textSecondary) }
                            Box {
                                WeaveIcon(item.icon, contentDescription = null, tint = ink)
                                CompositionLocalProvider(LocalDensity provides labelDensity) {
                                    WeaveVisible(badge, Modifier.align(Alignment.TopEnd).hangOnCorner(Weave.space.space1)) { NavBadge(it) }
                                }
                            }
                            // Inside the pill's inset with room to spare: a very long label ellipsizes in the pill, never past it.
                            WeaveVisible(item.label.takeIf { labels }) {
                                CompositionLocalProvider(LocalDensity provides labelDensity) {
                                    WeaveText(it, ink, Modifier.padding(horizontal = Weave.space.space3), style = Weave.type.caption, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** The badge's text: empty for a dot, null for no badge. */
private fun WeaveNavBadge?.text(): String? = when (this) {
    null -> null
    WeaveNavBadge.Dot -> ""
    is WeaveNavBadge.Count -> when {
        value <= 0 -> null
        value > MAX_BADGE -> "$MAX_BADGE+"
        else -> "$value"
    }
}

/** The colours of a solid accent [WeaveBadge]: readable in every mode, where a light accent fill may not be. */
@Composable
private fun NavBadge(text: String) {
    val count = text.isNotEmpty()
    WeaveSurface(
        if (count) Modifier.sizeIn(minWidth = Weave.space.space4, minHeight = Weave.space.space4) else Modifier.size(Weave.space.space2),
        shape = Weave.shapes.pill,
        ground = Weave.colors.accentText,
        contentColor = Weave.colors.background,
        contentAlignment = Alignment.Center,
    ) {
        if (count) WeaveText(text, Modifier.padding(horizontal = Weave.space.space1), style = Weave.type.caption, maxLines = 1)
    }
}

/**
 * Takes no room, so the icon it hangs on never moves: starts [overlap] inside the corner it is aligned to and grows
 * outwards, its middle [overlap] / 2 below the top.
 */
private fun Modifier.hangOnCorner(overlap: Dp): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(0, 0) { placeable.placeRelative(-overlap.roundToPx(), (overlap / 2).roundToPx() - placeable.height / 2) }
}

/** The highest count a badge spells out. */
private const val MAX_BADGE = 99

/** The largest font scale the labels of a [WeaveNavBar] follow. */
private const val MAX_LABEL_SCALE = 1.3f

@Preview
@Composable
private fun WeaveNavBarPreview() {
    WeavePreview {
        WeaveNavBar(listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming"), WeaveNavItem(Weave.icons.search, "Search")), 0, {})
    }
}

/**
 * Tabs across the top of a section, equal width, with an underline that slides to the selected tab (no
 * ripple: the underline moving, with a haptic tick, is the feedback).
 * Swap the content below with `AnimatedContent(selected, transitionSpec = { Weave.motion.sharedAxis(WeaveAxis.X, forward) })`.
 *
 * @param tabs the tab labels.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-tabs-indicator")
    val selection = rememberWeaveSelection(selected)
    Box(modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin)) {
        WeaveEqualWidthRow(Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin)) {
            WeaveForEach(tabs.withIndex().toList(), key = { it.index }) { (i, text) ->
                val source = remember { MutableInteractionSource() }
                // NoRipple: the underline sliding is the feedback; the ink hands over single-owner.
                Box(
                    Modifier
                        .heightIn(min = Weave.size.touchMin)
                        .weaveInteractive(WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source),
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(text, { selection.color(i, on = c.text, off = c.textSecondary) }, style = Weave.type.label, maxLines = 1)
                }
            }
        }
        WeaveDivider(Modifier.align(Alignment.BottomStart))
        WeaveSurface(
            Modifier.align(Alignment.BottomStart).cellMark(tabs.size, { position.value }).testTag(SELECTION_MARK_TAG).height(Weave.space.space05),
            ground = c.accent,
        ) {}
    }
}

@Preview
@Composable
private fun WeaveTabsPreview() {
    WeavePreview { WeaveTabs(listOf("Open", "Done"), 0, {}) }
}

/**
 * An app's screens as a stack: shows the last entry of [stack] and moves between screens with the motion
 * that fits what happened to it:
 * - a screen was pushed, or popped: `Weave.motion.screenPush` (a few dp along the X axis with a fade; back is
 *   its exact reverse);
 * - the root changed, or the top was replaced by a sibling: `Weave.motion.crossDissolve` (nothing moves).
 *
 * Nothing zooms, and the page never empties between two screens.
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
    screen: @Composable (T) -> Unit,
) {
    val latest = rememberUpdatedState(stack)
    ScreenStack(stack, { latest.value }, modifier, onBack, keepState, screen)
}

/**
 * Both [WeaveScreens]. [live] is the stack at the moment it is called, which a touch asks for: a second tap can come
 * before the push of the first one has been composed.
 */
@Composable
private fun <T : Any> ScreenStack(
    stack: List<T>,
    live: () -> List<T>,
    modifier: Modifier,
    onBack: (() -> Unit)?,
    keepState: (T) -> Boolean,
    screen: @Composable (T) -> Unit,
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
    val level = remember { ScreenLevel(stack) }
    level.follow(stack)
    // The ground behind the screens is the screens' own, so nothing but a screen is ever seen in the move.
    WeaveSurface(modifier, ground = Weave.colors.background) {
        AnimatedContent(
            stack,
            Modifier.fillMaxSize(),
            transitionSpec = { level.transition(motion) },
            contentKey = { it.size to it.lastOrNull() },
            label = "weave-screens",
        ) { s ->
            // A screen that was just covered is still there until the new one is opaque, but no longer takes taps:
            // a double tap on a row opens it once.
            WeaveSurface(Modifier.fillMaxSize().ignoreInputWhen(s) { live().let { s != it && s.size <= it.size } }, ground = Weave.colors.background) {
                s.lastOrNull()?.let { entry -> holder.SaveableStateProvider(screenKey(s.lastIndex, entry)) { screen(entry) } }
            }
        }
    }
}

/**
 * What the last change of a [WeaveScreens] stack was, and how high the shown screen lies. An opened screen is
 * drawn one level above the screen it covers and a revealed one a level below the screen it comes out from
 * under, so the moving screen is always on top.
 */
private class ScreenLevel(private var shown: List<Any>) {
    private enum class Move { Push, Pop, Jump }

    private var move = Move.Push
    private var z = 0f

    /** Call on every composition, before the transition reads [transition]. */
    fun follow(next: List<Any>) {
        if (next.size == shown.size && next.lastOrNull() == shown.lastOrNull()) return
        move = when {
            next.firstOrNull() != shown.firstOrNull() || next.size == shown.size -> Move.Jump
            next.size > shown.size -> Move.Push
            else -> Move.Pop
        }
        z += if (move == Move.Pop) -1f else 1f
        shown = next
    }

    fun transition(motion: WeaveMotion): ContentTransform = when (move) {
        Move.Push -> motion.screenPush(forward = true)
        Move.Pop -> motion.screenPush(forward = false)
        Move.Jump -> motion.crossDissolve()
    }.apply { targetContentZIndex = z }
}

/**
 * [WeaveScreens] driven by a [WeaveScreensState]: system back pops it, and the stack survives rotation when
 * its routes can be saved (see [rememberWeaveScreensState]).
 *
 * ```
 * val screens = rememberWeaveScreensState<Screen>(Screen.List)
 * WeaveScreens(screens) { screen ->
 *     when (screen) { Screen.List -> ListScreen(open = { screens.push(Screen.Detail(it)) }) … }
 * }
 * ```
 *
 * @param state the back stack.
 * @param modifier applied to the area the screens fill.
 * @param keepState whether a screen keeps its state while it is covered; true for every screen by default.
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    state: WeaveScreensState<T>,
    modifier: Modifier = Modifier,
    keepState: (T) -> Boolean = { true },
    screen: @Composable (T) -> Unit,
) {
    ScreenStack(state.stack, { state.stack }, modifier, { state.pop() }, keepState, screen)
}

/**
 * The screens behind a bottom nav bar: one per tab, switched in place. Each tab keeps its own state
 * (scroll position, search text) while another is shown, and draws on the page's `background`. Switching
 * fades the new tab in over the old one (`Weave.motion.tabSwitch()`), so the page never empties or flashes.
 *
 * ```
 * WeaveScaffold(bottomBar = { WeaveNavBar(items, tab.ordinal, { tab = Tab.entries[it] }) }) {
 *     WeaveTabScreens(tab) { t -> when (t) { Tab.Home -> HomeScreen(); Tab.Search -> SearchScreen() } }
 * }
 * ```
 *
 * @param selected the tab shown; its `toString()` keys its saved state, so tabs need distinct names
 *   (an enum is ideal).
 * @param modifier applied to the container.
 * @param screen the content of one tab.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveTabScreens(selected: T, modifier: Modifier = Modifier, screen: @Composable (T) -> Unit) {
    val motion = Weave.motion
    val holder = rememberSaveableStateHolder()
    val latest = rememberUpdatedState(selected)
    AnimatedContent(selected, modifier.fillMaxSize(), transitionSpec = { motion.tabSwitch() }, label = "weave-tab-screens") { tab ->
        // Opaque: the incoming tab covers the outgoing one as it fades in, so nothing shows through.
        // The outgoing tab no longer takes taps meant for the new one.
        WeaveSurface(Modifier.fillMaxSize().ignoreInputWhen(tab) { tab != latest.value }, ground = Weave.colors.background) {
            holder.SaveableStateProvider("weave-tab:$tab") { screen(tab) }
        }
    }
}

@Preview
@Composable
private fun WeaveTabScreensPreview() {
    WeavePreview { WeaveTabScreens("Inbox") { WeaveText(it) } }
}

/** While [ignored], takes every touch before anything inside sees it. Asked at each touch, not at each composition. */
private fun Modifier.ignoreInputWhen(key: Any, ignored: () -> Boolean): Modifier = pointerInput(key) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).let { e -> if (ignored()) e.changes.forEach { it.consume() } }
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
    WeaveSurface(modifier.fillMaxSize(), ground = Weave.colors.background) {
    Column(Modifier.fillMaxSize()) {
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
}

@Preview
@Composable
private fun WeaveScaffoldPreview() {
    WeavePreview { WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content") } }
}
