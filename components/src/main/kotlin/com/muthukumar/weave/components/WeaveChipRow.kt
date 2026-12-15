package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalChipSelection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A row of chips that scrolls sideways, padded to the screen gutter (filter rows). With [singleChoice] the
 * chips are one-of-many: the old chip clears before the new one lights, so two never look selected at once.
 *
 * Chips that come and go move rather than jump: a chip that leaves takes its width and the gap after it with it at
 * once, and the chips after it glide into the space on `gentle()` while the row's own width closes with them, so
 * nothing under it lurches and the scroll offset stays where it was. A row that is first shown is already settled:
 * nothing animates on arrival.
 *
 * **Give each chip a key.** The row tells its chips apart by the key each chip remembers, and Compose hands a chip
 * its neighbour's state when it is composed in a new place. Wrap each one in `key(item.id) { … }` — or render the
 * list with `WeaveForEach(items, key = { it.id }) { … }`, which does it — so the chips that stayed keep their own
 * state and the row knows which one left. A chip that is removed is gone at once, so it takes no taps; `WeaveForEach`
 * also fades and collapses the chip itself while the row glides the others.
 *
 * @param modifier applied to the row.
 * @param singleChoice true when exactly one chip is selected at a time.
 * @param content the chips, in the order they are read.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["chip row", "filters", "chips", "scrolling row", "tags", "removable", "single choice"],
)
@Composable
public fun WeaveChipRow(modifier: Modifier = Modifier, singleChoice: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val group = if (singleChoice) rememberSelectionGroup() else null
    val row = remember { ChipRowFocus() }
    val glide = remember { ChipRowGlide() }
    // Read here, not in the layout below: tokens are only readable while composing.
    val gap = Weave.space.space2
    val motion = Weave.motion
    // Each change under way is a generation: the glide is started from composition, where a LaunchedEffect belongs, not
    // from the layout pass that discovers it.
    val scope = rememberCoroutineScope()
    CompositionLocalProvider(LocalChipSelection provides group, LocalChipRow provides row) {
        Layout(
            modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(PaddingValues(horizontal = Weave.space.screenGutter)),
            content = { ChipRowScope.content() },
            measurePolicy = ChipRowMeasure(row, glide, gap, scope, motion),
        )
    }
}

/**
 * Places the chips where the glide has them. It answers for its natural size by itself: a parent that only asks (a `Row` with
 * `IntrinsicSize`) must not start a glide.
 */
private class ChipRowMeasure(
    private val row: ChipRowFocus,
    private val glide: ChipRowGlide,
    private val gap: Dp,
    private val scope: CoroutineScope,
    private val motion: WeaveMotion,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val gapPx = gap.roundToPx()
        // A chip takes the width its label needs, never the row's: the row is measured at least as wide as the
        // window is (fillMaxWidth), and a chip that inherited that minimum would swallow the row.
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(childConstraints) }
        val cells: List<Any> = measurables.mapIndexed { i, measurable -> measurable.cellKey() ?: i }
        val targets = IntArray(placeables.size)
        var cursor = 0
        placeables.forEachIndexed { i, placeable ->
            targets[i] = cursor
            cursor += placeable.width + gapPx
        }
        val glideTo = (cursor - gapPx).coerceAtLeast(0)
        row.order = cells
        val where = glide.positions(cells, targets, glideTo, scope, motion)
        val height = placeables.maxOfOrNull { it.height } ?: 0
        // Like a Row, the row is at least as wide as it was asked to be and never wider than the window.
        return layout(where.width.coerceIn(constraints.minWidth, constraints.maxWidth), height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            placeables.forEachIndexed { i, placeable -> placeable.placeRelative(where.starts[i], (height - placeable.height) / 2) }
        }
    }

    private fun IntrinsicMeasureScope.width(chips: List<IntrinsicMeasurable>, height: Int): Int =
        chips.sumOf { it.maxIntrinsicWidth(height) } + gap.roundToPx() * (chips.size - 1).coerceAtLeast(0)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = width(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = width(measurables, height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOfOrNull { it.minIntrinsicHeight(Constraints.Infinity) } ?: 0

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables.maxOfOrNull { it.maxIntrinsicHeight(Constraints.Infinity) } ?: 0
}

/**
 * The row's arrangement, as a [RowScope] so a chip row is written like any other row. The row reads its chips'
 * widths while it lays out and glides them, so it places every chip itself and the chips always share one centre line
 * (a chip has no weight to share and no baseline of its own).
 */
private object ChipRowScope : RowScope {
    override fun Modifier.weight(weight: Float, fill: Boolean): Modifier = this

    override fun Modifier.align(alignment: Alignment.Vertical): Modifier = this

    override fun Modifier.alignBy(alignmentLine: HorizontalAlignmentLine): Modifier = this

    override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier = this

    override fun Modifier.alignByBaseline(): Modifier = this
}

/** Which chip a measured child is, carried to the row so it can follow that chip from one layout to the next. */
internal class ChipCell(private val key: Any) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any? = this@ChipCell

    fun key(): Any = key
}

/** Marks a chip with the key it remembers, so its row can follow it as it moves. */
internal fun Modifier.chipCell(key: Any): Modifier = this.then(ChipCell(key))

/** The chip [this] measures, or null for a child that is not a chip (a caller's own wrapper, a spacer). */
private fun Measurable.cellKey(): Any? = (parentData as? ChipCell)?.key()

/** Where each chip's start is on this pass, and how wide the row is while they move. */
private class ChipPositions(val starts: IntArray, val width: Int)

/**
 * The row's glide: one progress 0 → 1 on `gentle()` slides every chip from where it was to where it belongs. A chip
 * that is new starts where it belongs (the caller inserts it), and a change made while the row is still moving picks
 * up from what is on screen instead of jumping back.
 */
@Stable
private class ChipRowGlide {
    val progress = Animatable(1f)
    // True from the change until the glide's first frame: the row shows where its chips were, not where they will be.

    private var started = false
    // Keyed by the chip, not by its place: the chips that stay keep their own start and end when one leaves.
    private var from: Map<Any, Int> = emptyMap()
    private var to: Map<Any, Int> = emptyMap()
    private var widthFrom = 0
    private var widthTo = 0

    fun positions(cells: List<Any>, targets: IntArray, targetWidth: Int, scope: CoroutineScope, motion: WeaveMotion): ChipPositions {
        val p = progress.value
        // Where a chip is now: between where it came from and where it is going. At rest (p = 1) that is where it went.
        fun at(cell: Any, target: Int): Int = lerp(from[cell] ?: target, to[cell] ?: target, p)
        val starts = IntArray(targets.size) { i -> at(cells[i], targets[i]) }
        val width = lerp(widthFrom, widthTo, p)
        val ends = cells.mapIndexed { i, cell -> cell to targets[i] }.toMap()
        if (!started) {
            // The row appears settled: nothing opens or slides on arrival.
            started = true
            from = ends
            to = ends
            widthFrom = targetWidth
            widthTo = targetWidth
            return ChipPositions(starts, targetWidth)
        }
        if (ends != to || targetWidth != widthTo) {
            // A change under way picks up from what is on screen, so nothing jumps back to an old place.
            from = cells.mapIndexed { i, cell -> cell to starts[i] }.toMap()
            to = ends
            widthFrom = width
            widthTo = targetWidth
            scope.launch {
                progress.snapTo(0f)
                progress.animateTo(1f, motion.gentle())
            }
        }
        return ChipPositions(starts, width)
    }
}

/** The chips of one row, in the order they are read: who gets the keyboard's focus when a chip is removed. */
@Stable
internal class ChipRowFocus {
    private val members = mutableListOf<ChipFocusMember>()

    /** The row's children as last laid out; a chip that joined later may stand before the others. */
    var order: List<Any> = emptyList()

    fun join(member: ChipFocusMember) {
        members += member
    }

    fun leave(member: ChipFocusMember) {
        members -= member
    }

    /** The chip after [member], or the one before it when it was the last of the row. */
    fun nextAfter(member: ChipFocusMember): ChipFocusMember? {
        val inOrder = members.sortedBy { order.indexOf(it) }
        val at = inOrder.indexOf(member)
        if (at < 0) return null
        return inOrder.getOrNull(at + 1) ?: inOrder.getOrNull(at - 1)
    }
}

/** One chip's place in its row, so the row can hand it the focus. */
@Stable
internal class ChipFocusMember {
    val requester = FocusRequester()
}

/** The chip row a chip sits in, if any. */
internal val LocalChipRow = staticCompositionLocalOf<ChipRowFocus?> { null }

@Preview
@Composable
private fun WeaveChipRowPreview() {
    WeavePreview { WeaveChipRow(singleChoice = true) { WeaveChip("All", true, {}); WeaveChip("Open", false, {}) } }
}
