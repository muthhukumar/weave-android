package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.takeOrElse
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.weaveInteractive
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * One tab of [WeaveTabs] or [WeaveTabPager]: its words, an optional icon and badge, and whether it can be opened.
 *
 * A list of tabs must not hold the same value twice: a tab is found by its value, so two equal values would be one
 * tab written twice and a screen reader could not tell them apart.
 *
 * @param label the words of the tab, one line; they ellipsize rather than squeeze the icon out.
 * @param icon a glyph from `Weave.icons`, above the label in a fixed row and before it in a scrollable one; null for
 *   none.
 * @param badge what waits there: a dot or a count; null for nothing.
 * @param enabled false greys the tab out and keeps it out of reach of a tap, the keyboard and a screen reader. A
 *   [WeaveTabPager] ignores it, because every page of a pager stays reachable by swiping.
 */
@Immutable
public data class WeaveTab(
    val label: String,
    val icon: ImageVector? = null,
    val badge: WeaveBadgeValue? = null,
    val enabled: Boolean = true,
)

/**
 * Tabs across the top of a section, with an underline that slides to the selected tab (no ripple: the underline
 * moving, with a haptic tick, is the feedback). Fixed tabs share the width between two to four labels; scrollable
 * tabs are as wide as their labels, and the selected one is brought into view.
 *
 * One progress draws the underline and lights the labels, so the label under half the underline is half lit, and the
 * ink can never lag the mark. Swap the content below with a [WeaveTabPager], or with
 * `AnimatedContent(selected, transitionSpec = { Weave.motion.sharedAxis(WeaveAxis.X, forward) })`.
 *
 * @param tabs the tabs, found by value; two equal values are a mistake the caller must not make.
 * @param selected the value of the tab that is open; a value that is not in [tabs] marks nothing.
 * @param onSelect called with the tapped tab's value; not called for the tab already open.
 * @param tab the label, icon and badge of a value.
 * @param modifier applied to the row.
 * @param scrollable true gives each tab the room its label needs and lets the row scroll sideways, with the selected
 *   tab kept in view and an edge that fades where there is more; false (the default) shares the width evenly.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.1.0",
    keywords = ["tabs", "tab row", "segmented pages", "sections", "switcher"],
)
@WeaveChanged(
    "0.2.0",
    "Chooses by value, with an icon and a badge per tab, a disabled tab and a scrollable row; the index call is a " +
        "deprecated shim",
)
@Composable
public fun <T : Any> WeaveTabs(
    tabs: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    tab: (T) -> WeaveTab,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val haptics = Weave.haptics
    // The tab the underline is over; -1 while the selected value is not one of the tabs, which marks nothing.
    val index = tabs.indexOf(selected)
    WeaveTabsRow(
        tabs = tabs,
        selectedIndex = index,
        tab = tab,
        onSelectIndex = { i ->
            if (i != index) {
                haptics.tick()
                onSelect(tabs[i])
            }
        },
        modifier = modifier,
        scrollable = scrollable,
    )
}

/**
 * [WeaveTabs] for a list of labels chosen by position, kept so a caller that counts its tabs still compiles.
 *
 * @param tabs the tab labels.
 * @param selected the selected index; an index that is not in [tabs] marks nothing and crashes nothing.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.1.0",
    keywords = ["tabs", "tab row", "sections", "switcher"],
)
@Deprecated(
    message = "Tabs choose by value now. Pass selected = tabs[i], onSelect = { value -> … } and a WeaveTab per value.",
    replaceWith = ReplaceWith(
        "WeaveTabs(tabs, tabs[selected], { onSelect(tabs.indexOf(it)) }, tab = { WeaveTab(it) }, modifier = modifier)",
        "com.muthukumar.weave.components.WeaveTab",
    ),
)
@Composable
public fun WeaveTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = Weave.haptics
    val index = selected.takeIf { it in tabs.indices } ?: -1
    WeaveTabsRow(
        tabs = tabs,
        selectedIndex = index,
        tab = { WeaveTab(it) },
        // The old call behaves exactly as it always has: one tick per move, silent for the tab already open.
        onSelectIndex = { i ->
            if (i != index) {
                haptics.tick()
                onSelect(i)
            }
        },
        modifier = modifier,
        scrollable = false,
    )
}

/** The one tab row behind both overloads: it is told which index is selected (or -1) and answers with an index. */
@Composable
internal fun <T : Any> WeaveTabsRow(
    tabs: List<T>,
    selectedIndex: Int,
    tab: (T) -> WeaveTab,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier,
    scrollable: Boolean,
) {
    val mark = rememberWeaveMark(selectedIndex)
    TabStrip(
        tabs = tabs,
        tab = tab,
        selectedIndex = selectedIndex,
        focusIndex = selectedIndex,
        position = { mark.position.value },
        shown = { mark.shown.value },
        scrollable = scrollable,
        alwaysEnabled = false,
        onSelectIndex = onSelectIndex,
        modifier = modifier,
    )
}

/**
 * A selection mark's animated state: the cell it is over and whether it is drawn at all. Everything it holds is read
 * while laying out and drawing, never in composition, so a mark that glides recomposes nothing.
 */
@Stable
internal class WeaveMarkState(initialIndex: Int) {
    /** The cell the mark is over, 0 = the first, fractional in between. Read in layout and draw only. */
    internal val position = Animatable(initialIndex.coerceAtLeast(0).toFloat())

    /** 0 when there is nothing to mark, 1 once the mark is drawn. Read in draw only. */
    internal val shown = Animatable(if (initialIndex >= 0) 1f else 0f)

    /** How lit a label or icon in cell [index] of a row of equal cells is, 0..1. Read in draw only. */
    internal fun lit(index: Int): Float =
        if (shown.value <= 0f) 0f else (1f - abs(position.value - index)).coerceIn(0f, 1f) * shown.value
}

/**
 * Follows the selected index, keeping the mark's state: it glides on `snappy` and hands the ink over with it.
 *
 * A value that is not in the list leaves nothing to mark, so the mark fades out where it is instead of flying to a
 * cell that is not there; when one comes back it appears where it belongs and fades in, rather than gliding in from
 * wherever it left.
 *
 * @param index the cell the mark belongs over, or -1 for nothing.
 */
@Composable
internal fun rememberWeaveMark(index: Int): WeaveMarkState {
    val state = remember { WeaveMarkState(index) }
    val motion = rememberUpdatedState(Weave.motion)
    LaunchedEffect(state, index) {
        val spec = motion.value
        if (index < 0) {
            state.shown.animateTo(0f, spec.color())
            return@LaunchedEffect
        }
        // Nothing is on screen, so there is nothing to glide from: it starts at the cell it belongs to.
        if (state.shown.value <= 0f) state.position.snapTo(index.toFloat())
        launch { state.shown.animateTo(1f, spec.color()) }
        state.position.animateTo(index.toFloat(), spec.snappy())
    }
    return state
}

/**
 * The row itself, shared by [WeaveTabs] and [WeaveTabPager]: one measurement places every tab and the mark, and
 * records where they are, so the ink can be lit by the mark without recomposing anything.
 *
 * @param tabs the tabs.
 * @param tab the label, icon and badge of a value.
 * @param selectedIndex the tab that is open, or -1.
 * @param focusIndex the tab to keep in view in a scrollable row.
 * @param position the mark's position in tab space (0 = the first), read in layout and draw.
 * @param shown 1 while the mark is drawn, 0 while there is nothing to mark, read in layout and draw.
 * @param scrollable true for a row as wide as its tabs.
 * @param alwaysEnabled true where a tab's own `enabled` is not this row's to honour.
 * @param onSelectIndex what a tap on a tab means.
 * @param modifier applied to the row.
 */
@Composable
internal fun <T : Any> TabStrip(
    tabs: List<T>,
    tab: (T) -> WeaveTab,
    selectedIndex: Int,
    focusIndex: Int,
    position: () -> Float,
    shown: () -> Float,
    scrollable: Boolean,
    alwaysEnabled: Boolean,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier,
) {
    val touchMin = Weave.size.touchMin
    val edge = Weave.space.space4
    val geometry = remember { TabGeometry() }
    val scroll = if (scrollable) rememberScrollState() else null
    if (scroll != null) BringTabIntoView(scroll, focusIndex, geometry, tabs.size)
    Box(modifier.fillMaxWidth().heightIn(min = touchMin)) {
        // Under everything: the mark covers the one pixel it lies on, so the line reads as one line.
        WeaveDivider(Modifier.align(Alignment.BottomStart))
        val strip: @Composable () -> Unit = {
            TabLayout(
                tabs = tabs,
                tab = tab,
                selectedIndex = selectedIndex,
                alwaysEnabled = alwaysEnabled,
                scrollable = scrollable,
                geometry = geometry,
                position = position,
                shown = shown,
                onSelectIndex = onSelectIndex,
            )
        }
        if (scroll != null) {
            // The mask sits on a box the size of the row, not inside the scroller: the fade belongs to the edge a
            // person sees, not to the end of a row that is wider than its window.
            val mask = Weave.colors.text
            Box(Modifier.edgeFade(rememberEdgeFade(scroll), edge, mask)) {
                Box(Modifier.horizontalScroll(scroll)) { strip() }
            }
        } else {
            strip()
        }
    }
}

/**
 * Lays out the tabs and the mark in one pass: an equal share of the width each in a fixed row, as wide as its label
 * in a scrollable one, with the mark one cell wide — or as wide as the tab it reaches — placed by the same progress.
 * The tab starts, their widths and the mark's place are written into [geometry] for the ink to read while drawing.
 */
@Composable
private fun <T : Any> TabLayout(
    tabs: List<T>,
    tab: (T) -> WeaveTab,
    selectedIndex: Int,
    alwaysEnabled: Boolean,
    scrollable: Boolean,
    geometry: TabGeometry,
    position: () -> Float,
    shown: () -> Float,
    onSelectIndex: (Int) -> Unit,
) {
    val c = Weave.colors
    val badgeGround = c.danger
    val badgeInk = c.contentOn(badgeGround)
    val markGround = c.accent
    val infos = tabs.map(tab)
    val density = LocalDensity.current
    val touchMin = Weave.size.touchMin
    val touchMinPx = with(density) { touchMin.roundToPx() }
    // A badge hangs over its tab's top-end corner, so the row takes its height above the content — only when the row
    // has a badge at all, and no more than it needs, so a row without one looks exactly as it always has.
    val badge = badgeHeight()
    val badgeHeight = if (!scrollable && infos.any { it.badge != null && it.icon != null }) badge else Weave.space.space0
    val badgeRoom = (badgeHeight / 2 - Weave.space.space1 / 2).coerceAtLeast(Weave.space.space0)
    // A scrollable tab is padded around its label; a fixed one shares the width, so it takes none.
    val contentPadding = if (scrollable) Weave.space.space3 else Weave.space.space0
    val markHeight = Weave.space.space05
    Layout(
        content = {
            for (i in tabs.indices) {
                val value = tabs[i]
                val info = infos[i]
                key(value) {
                    TabCell(
                        info = info,
                        index = i,
                        selected = i == selectedIndex,
                        enabled = alwaysEnabled || info.enabled,
                        lit = { geometry.lit(i, position(), shown(), scrollable) },
                        above = !scrollable,
                        badgeRoom = badgeRoom,
                        contentPadding = contentPadding,
                        badgeGround = badgeGround,
                        badgeInk = badgeInk,
                        onSelect = { onSelectIndex(i) },
                        modifier = Modifier
                            .widthIn(min = touchMin)
                            .heightIn(min = touchMin),
                    )
                }
            }
            // The mark is the last child, so it is drawn over the labels and over the divider under it.
            WeaveSurface(Modifier.testTag(SELECTION_MARK_TAG).height(markHeight), ground = markGround) {}
        },
        modifier = Modifier.semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = tabs.size) },
    ) { measurables, constraints ->
        val count = tabs.size
        if (count == 0) {
            layout(constraints.maxWidth, touchMinPx) {}
        } else {
            val cell = if (constraints.hasBoundedWidth) constraints.maxWidth / count else 0
            val cells = measurables.take(count).map { m ->
                m.measure(if (scrollable) Constraints() else constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0))
            }
            val starts = IntArray(count)
            var x = 0
            cells.forEachIndexed { i, placeable ->
                starts[i] = x
                x += placeable.width
            }
            val width = if (constraints.hasBoundedWidth) constraints.maxWidth else x
            val height = (cells.maxOfOrNull { it.height } ?: 0)
                .coerceAtLeast(touchMinPx)
                .coerceIn(constraints.minHeight, constraints.maxHeight)
            // One progress, clamped to the row: a spring that overshoots never asks for a cell that is not there.
            val p = position().coerceIn(0f, (count - 1).toFloat())
            val from = p.toInt().coerceIn(0, count - 1)
            val to = (from + 1).coerceAtMost(count - 1)
            val f = (p - from).coerceIn(0f, 1f)
            // Fixed: the mark is exactly a cell, so it starts at the cell's edge. Scrollable: it is as wide as the tab
            // it leaves and the one it arrives at, and its start is between their starts.
            val markWidth = if (scrollable) lerp(cells[from].width.toFloat(), cells[to].width.toFloat(), f) else cell.toFloat()
            val markX = if (scrollable) lerp(starts[from].toFloat(), starts[to].toFloat(), f) else cell * p
            val markFloor = markWidth.roundToInt()
            val mark = measurables[count].measure(Constraints(minWidth = markFloor, maxWidth = markFloor))
            geometry.starts = starts
            geometry.widths = IntArray(count) { cells[it].width }
            geometry.markStart = markX
            geometry.markWidth = markWidth
            layout(width, height) {
                cells.forEachIndexed { i, placeable -> placeable.placeRelative(starts[i], (height - placeable.height) / 2) }
                mark.placeRelative(markX.roundToInt(), height - mark.height)
            }
        }
    }
}

/** How tall a badge is at the current font: its own minimum, or the caption line it holds if that is taller. */
@Composable
private fun badgeHeight(): Dp {
    val caption = Weave.type.caption
    val density = LocalDensity.current
    val line = caption.lineHeight.takeOrElse { caption.fontSize }
    return maxOf(Weave.space.space4, with(density) { line.toDp() })
}
/** One tab: a target the size of a finger, its icon and label lit by the share of the mark that is over it. */
@Composable
private fun TabCell(
    info: WeaveTab,
    index: Int,
    selected: Boolean,
    enabled: Boolean,
    lit: () -> Float,
    above: Boolean,
    badgeRoom: Dp,
    contentPadding: Dp,
    badgeGround: Color,
    badgeInk: Color,
    onSelect: () -> Unit,
    modifier: Modifier,
) {
    val c = Weave.colors
    val source = remember { MutableInteractionSource() }
    // The ink follows the mark, read while drawing: a gliding underline recomposes no label.
    val ink = ColorProducer { if (enabled) lerp(c.textSecondary, c.accentText, lit()) else c.textDisabled }
    val icon = info.icon
    Box(
        modifier
            .weaveInteractive(
                WeaveAction.Select(selected, onSelect, Role.Tab),
                source,
                enabled = enabled,
                // The tab cell is the shape a person aims at: the ring is drawn by it, in the control's corners so its
                // curve never cuts into the underline.
                focusShape = Weave.shapes.control,
            )
            .semantics {
                // Its place in the row, which says how many there are: a reader hears "2 of 4".
                collectionItemInfo = CollectionItemInfo(rowIndex = 0, rowSpan = 1, columnIndex = index, columnSpan = 1)
            },
        contentAlignment = Alignment.Center,
    ) {
        val label = @Composable { modifier: Modifier -> WeaveText(info.label, ink, modifier, style = Weave.type.label, maxLines = 1) }
        // On an icon above the label the badge hangs on the icon, with the room it needs taken above. Everywhere else
        // it stands after the word: hanging on a word, it would cover its last letters and reach into the next tab.
        if (above && icon != null) {
            Column(
                // Clear of the underline below, and as much above, so the pair stays in the middle.
                Modifier.padding(top = maxOf(badgeRoom, Weave.space.space2), bottom = Weave.space.space2),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Weave.space.space05),
            ) {
                Box {
                    WeaveIcon(icon, contentDescription = null, tint = ink, size = Weave.size.iconMd)
                    WeaveContentBadge(info.badge, badgeGround, badgeInk, announce = true)
                }
                label(Modifier)
            }
        } else {
            Row(Modifier.padding(horizontal = contentPadding), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    WeaveIcon(icon, contentDescription = null, modifier = Modifier.padding(end = Weave.space.space1), tint = ink, size = Weave.size.iconSm)
                }
                // In a fixed tab the word gives way to its badge; a scrollable one is as wide as it needs to be.
                label(if (above) Modifier.weight(1f, fill = false) else Modifier)
                WeaveBadgeLayer(info.badge, Modifier.afterWord(Weave.space.space1), badgeGround, badgeInk, announce = true)
            }
        }
    }
}

/** [gap] on both sides of a badge that is there; nothing at all where there is none. */
private fun Modifier.afterWord(gap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val space = if (placeable.width > 0) gap.roundToPx() else 0
    layout(placeable.width + space * 2, placeable.height) { placeable.placeRelative(space, 0) }
}

/**
 * Where each tab sits in its row and where the mark is: written while measuring, read while drawing. Nothing here is
 * observed by composition, so a mark that glides redraws without recomposing.
 */
@Stable
private class TabGeometry {
    var starts: IntArray = EMPTY_INT
    var widths: IntArray = EMPTY_INT
    var markStart = 0f
    var markWidth = 0f

    /**
     * How lit tab [index] is, 0..1: the share of the mark that lies over it. In a fixed row every cell is as wide as
     * the mark, so that share is the cell's distance from it; in a scrollable row the tabs differ, so it is the part of
     * the tab the mark actually covers.
     */
    fun lit(index: Int, position: Float, shown: Float, scrollable: Boolean): Float {
        if (shown <= 0f) return 0f
        val covered = if (!scrollable) {
            1f - abs(position - index)
        } else {
            val width = widths.getOrNull(index) ?: return 0f
            if (width <= 0) return 0f
            val start = starts[index].toFloat()
            (minOf(start + width, markStart + markWidth) - maxOf(start, markStart)).coerceAtLeast(0f) / width
        }
        return covered.coerceIn(0f, 1f) * shown
    }

    /** Where the row must scroll so tab [index] is whole, [peek] clear of the edge, with a piece of the tab before it. */
    fun intoView(index: Int, maxScroll: Int, peek: Int): Int {
        val start = starts.getOrNull(index) ?: return 0
        return (start - peek).coerceIn(0, maxScroll.coerceAtLeast(0))
    }
}

private val EMPTY_INT = IntArray(0)

/**
 * Brings the tab at [index] into view: at once the first time, so a row never slides when it appears, and on `gentle`
 * after that. A finger already on the row is never fought: the row keeps still until it lets go.
 */
@Composable
private fun BringTabIntoView(scroll: ScrollState, index: Int, geometry: TabGeometry, count: Int) {
    val motion = rememberUpdatedState(Weave.motion)
    val first = remember { BooleanArray(1) }
    first[0] = true
    val density = LocalDensity.current
    // Twice the faded edge: the tab stands clear of it, and the one before it still shows.
    val peek = with(density) { (Weave.space.space4 * 2).roundToPx() }
    // A new text size or window width moves every tab, so it looks again then too.
    LaunchedEffect(scroll, index, count, density, scroll.viewportSize) {
        // The row is measured before its first frame; until then there is no place to go and no finger to wait for.
        withFrameNanos { }
        snapshotFlow { scroll.isScrollInProgress }.first { !it }
        val target = geometry.intoView(index, scroll.maxValue, peek)
        if (first[0]) {
            first[0] = false
            scroll.scrollTo(target)
        } else {
            scroll.animateScrollTo(target, motion.value.gentle())
        }
    }
}

/** Where a scrollable row's edges fade: 1 at an edge that has more beyond it, 0 where there is nothing more. */
@Stable
private class WeaveEdgeFade {
    val start = Animatable(0f)
    val end = Animatable(0f)
}

/**
 * Follows which side of the row has more. The first value is taken as it is — a row that arrives already too wide does
 * not fade its edge in — and later ones change on `color`.
 */
@Composable
private fun rememberEdgeFade(scroll: ScrollState): WeaveEdgeFade {
    val fade = remember { WeaveEdgeFade() }
    val motion = rememberUpdatedState(Weave.motion)
    LaunchedEffect(scroll) {
        val spec = motion.value
        withFrameNanos { }
        var first = true
        snapshotFlow { scroll.value > 0 }.distinctUntilChanged().collect { more ->
            if (first) fade.start.snapTo(if (more) 1f else 0f) else fade.start.animateTo(if (more) 1f else 0f, spec.color())
            first = false
        }
    }
    LaunchedEffect(scroll) {
        val spec = motion.value
        withFrameNanos { }
        var first = true
        snapshotFlow { scroll.value < scroll.maxValue }.distinctUntilChanged().collect { more ->
            if (first) fade.end.snapTo(if (more) 1f else 0f) else fade.end.animateTo(if (more) 1f else 0f, spec.color())
            first = false
        }
    }
    return fade
}

/**
 * Hides what scrolls out of the row at the edge that has more, and paints nothing itself: the strip is cut away there
 * instead of being covered, so the fade matches whatever ground the row lies on (a screen, a sheet, a card).
 */
private fun Modifier.edgeFade(fade: WeaveEdgeFade, width: Dp, mask: Color): Modifier = this
    // A mask is the row mixed with nothing, which needs the row on a layer of its own.
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val f = width.toPx().coerceIn(0f, size.width / 2f)
        val h = size.height
        // A DstOut mask reads only the brush's alpha, so the colour is never painted: any opaque role will do.
        val opaque = mask.copy(alpha = 1f)
        val clear = opaque.copy(alpha = 0f)
        val fromStart = Brush.horizontalGradient(0f to opaque, 1f to clear, startX = 0f, endX = f)
        val fromEnd = Brush.horizontalGradient(0f to clear, 1f to opaque, startX = size.width - f, endX = size.width)
        onDrawWithContent {
            drawContent()
            val leftIsStart = layoutDirection == LayoutDirection.Ltr
            val startAlpha = fade.start.value
            val endAlpha = fade.end.value
            if (startAlpha > 0f) {
                drawRect(
                    brush = if (leftIsStart) fromStart else fromEnd,
                    topLeft = if (leftIsStart) Offset.Zero else Offset(size.width - f, 0f),
                    size = Size(f, h),
                    alpha = startAlpha,
                    blendMode = BlendMode.DstOut,
                )
            }
            if (endAlpha > 0f) {
                drawRect(
                    brush = if (leftIsStart) fromEnd else fromStart,
                    topLeft = if (leftIsStart) Offset(size.width - f, 0f) else Offset.Zero,
                    size = Size(f, h),
                    alpha = endAlpha,
                    blendMode = BlendMode.DstOut,
                )
            }
        }
    }

@Preview
@Composable
private fun WeaveTabsPreview() {
    WeavePreview { WeaveTabs(listOf("Open", "Done"), "Open", {}, tab = { WeaveTab(it) }) }
}