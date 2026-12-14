package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * One filter that is turned on: what it is and the words a person reads for it.
 *
 * Two active filters may carry the same [label] (two people called "Due today", a tag and a saved view with one
 * name). [key] is their identity: a filter whose label changes stays where it is and keeps its state, and two filters
 * may share a key without crashing.
 *
 * @param key the stable identity of the filter within the list; it never changes when the label does. Keys need not
 *   be unique: a repeated key is kept apart by its place, so two filters with the same key neither crash nor merge.
 * @param label the words shown on the filter chip or counted in the link style ("Due today", "இன்று").
 */
@Immutable
public data class WeaveActiveFilter(val key: Any, val label: String)

/** How a [WeaveFilterSummary] is drawn. */
public enum class WeaveFilterSummaryStyle {
    /** A sideways-scrolling row of chips: "Filters" with its count, each active filter, then "Clear". */
    Chips,

    /** One quiet callout line, "3 filters · Clear", with both parts tappable. */
    Link,
}

/**
 * The active filters of a list, with a way to open the filter chooser and to clear them all: a sideways-scrolling row
 * of chips ([WeaveFilterSummaryStyle.Chips]) or one callout line ([WeaveFilterSummaryStyle.Link]).
 *
 * With no filters it takes no room at all. It grows in and folds away with the theme's motion; while it folds away
 * the last filter stays drawn and ignores taps, so one filter is never removed twice. Removing a filter closes its
 * place while the others glide, and nothing moves when the summary first appears. A new filter added at the end is
 * scrolled into view only when the row was already at its end.
 *
 * **Chips.** The row starts with a "Filters" chip with the `sliders` icon and a count badge. It is one button and a
 * screen reader hears "Filters, 3 active"; tapping it calls [onOpenFilters]. Each active filter is one selected chip
 * whose only node is its label, with "Remove" as its action: a tap anywhere on it removes it, as do Enter/Space and
 * Backspace/Delete while it has keyboard focus. After a removal by keyboard or screen reader, focus moves to the next
 * filter, else the one before, else the "Filters" chip (which stays through the exit and then leaves with the
 * summary), never to the top of the page. A long label is shortened with an ellipsis and the chips scroll under the
 * screen's edge; "Filters" scrolls with them. A filter whose [label] is blank is read as "Filter".
 *
 * **Link.** One `callout` line reads "3 filters · Clear" ("1 filter" in the singular). The count opens the filter
 * chooser ([onOpenFilters]) and "Clear" calls [onClearAll]; they are two targets of at least 48 dp that never overlap,
 * and the dot between them is not read out.
 *
 * Two quick taps on a filter's removal or on "Clear" act once; while the summary is folding away every tap is
 * ignored. The caller owns the list: a filter stays until [filters] no longer contains it, and a caller that never
 * removes it leaves the summary as it was.
 *
 * @param filters the active filters, in reading order; an empty list hides the summary.
 * @param onRemove called once with the filter whose chip was tapped, or removed from the keyboard; with the Chips
 *   style only.
 * @param onClearAll called once when "Clear" is tapped.
 * @param onOpenFilters called when the "Filters" chip (Chips) or the count (Link) is tapped.
 * @param modifier applied to the outermost element; it stays in the layout when the summary is hidden.
 * @param style chips for a filter row, link for a quiet single line; defaults to chips.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["filter summary", "active filters", "filter chips", "clear filters", "filters", "sort and filter"],
)
@Composable
public fun WeaveFilterSummary(
    filters: List<WeaveActiveFilter>,
    onRemove: (WeaveActiveFilter) -> Unit,
    onClearAll: () -> Unit,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
    style: WeaveFilterSummaryStyle = WeaveFilterSummaryStyle.Chips,
) {
    val open = filters.isNotEmpty()
    Box(modifier) {
        // Null when there is nothing to show: WeaveVisible keeps the last non-empty list drawn while it folds away.
        WeaveVisible(filters.ifEmpty { null }) { shown ->
            when (style) {
                WeaveFilterSummaryStyle.Chips -> ChipsSummary(
                    filters = shown,
                    interactive = open,
                    onRemove = onRemove,
                    onClearAll = onClearAll,
                    onOpenFilters = onOpenFilters,
                )
                WeaveFilterSummaryStyle.Link -> LinkSummary(
                    filters = shown,
                    interactive = open,
                    onClearAll = onClearAll,
                    onOpenFilters = onOpenFilters,
                )
            }
        }
    }
}

/** A filter's stable slot: its key and, when the same key appears twice, which of them it is. */
private data class FilterId(val key: Any, val occurrence: Int)

private class FilterItem(val id: FilterId, val filter: WeaveActiveFilter)

/**
 * Pairs each filter with a unique identity: the key for the first, then the key and its occurrence for a repeated
 * one. Labels are never part of it, so two equal labels stay two filters and a changed label keeps its place.
 */
private fun filterItems(filters: List<WeaveActiveFilter>): List<FilterItem> {
    val seen = HashMap<Any, Int>()
    return filters.map { filter ->
        val occurrence = seen[filter.key] ?: 0
        seen[filter.key] = occurrence + 1
        FilterItem(FilterId(filter.key, occurrence), filter)
    }
}

/** One tap or key press, once: a second quick press is the same action, and after a pause the control is ready. */
@Stable
private class ActOnce {
    var acted by mutableStateOf(false)

    fun run(action: () -> Unit) {
        if (!acted) {
            acted = true
            action()
        }
    }
}

@Composable
private fun rememberActOnce(): ActOnce {
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val gate = remember { ActOnce() }
    LaunchedEffect(gate.acted) {
        if (!gate.acted) return@LaunchedEffect
        delay(timeout)
        gate.acted = false
    }
    return gate
}

// region Chips

@Composable
private fun ChipsSummary(
    filters: List<WeaveActiveFilter>,
    interactive: Boolean,
    onRemove: (WeaveActiveFilter) -> Unit,
    onClearAll: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val space = Weave.space
    val motion = Weave.motion
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val glide = remember { FilterRowGlide() }
    val follow = remember { FilterScrollFollow() }
    val filtersRequester = remember { FocusRequester() }
    val requesters = remember { mutableMapOf<FilterId, FocusRequester>() }
    val clearOnce = rememberActOnce()
    val items = filterItems(filters)
    val live = items.map { it.id }
    val clear = { if (interactive) clearOnce.run(onClearAll) }
    val open = { if (interactive) onOpenFilters() }
    val window = Weave.window.widthDp
    val touchMin = Weave.size.touchMin
    val policy = object : MeasurePolicy {
        override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
            val gap = space.space2.roundToPx()
            // The scroll hands on the room on screen, less the gutters, as the least width. One chip leaves room in it
            // for a neighbour. In a parent with no width of its own the window is the screen.
            val room = constraints.minWidth.takeIf { it > 0 } ?: (window - space.screenGutter * 2).roundToPx()
            val maxChip = (room - space.space14.roundToPx()).coerceAtLeast(touchMin.roundToPx())
            val cells: List<Any> = measurables.mapIndexed { i, measurable -> measurable.filterCellKey() ?: i }
            val placeables = measurables.mapIndexed { i, measurable ->
                measurable.measure(if (cells[i] is FilterId) Constraints(maxWidth = maxChip) else Constraints())
            }
            val targets = IntArray(placeables.size)
            var cursor = 0
            placeables.forEachIndexed { i, placeable ->
                targets[i] = cursor
                cursor += placeable.width + gap
            }
            val glideTo = (cursor - gap).coerceAtLeast(0)
            val where = glide.positions(cells, targets, glideTo, scope, motion)
            follow.onMeasure(live, scroll, scope, motion)
            val height = placeables.maxOfOrNull { it.height } ?: 0
            return layout(
                where.width.coerceIn(constraints.minWidth, constraints.maxWidth),
                height.coerceIn(constraints.minHeight, constraints.maxHeight),
            ) {
                placeables.forEachIndexed { i, placeable ->
                    placeable.placeRelative(where.starts[i], (height - placeable.height) / 2)
                }
            }
        }

        // A parent that only asks for the size must not start the glide, so these answer without measuring.
        override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
            measurables.maxOfOrNull { it.minIntrinsicHeight(Constraints.Infinity) } ?: 0

        override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
            measurables.maxOfOrNull { it.maxIntrinsicHeight(Constraints.Infinity) } ?: 0

        override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
            measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0

        override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
            measurables.sumOf { it.maxIntrinsicWidth(height) } + space.space2.roundToPx() * (measurables.size - 1).coerceAtLeast(0)
    }
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scroll)
            .padding(PaddingValues(horizontal = space.screenGutter)),
        content = {
            key(FILTERS_CELL) {
                FiltersChip(
                    count = filters.size,
                    enabled = interactive,
                    onClick = open,
                    modifier = Modifier
                        .filterCell(FILTERS_CELL)
                        .focusRequester(filtersRequester)
                        .testTag(FILTERS_CHIP_TAG),
                )
            }
            items.forEachIndexed { index, item ->
                key(item.id) {
                    val requester = remember { FocusRequester() }
                    DisposableEffect(item.id, requester) {
                        requesters[item.id] = requester
                        onDispose { if (requesters[item.id] === requester) requesters.remove(item.id) }
                    }
                    ActiveFilterChip(
                        text = item.filter.label,
                        enabled = interactive,
                        onRemove = {
                            val next = items.getOrNull(index + 1)?.id
                            val previous = items.getOrNull(index - 1)?.id
                            val target = when {
                                next != null -> requesters[next]
                                previous != null -> requesters[previous]
                                else -> filtersRequester
                            }
                            target?.requestFocus()
                            onRemove(item.filter)
                        },
                        modifier = Modifier
                            .filterCell(item.id)
                            .focusRequester(requester)
                            .testTag(activeFilterChipTag(index)),
                    )
                }
            }
            key(CLEAR_CELL) {
                WeaveButton("Clear", clear, Modifier.filterCell(CLEAR_CELL), kind = WeaveButtonKind.Text)
            }
        },
        measurePolicy = policy,
    )
}

@Composable
private fun FiltersChip(
    count: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val countText = WeaveBadgeValue.Count(count).visibleText() ?: count.toString()
    val description = "Filters, $count active"
    val action = WeaveAction.Click({ if (enabled) onClick() })
    ChipTarget(
        action = action,
        source = source,
        selected = false,
        modifier = modifier.semantics { contentDescription = description },
    ) {
        WeaveIcon(Weave.icons.sliders, contentDescription = null, size = Weave.size.iconSm)
        WeaveText("Filters", Modifier.clearAndSetSemantics { }, style = Weave.type.label, maxLines = 1)
        WeaveBadge(countText, Modifier.clearAndSetSemantics { }, tone = WeaveTone.Accent, solid = true)
    }
}

@Composable
private fun ActiveFilterChip(
    text: String,
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val once = rememberActOnce()
    val remove = { if (enabled) once.run(onRemove) }
    val fallback = if (text.isBlank()) Modifier.semantics { contentDescription = "Filter" } else Modifier
    ChipTarget(
        action = WeaveAction.Click(remove, label = "Remove"),
        source = source,
        selected = true,
        modifier = modifier
            .then(fallback)
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || (event.key != Key.Backspace && event.key != Key.Delete)) {
                    return@onKeyEvent false
                }
                // A held key repeats, and the focus moves on: only the press itself counts.
                if (event.nativeKeyEvent.repeatCount == 0) remove()
                true
            },
    ) {
        if (text.isNotBlank()) {
            WeaveText(text, style = Weave.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        WeaveIcon(Weave.icons.close, contentDescription = null, size = Weave.size.iconSm)
    }
}

/**
 * One chip's outer target and its drawn pill: the target is at least the touch minimum in both directions and the
 * pill sits in its middle, while the pill itself stays the size its content gives it. The focus ring and hover layer
 * are drawn on the pill, the shape a person sees lit.
 */
@Composable
private fun ChipTarget(
    action: WeaveAction,
    source: MutableInteractionSource,
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val c = Weave.colors
    val shape = Weave.shapes.pill
    val ground = if (selected) c.accentSubtle else Color.Transparent
    val border = if (selected) c.accentSubtle else c.border
    val ink = if (selected) c.accentText else c.textSecondary
    val touch = Weave.size.touchMin
    Layout(
        modifier = modifier.weaveInteractive(action, source, true),
        content = {
            WeaveSurface(
                modifier = Modifier.heightIn(min = Weave.space.space8),
                shape = shape,
                ground = ground,
                contentColor = ink,
                border = border,
                contentAlignment = Alignment.CenterStart,
                interaction = remember(source) { WeaveInteraction(source, WeaveIndication.NoRipple) },
            ) {
                Row(
                    Modifier.padding(horizontal = Weave.space.space3),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
                ) {
                    content()
                }
            }
        },
    ) { measurables, constraints ->
        val pill = measurables.single().measure(constraints.copy(minWidth = 0, minHeight = 0))
        val reach = touch.roundToPx()
        val width = constraints.constrainWidth(maxOf(pill.width, reach))
        val height = constraints.constrainHeight(maxOf(pill.height, reach))
        layout(width, height) {
            pill.placeRelative((width - pill.width) / 2, (height - pill.height) / 2)
        }
    }
}

/** Which child of the chip row a measured child is, carried to the row so it can follow it as chips come and go. */
private class FilterCellKey(val key: Any) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any? = this@FilterCellKey

    fun key(): Any = key
}

private fun Modifier.filterCell(key: Any): Modifier = this.then(FilterCellKey(key))

private fun Measurable.filterCellKey(): Any? = (parentData as? FilterCellKey)?.key()

private val FILTERS_CELL = Any()
private val CLEAR_CELL = Any()

/** The test tag of the "Filters" chip. */
internal const val FILTERS_CHIP_TAG = "weave-filters-chip"

/** The test tag of the active filter chip at [index] in the row. */
internal fun activeFilterChipTag(index: Int): String = "weave-filter-chip-$index"

/** Where each cell starts on this pass, and how wide the row content is while they move. */
private class FilterPositions(val starts: IntArray, val width: Int)

/**
 * The row's glide: one progress 0 → 1 on `gentle()` slides every cell from where it was to where it belongs. A cell
 * that is new starts where it belongs (the caller adds it at the end), and a change made while the row is still
 * moving picks up from what is on screen instead of jumping back.
 */
@Stable
private class FilterRowGlide {
    private val progress = Animatable(1f)
    private var started = false
    private var from: Map<Any, Int> = emptyMap()
    private var to: Map<Any, Int> = emptyMap()
    private var widthFrom = 0
    private var widthTo = 0

    fun positions(cells: List<Any>, targets: IntArray, targetWidth: Int, scope: CoroutineScope, motion: WeaveMotion): FilterPositions {
        val p = progress.value
        fun at(cell: Any, target: Int): Int = lerp(from[cell] ?: target, to[cell] ?: target, p)
        val starts = IntArray(targets.size) { i -> at(cells[i], targets[i]) }
        val width = lerp(widthFrom, widthTo, p)
        val ends = cells.mapIndexed { i, cell -> cell to targets[i] }.toMap()
        if (!started) {
            // The row appears settled: nothing slides or opens on arrival.
            started = true
            from = ends
            to = ends
            widthFrom = targetWidth
            widthTo = targetWidth
            return FilterPositions(starts, targetWidth)
        }
        if (ends != to || targetWidth != widthTo) {
            if (motion.reduced) {
                // Reduce motion: every chip snaps to its new place at once, with no in-between frame.
                from = ends
                to = ends
                widthFrom = targetWidth
                widthTo = targetWidth
                return FilterPositions(IntArray(targets.size) { targets[it] }, targetWidth)
            }
            from = cells.mapIndexed { i, cell -> cell to starts[i] }.toMap()
            to = ends
            widthFrom = width
            widthTo = targetWidth
            scope.launch {
                progress.snapTo(0f)
                progress.animateTo(1f, motion.gentle())
            }
        }
        return FilterPositions(starts, width)
    }
}

/**
 * Follows the end of the row: when a filter is appended at the end while the user was already at the end, the row
 * scrolls to show it. Nothing happens on first appearance or when the user had scrolled away from the end.
 */
@Stable
private class FilterScrollFollow {
    private var previous: List<Any>? = null

    fun onMeasure(ids: List<Any>, scroll: ScrollState, scope: CoroutineScope, motion: WeaveMotion) {
        val last = previous
        previous = ids
        if (last == null) return
        val appended = ids.size > last.size && ids.subList(0, last.size) == last
        if (!appended) return
        val atEnd = scroll.value >= scroll.maxValue
        if (!atEnd) return
        scope.launch {
            // The scroll range grows once the new content is measured; wait for it, and for any finger on the row.
            withFrameNanos { }
            withFrameNanos { }
            snapshotFlow { scroll.isScrollInProgress }.first { !it }
            val target = scroll.maxValue
            if (target > scroll.value) scroll.animateScrollTo(target, motion.gentle())
        }
    }
}

// endregion

// region Link

@Composable
private fun LinkSummary(
    filters: List<WeaveActiveFilter>,
    interactive: Boolean,
    onClearAll: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val space = Weave.space
    val clearOnce = rememberActOnce()
    val count = filters.size
    val countText = if (count == 1) "1 filter" else "$count filters"
    Row(
        Modifier.padding(horizontal = space.screenGutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LinkTarget(
            text = countText,
            onClick = { if (interactive) onOpenFilters() },
        )
        WeaveText(
            "·",
            Modifier
                .clearAndSetSemantics { }
                .padding(horizontal = space.space1),
            style = Weave.type.callout,
            color = Weave.colors.textTertiary,
            maxLines = 1,
        )
        LinkTarget(
            text = "Clear",
            onClick = { if (interactive) clearOnce.run(onClearAll) },
        )
    }
}

@Composable
private fun LinkTarget(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    WeaveSurface(
        action = WeaveAction.Click(onClick),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier.sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin),
        shape = Weave.shapes.indicator,
        ground = Color.Transparent,
        contentColor = Weave.colors.accentText,
        contentAlignment = Alignment.Center,
    ) {
        WeaveText(
            text,
            Modifier.padding(horizontal = Weave.space.space1),
            style = Weave.type.callout,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// endregion

@Preview
@Composable
private fun WeaveFilterSummaryPreview() {
    WeavePreview {
        WeaveFilterSummary(
            filters = listOf(
                WeaveActiveFilter("due", "Due today"),
                WeaveActiveFilter("high", "High priority"),
            ),
            onRemove = {},
            onClearAll = {},
            onOpenFilters = {},
        )
    }
}

@Preview
@Composable
private fun WeaveFilterSummaryLinkPreview() {
    WeavePreview {
        WeaveFilterSummary(
            filters = listOf(WeaveActiveFilter("due", "Due today")),
            onRemove = {},
            onClearAll = {},
            onOpenFilters = {},
            style = WeaveFilterSummaryStyle.Link,
        )
    }
}
