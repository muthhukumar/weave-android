package com.muthukumar.weave.components

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSelection
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.description
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive
import kotlin.math.ceil
import kotlin.math.roundToInt

/** One destination of a [WeaveNavBar] or [WeaveNavRail]. [key] identifies it by value; [badge] marks something waiting there; null for nothing. */
@Immutable
public data class WeaveNavItem<T : Any>(
    val key: T,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val badge: WeaveBadgeValue? = null,
)

/** The two forms of [WeaveNavBar]: full-width along the bottom, or a floating pill above the content. */
public enum class WeaveNavBarStyle {
    /** The classic full-width bar. Destinations show icon and label, or icons only when the theme says so. */
    Docked,

    /**
     * A pill inset from the sides and above the navigation bar, lifted with [WeaveLift.Raised]. The optional
     * [WeaveNavBar.action] stands beside it as its own round button and keeps its own focus stop.
     */
    Floating,
}

/** Test tags of the bar, its destinations and its floating action; internal so tests can measure them without a visual change. */
internal const val NAV_BAR_TAG = "weave-nav-bar"
internal const val NAV_ACTION_TAG = "weave-nav-action"
internal const val NAV_ITEM_TAG_PREFIX = "weave-nav-item:"
internal const val NAV_FLOATING_BAR_TAG = "weave-nav-floating-bar"

/**
 * The bottom navigation bar: primary destinations, with a pill behind the selected one, or a floating pill
 * with a separate 56dp action beside it. Use it for three to five destinations at the bottom of a compact
 * window; use [WeaveNavRail] on Medium and Expanded widths.
 *
 * Destinations are chosen by value: [selected] is one of [WeaveNavItem.key], and a key that is not in [items]
 * shows no pill and crashes nothing. Keys should be unique; if two items share a key, the first is the one
 * that can be selected and the later one is never marked selected. Items may change order or number while the
 * bar is open: the pill glides to the selected destination on [Weave.motion.snappy]. Changing a selected item's
 * [WeaveNavItem.selectedIcon] fades the glyph in place without moving the icon or label.
 *
 * In the [Docked] style destinations show icon and label, or icons only when the theme says so
 * (`style.navLabels`: then the bar sits on the background with no divider). Taps do not ripple:
 * moving the pill, with a haptic tick, is the feedback. It collapses away while the keyboard is open. Labels
 * grow with the system font size up to `metrics.navLabelMaxScale`; a screen reader always gets them whole.
 *
 * In the [Floating] style the pill is inset by `screenGutter` from the sides and bottom, sits above the
 * navigation bar, and is at most `size.contentMaxWidth` wide on a tablet. Its [action] is a separate round
 * 56dp button at the end of the bar with its own name and its own focus stop; it is ignored in the Docked
 * style. With five items and the action at 200 % text on a 320 dp screen, labels ellipsize first and then the
 * gaps shrink, while every destination and the action keep a touch target of at least 48 dp. The space beside
 * a floating bar is empty (it has no surface and takes no taps), so touches there reach what lies behind it. In
 * [WeaveScaffold]'s `bottomBar` the content ends above the bar; to let a list run behind it, put the bar over the list
 * in a `Box` and give the list the bar's height as content padding.
 *
 * With a [scrollBehavior] the bar slides out as the content scrolls (`hiddenFraction`, read only while laying out) and
 * leaves its room to the content. A bar moved off screen does not exist for TalkBack, so it stays in place while touch
 * exploration is on or while keyboard focus is inside the bar.
 *
 * @param items the destinations, each with a value [WeaveNavItem.key], label, icon and optional selected icon
 *   and badge.
 * @param selected the key of the chosen destination; a key that is not in [items] leaves nothing selected.
 * @param onSelect called with the tapped destination's key when it changes.
 * @param modifier applied to the bar.
 * @param style [WeaveNavBarStyle.Docked] for the full-width bar or [WeaveNavBarStyle.Floating] for the pill.
 * @param scrollBehavior the scroll state of the content, for hiding the bar on scroll; null keeps it still.
 * @param action the separate round action button of the Floating style; null leaves it out and is ignored when
 *   [style] is Docked.
 */
@OptIn(ExperimentalLayoutApi::class)
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.1.0",
    keywords = ["navigation bar", "bottom navigation", "tabs", "tab bar", "destinations", "bottom bar"],
)
@WeaveChanged("0.2.0", "Destinations are chosen by value, with selected icons, a floating style with a separate action and hide-on-scroll.")
@Composable
public fun <T : Any> WeaveNavBar(
    items: List<WeaveNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    style: WeaveNavBarStyle = WeaveNavBarStyle.Docked,
    scrollBehavior: WeaveScrollBehavior? = null,
    action: WeaveIconAction? = null,
) {
    val touchExploration = rememberTouchExploration()
    var focused by remember { mutableStateOf(false) }
    val reveal = animateFloatAsState(
        targetValue = if (touchExploration || focused) 0f else 1f,
        animationSpec = Weave.motion.gentle(),
        label = "weave-navbar-reveal",
    )
    val rootModifier = Modifier
        .weaveHideOnScroll(scrollBehavior) { reveal.value }
        .then(modifier)
        .onFocusChanged { focused = it.hasFocus }
        .testTag(NAV_BAR_TAG)
    when (style) {
        WeaveNavBarStyle.Docked -> DockedNavBar(items, selected, onSelect, rootModifier)
        WeaveNavBarStyle.Floating -> FloatingNavBar(items, selected, onSelect, action, rootModifier)
    }
}

/** The classic full-width bar, kept pixel-for-pixel as it was. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T : Any> DockedNavBar(
    items: List<WeaveNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val labels = Weave.style.navLabels
    val selectedIndex = items.indexOfFirst { it.key == selected }
    // Which destination the pill is over, not where that is in pixels: the bar starts with the pill in place
    // however often it is created, and only a change of destination moves it.
    val mark = rememberWeaveMark(selectedIndex)
    val selection = rememberWeaveSelection(selectedIndex)
    val slots = navSlots(items)
    // Sleek icon capsule when labels are shown; a wider rounded square when icons stand alone.
    val iconPillWidth = if (labels) Weave.space.space14 else Weave.space.space14 + Weave.space.space2
    val pillHeight = if (labels) Weave.space.space8 else Weave.space.space10 + Weave.space.space1
    val pillShape = if (labels) Weave.shapes.pill else Weave.shapes.container
    val barHeight = if (labels) Weave.space.space14 + Weave.space.space2 else Weave.space.space14
    val markTop = if (labels) Weave.space.space2 else Weave.space.space0
    val markAlign = if (labels) Alignment.TopStart else Alignment.CenterStart
    // The bar has a fixed height and shares its width: its labels stop growing where the content goes on.
    val labelDensity = navLabelDensity()
    val imeMotion = motion.expandCollapse()
    AnimatedVisibility(!WindowInsets.isImeVisible, modifier = modifier, enter = imeMotion.enter, exit = imeMotion.exit, label = "weave-navbar") {
        WeaveSurface(Modifier.fillMaxWidth(), ground = if (labels) c.surface else c.background, propagateMinConstraints = true) {
            Column(Modifier.navigationBarsPadding()) {
                WeaveVisible(Unit.takeIf { labels }) { WeaveDivider() }
                Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = markAlign) {
                    NavBarMark(
                        count = items.size,
                        position = { mark.position.value },
                        cellWidth = { iconPillWidth.roundToPx() },
                        pillHeight = pillHeight,
                        modifier = Modifier.padding(top = markTop),
                    ) {
                        WeaveSurface(
                            Modifier
                                .testTag(SELECTION_MARK_TAG)
                                .graphicsLayer { alpha = mark.shown.value },
                            shape = pillShape,
                            ground = c.navSelected,
                        ) {}
                    }
                    NavBarRow(Modifier.fillMaxSize()) {
                        WeaveForEach(slots, key = { it.token }) { slot ->
                            NavBarCell(slot, selectedIndex, items.getOrNull(selectedIndex)?.key, selection, labels, pillShape, labelDensity, labelPadding = Weave.space.space1, onSelect)
                        }
                    }
                }
            }
        }
    }
}

/** The floating pill and its separate action. */
@Composable
private fun <T : Any> FloatingNavBar(
    items: List<WeaveNavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    action: WeaveIconAction?,
    modifier: Modifier,
) {
    val c = Weave.colors
    val space = Weave.space
    val labels = Weave.style.navLabels
    val selectedIndex = items.indexOfFirst { it.key == selected }
    val mark = rememberWeaveMark(selectedIndex)
    val selection = rememberWeaveSelection(selectedIndex)
    val slots = navSlots(items)
    val iconPillWidth = if (labels) space.space14 else space.space14 + space.space2
    val pillHeight = if (labels) space.space8 else space.space10 + space.space1
    val pillShape = if (labels) Weave.shapes.pill else Weave.shapes.container
    val barHeight = if (labels) space.space14 + space.space2 else space.space14
    val markTop = if (labels) space.space2 else space.space0
    val markAlign = if (labels) Alignment.TopStart else Alignment.CenterStart
    val labelDensity = navLabelDensity()
    val imeMotion = Weave.motion.expandCollapse()
    val density = LocalDensity.current
    val metrics = FloatingBarMetrics(
        gutter = with(density) { space.screenGutter.roundToPx() },
        gap = with(density) { space.space2.roundToPx() },
        touch = with(density) { ceil(Weave.size.touchMin.toPx()).toInt() },
        contentMax = with(density) { Weave.size.contentMaxWidth.roundToPx() },
        barHeightPx = with(density) { barHeight.roundToPx() },
        actionPx = with(density) { Weave.size.controlLg.roundToPx() },
    )
    AnimatedVisibility(!WindowInsets.isImeVisible, modifier = modifier.fillMaxWidth(), enter = imeMotion.enter, exit = imeMotion.exit, label = "weave-navbar-floating") {
        Box(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = space.screenGutter),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Layout(
                modifier = Modifier.testTag(NAV_FLOATING_BAR_TAG),
                content = {
                    // The pill: same cells and mark as the docked bar, on a raised surface.
                    WeaveSurface(
                        Modifier.fillMaxWidth(),
                        shape = Weave.shapes.pill,
                        ground = c.surface,
                        lift = WeaveLift.Raised,
                        propagateMinConstraints = true,
                    ) {
                        Box(Modifier.fillMaxWidth().height(barHeight), contentAlignment = markAlign) {
                            NavBarMark(
                                count = items.size,
                                position = { mark.position.value },
                                cellWidth = { iconPillWidth.roundToPx() },
                                pillHeight = pillHeight,
                                modifier = Modifier.padding(top = markTop),
                            ) {
                                WeaveSurface(
                                    Modifier
                                        .testTag(SELECTION_MARK_TAG)
                                        .graphicsLayer { alpha = mark.shown.value },
                                    shape = pillShape,
                                    ground = c.navSelected,
                                ) {}
                            }
                            NavBarRow(Modifier.fillMaxSize()) {
                                WeaveForEach(slots, key = { it.token }) { slot ->
                                    NavBarCell(slot, selectedIndex, items.getOrNull(selectedIndex)?.key, selection, labels, pillShape, labelDensity, labelPadding = Weave.space.space1, onSelect)
                                }
                            }
                        }
                    }
                    if (action != null) {
                        NavActionButton(action, Modifier.testTag(NAV_ACTION_TAG))
                    }
                },
                measurePolicy = FloatingBarPolicy(metrics, items.size, action != null),
            )
        }
    }
}

/** One destination in the docked or floating bar: the pill's share in its ink, the icon (or selected icon) and label. */
@Composable
private fun <T : Any> NavBarCell(
    slot: NavSlot<T>,
    selectedIndex: Int,
    selectedKey: T?,
    selection: WeaveSelection<Int>,
    labels: Boolean,
    pillShape: Shape,
    labelDensity: Density,
    labelPadding: androidx.compose.ui.unit.Dp,
    onSelect: (T) -> Unit,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val item = slot.item
    val i = slot.index
    val isSelected = i == selectedIndex
    val source = remember { MutableInteractionSource() }
    val badge = item.badge?.description?.takeIf { it.isNotEmpty() }
    val ink = ColorProducer { selection.color(i, on = c.onNavSelected, off = c.textSecondary) }
    // NoRipple: the pill moving is the feedback; the ink hands over single-owner. The item draws its keyboard ring and hover.
    Column(
        Modifier
            .fillMaxHeight()
            .testTag(NAV_ITEM_TAG_PREFIX + item.label)
            .weaveInteractive(
                WeaveAction.Select(
                    isSelected,
                    {
                        if (!isSelected && item.key != selectedKey) {
                            haptics.tick()
                            onSelect(item.key)
                        }
                    },
                    Role.Tab,
                ),
                source,
                focusShape = pillShape,
            )
            .semantics {
                contentDescription = item.label
                badge?.let { stateDescription = it }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (labels) Arrangement.Top else Arrangement.Center,
    ) {
        // Pinned to match NavBarMark's top + pillHeight so the capsule always hugs the icon at any font scale.
        Box(
            if (labels) Modifier.padding(top = Weave.space.space2).height(Weave.space.space8) else Modifier,
            contentAlignment = Alignment.Center,
        ) {
            WeaveIcon(if (isSelected) item.selectedIcon else item.icon, contentDescription = null, tint = ink)
            CompositionLocalProvider(LocalDensity provides labelDensity) {
                // The bar's own badge: accent on background, announced by the state description above.
                WeaveContentBadge(item.badge, ground = c.accentText, contentColor = c.background, announce = false)
            }
        }
        // Inside the cell with compact padding so five destinations stay whole on narrow phones.
        WeaveVisible(item.label.takeIf { labels }) {
            CompositionLocalProvider(LocalDensity provides labelDensity) {
                WeaveText(it, ink, Modifier.padding(top = Weave.space.space05, start = labelPadding, end = labelPadding), style = Weave.type.caption, maxLines = 1)
            }
        }
    }
}

/** The round 56dp action beside a floating bar: its own button, its own name and its own focus stop. */
@Composable
private fun NavActionButton(action: WeaveIconAction, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val enabled = action.enabled
    WeaveSurface(
        action = WeaveAction.Click(action.onClick, label = action.contentDescription),
        indication = WeaveIndication.PressScale,
        modifier = modifier.size(Weave.size.controlLg),
        enabled = enabled,
        shape = Weave.shapes.round,
        ground = if (enabled) c.primary else c.controlGround,
        contentColor = if (enabled) c.onPrimary else c.textDisabled,
        lift = WeaveLift.Floating,
        contentAlignment = Alignment.Center,
    ) {
        WeaveIcon(action.icon, contentDescription = action.contentDescription)
    }
}

/** A destination and the stable token that keeps its composition while items change. */
@Immutable
private data class NavSlot<T : Any>(val item: WeaveNavItem<T>, val index: Int, val token: Any)

@Immutable
private data class NavKey(val key: Any, val occurrence: Int)

private fun <T : Any> navSlots(items: List<WeaveNavItem<T>>): List<NavSlot<T>> {
    val seen = HashMap<T, Int>()
    return items.mapIndexed { index, item ->
        val occurrence = seen[item.key] ?: 0
        seen[item.key] = occurrence + 1
        NavSlot(item, index, NavKey(item.key, occurrence))
    }
}

/** The label scale cap of the nav bar and rail: labels follow the system size until `metrics.navLabelMaxScale`. */
@Composable
internal fun navLabelDensity(): Density {
    val density = LocalDensity.current
    return if (density.fontScale > Weave.metrics.navLabelMaxScale) Density(density.density, Weave.metrics.navLabelMaxScale) else density
}

/** True while TalkBack explores by touch: a button outside the screen doesn't exist for it, so nothing may slide away. */
@Composable
internal fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var on by remember(manager) { mutableStateOf(manager?.isTouchExplorationEnabled == true) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { on = it }
        manager?.addTouchExplorationStateChangeListener(listener)
        onDispose { manager?.removeTouchExplorationStateChangeListener(listener) }
    }
    return on
}

/**
 * Slides the bar out below its place as the scroll behaviour says (`hiddenFraction`), read only while laying out; [reveal] is 0
 * while touch exploration or keyboard focus holds the bar in place, 1 otherwise.
 */
private fun Modifier.weaveHideOnScroll(scrollBehavior: WeaveScrollBehavior?, reveal: () -> Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val hidden = ((scrollBehavior?.hiddenFraction ?: 0f) * reveal()).coerceIn(0f, 1f)
        // The part that has slid out takes no room: at the bottom of a scaffold the content gets it.
        layout(placeable.width, placeable.height - (hidden * placeable.height).roundToInt()) { placeable.placeRelative(0, 0) }
    }.onSizeChanged { size ->
        if (scrollBehavior != null && size.height > 0) scrollBehavior.hideDistance = size.height.toFloat()
    }

/** Equal-width cells for the bar, laid out like the rest of the system and answering all four intrinsic sizes. */
@Composable
private fun NavBarRow(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier, measurePolicy = EqualCellsPolicy)
}

private object EqualCellsPolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val n = measurables.size.coerceAtLeast(1)
        val cell = constraints.maxWidth / n
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = cell, maxWidth = cell, minHeight = 0)) }
        val height = (placeables.maxOfOrNull { it.height } ?: 0).coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(constraints.maxWidth, height) {
            placeables.forEachIndexed { i, p -> p.placeRelative(i * cell, (height - p.height) / 2) }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val n = measurables.size.coerceAtLeast(1)
        return n * (measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0)
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val n = measurables.size.coerceAtLeast(1)
        return n * (measurables.maxOfOrNull { it.maxIntrinsicWidth(height) } ?: 0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val cell = width / measurables.size.coerceAtLeast(1)
        return measurables.maxOfOrNull { it.minIntrinsicHeight(cell) } ?: 0
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val cell = width / measurables.size.coerceAtLeast(1)
        return measurables.maxOfOrNull { it.maxIntrinsicHeight(cell) } ?: 0
    }
}

/** The selection pill's place over one of the equal cells, resolved while placing; answers every intrinsic size. */
@Composable
private fun NavBarMark(
    count: Int,
    position: () -> Float,
    cellWidth: Density.(Int) -> Int,
    pillHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        content,
        modifier = modifier.height(pillHeight),
        measurePolicy = NavBarMarkPolicy(count, position, cellWidth),
    )
}

private class NavBarMarkPolicy(
    private val count: Int,
    private val position: () -> Float,
    private val cellWidth: Density.(Int) -> Int,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val cell = constraints.maxWidth / count.coerceAtLeast(1)
        val mark = cellWidth(cell).coerceAtLeast(0)
        val placeable = measurables[0].measure(constraints.copy(minWidth = mark, maxWidth = mark))
        return layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative((cell * position() + (cell - mark) / 2f).roundToInt(), 0)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[0].minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables[0].maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[0].minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[0].maxIntrinsicHeight(width)
}

private data class FloatingBarMetrics(
    val gutter: Int,
    val gap: Int,
    val touch: Int,
    val contentMax: Int,
    val barHeightPx: Int,
    val actionPx: Int,
)

/** Lays out the floating pill and its action: labels give way, then the gaps, never the 48dp touch targets. */
private class FloatingBarPolicy(private val metrics: FloatingBarMetrics, private val itemCount: Int, private val hasAction: Boolean) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val action = if (hasAction) measurables.getOrNull(1) else null
        val actionPlaceable = action?.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight))
        val actionW = actionPlaceable?.width ?: 0
        val minBar = itemCount * metrics.touch
        val totalMin = minBar + actionW
        val bounded = constraints.hasBoundedWidth
        val avail = constraints.maxWidth
        var gutter = metrics.gutter
        var gap = if (actionPlaceable != null) metrics.gap else 0
        // The room at the sides goes first: the gap keeps the action from looking like a part of the bar.
        if (bounded && totalMin + gap + 2 * gutter > avail) {
            gutter = ((avail - totalMin - gap) / 2).coerceAtLeast(0)
        }
        if (bounded && totalMin + gap + 2 * gutter > avail) {
            gap = (avail - totalMin - 2 * gutter).coerceIn(0, gap)
        }
        val widthLimit = if (bounded) (avail - 2 * gutter).coerceAtLeast(0) else metrics.contentMax
        val groupWidth = maxOf(totalMin + gap, minOf(widthLimit, metrics.contentMax)).coerceAtMost(if (bounded) avail else Int.MAX_VALUE)
        val actionPart = if (actionPlaceable != null) actionW + gap else 0
        val barW = (groupWidth - actionPart).coerceAtLeast(0)
        val barPlaceable = measurables[0].measure(Constraints(minWidth = barW, maxWidth = barW, minHeight = 0, maxHeight = constraints.maxHeight))
        val height = maxOf(barPlaceable.height, actionPlaceable?.height ?: 0)
        return layout(groupWidth, height) {
            barPlaceable.placeRelative(0, (height - barPlaceable.height) / 2)
            actionPlaceable?.placeRelative(barW + gap, (height - actionPlaceable.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        intrinsicWidth(measurables, height) { it.minIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        intrinsicWidth(measurables, height) { it.maxIntrinsicWidth(height) }

    private fun IntrinsicMeasureScope.intrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
        measure: (IntrinsicMeasurable) -> Int,
    ): Int = maxOf(measure(measurables[0]), if (hasAction) measurables.getOrNull(1)?.let(measure) ?: 0 else 0) + metrics.gutter * 2

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { it.minIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { it.maxIntrinsicHeight(width) }

    private fun IntrinsicMeasureScope.intrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
        measure: (IntrinsicMeasurable) -> Int,
    ): Int {
        val fromChild = maxOf(measure(measurables[0]), if (hasAction) measurables.getOrNull(1)?.let(measure) ?: 0 else 0)
        return maxOf(fromChild, maxOf(metrics.barHeightPx, if (hasAction) metrics.actionPx else 0))
    }
}

@Preview
@Composable
private fun NavBarPreview() {
    WeavePreview {
        WeaveNavBar(
            listOf(
                WeaveNavItem("today", "Today", Weave.icons.check),
                WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
                WeaveNavItem("search", "Search", Weave.icons.search),
            ),
            "today",
            {},
        )
    }
}

@Preview
@Composable
private fun NavBarFloatingPreview() {
    WeavePreview {
        WeaveNavBar(
            listOf(
                WeaveNavItem("today", "Today", Weave.icons.check),
                WeaveNavItem("upcoming", "Upcoming", Weave.icons.calendar),
                WeaveNavItem("search", "Search", Weave.icons.search),
            ),
            "today",
            {},
            style = WeaveNavBarStyle.Floating,
            action = WeaveIconAction(Weave.icons.add, "New task", {}),
        )
    }
}
