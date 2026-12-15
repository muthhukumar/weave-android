package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.weaveContentWidth

/**
 * A sticky action bar at the bottom of an ordinary screen: a summary on the start side and the screen's actions
 * at the end, on the background with a hairline on top. Use it for a checkout total and "Pay", or a detail
 * screen's "Edit" and "Share". Don't use it as a navigation bar (use [WeaveNavBar]) or during multi-selection
 * (use [WeaveSelectionBar]).
 *
 * It sits above the navigation bar and the keyboard, whichever is taller, without counting both, and its ground
 * reaches the screen's edge under the navigation bar; a side navigation bar or a cutout insets its content, never
 * covering it. Inside a [WeaveScaffold] bottom slot its bottom inset is neither doubled nor lost: the scaffold
 * lifts what floats over it by the part of the navigation bar the bar does not already cover. Taps on the bar's
 * empty areas stay in the bar and never reach a list behind it.
 *
 * [leading] gives way first: it shrinks and wraps while the buttons stay whole. When that would leave it less than
 * half of the bar, the buttons move to their own row under it, and buttons too wide for one row wrap, so nothing is cut at 200 % text or on a narrow screen. Without [leading]
 * the actions stand at the end; a single action with `Modifier.weight(1f)` fills the bar because both slots are a
 * real [RowScope]. On Medium and wider windows the content is capped at `Weave.size.contentMaxWidth` and centred,
 * keeping a total and its button together, while the ground still spans the window.
 *
 * @param modifier applied to the outermost surface.
 * @param divider true draws a [WeaveDivider] hairline across the top; false leaves it out and it takes no room.
 * @param leading a summary at the start, e.g. a [WeaveAmountText] total; null leaves the actions alone.
 * @param actions the screen's actions at the end, usually one [WeaveButtonKind.Primary] button and optionally a
 *   [WeaveButtonKind.Secondary] one.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.2.0",
    keywords = ["bottom action bar", "bottom bar", "action bar", "sticky bar", "checkout", "footer"],
)
@Composable
public fun WeaveBottomActionBar(
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    leading: (@Composable RowScope.() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    val space = Weave.space
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    WeaveSurface(
        modifier.fillMaxWidth().keepTaps(),
        ground = Weave.colors.background,
    ) {
        BarFrame(divider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(insets)
                    .padding(vertical = space.space2),
            ) {
                BarRow(
                    modifier = Modifier.fillMaxWidth().weaveContentWidth().padding(horizontal = space.screenGutter),
                    leading = leading,
                    actions = actions,
                )
            }
        }
    }
}

/**
 * The bar's frame: the content with an optional hairline reserved above it, and the hairline itself fading on
 * `Weave.motion.enter()`. A one-pixel line is too thin for the size spring to show, so it fades instead of growing;
 * while it fades out its pixel of room is already gone, so nothing on the bar waits for the fade to settle.
 */
@Composable
private fun BarFrame(divider: Boolean, content: @Composable () -> Unit) {
    val onePixel = with(LocalDensity.current) { 1.toDp() }
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(top = if (divider) onePixel else Weave.space.space0)) { content() }
        TopHairline(divider, Modifier.align(Alignment.TopStart).fillMaxWidth())
    }
}

@Composable
private fun TopHairline(divider: Boolean, modifier: Modifier) {
    val motion = Weave.motion
    val alpha = remember { Animatable(if (divider) 1f else 0f) }
    var shown by remember { mutableStateOf(divider) }
    LaunchedEffect(divider) {
        if (divider) {
            shown = true
            alpha.animateTo(1f, motion.enter())
        } else if (shown) {
            alpha.animateTo(0f, motion.enter())
            shown = false
        }
    }
    if (shown) {
        WeaveDivider(modifier.graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) })
    }
}

/**
 * The bar's content: the leading summary and the actions. The two are measured as a real [Row] each, so both
 * slots get a real [RowScope]; a custom layout chooses one row or two from their intrinsic widths.
 */
@Composable
private fun BarRow(
    modifier: Modifier,
    leading: (@Composable RowScope.() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    val space = Weave.space
    val gap = with(LocalDensity.current) { space.space2.roundToPx() }
    Layout(
        modifier = modifier,
        content = {
            if (leading != null) {
                Row(
                    Modifier.barPart(BarPart.Leading),
                    verticalAlignment = Alignment.CenterVertically,
                ) { leading(this) }
            }
            // Buttons too wide for one line wrap onto the next, whole; a Row would squeeze the last one.
            FlowRow(
                Modifier.barPart(BarPart.Actions),
                horizontalArrangement = Arrangement.spacedBy(space.space2, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(space.space2),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                val flow = this
                val row = remember(flow) { FlowAsRow(flow) }
                row.actions()
            }
        },
        measurePolicy = BarMeasurePolicy(gap),
    )
}

/** The actions slot promises a [RowScope]; a wrapping row answers each of its modifiers the same way. */
private class FlowAsRow(private val flow: FlowRowScope) : RowScope {
    override fun Modifier.weight(weight: Float, fill: Boolean): Modifier = with(flow) { this@weight.weight(weight, fill) }
    override fun Modifier.align(alignment: Alignment.Vertical): Modifier = with(flow) { this@align.align(alignment) }
    override fun Modifier.alignBy(alignmentLine: HorizontalAlignmentLine): Modifier = with(flow) { this@alignBy.alignBy(alignmentLine) }
    override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier = with(flow) { this@alignBy.alignBy(alignmentLineBlock) }
    override fun Modifier.alignByBaseline(): Modifier = with(flow) { this@alignByBaseline.alignByBaseline() }
}

private enum class BarPart { Leading, Actions }

private data class BarPartElement(val part: BarPart) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = part
}

private fun Modifier.barPart(part: BarPart): Modifier = then(BarPartElement(part))

private fun Measurable.barPart(): BarPart? = parentData as? BarPart

private fun IntrinsicMeasurable.barPart(): BarPart? = parentData as? BarPart

private class BarMeasurePolicy(private val gap: Int) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val leading = measurables.firstOrNull { it.barPart() == BarPart.Leading }
        val actions = measurables.first { it.barPart() == BarPart.Actions }
        val bounded = constraints.hasBoundedWidth
        val width = constraints.maxWidth
        if (leading == null) {
            val actionsPlaceable = actions.measure(
                Constraints(
                    minWidth = if (bounded) width else 0,
                    maxWidth = if (bounded) width else Constraints.Infinity,
                ),
            )
            val layoutWidth = if (bounded) width else actionsPlaceable.width
            return layout(constraints.constrainWidth(layoutWidth), constraints.constrainHeight(actionsPlaceable.height)) {
                actionsPlaceable.placeRelative(0, 0)
            }
        }
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else 0
        val actionsNatural = actions.maxIntrinsicWidth(height)
        val leadingMin = leading.minIntrinsicWidth(height)
        val inline = !bounded || fitsBeside(actionsNatural, leadingMin, leading.maxIntrinsicWidth(height), width)
        if (inline) {
            val buttonRoom = if (bounded) (width - leadingMin - gap).coerceAtLeast(0) else Constraints.Infinity
            val actionsPlaceable = actions.measure(
                Constraints(maxWidth = buttonRoom, maxHeight = constraints.maxHeight),
            )
            val leadingRoom = if (bounded) (width - actionsPlaceable.width - gap).coerceAtLeast(0) else Constraints.Infinity
            val leadingPlaceable = leading.measure(
                Constraints(maxWidth = leadingRoom, maxHeight = constraints.maxHeight),
            )
            val rowHeight = maxOf(leadingPlaceable.height, actionsPlaceable.height)
            val layoutWidth = if (bounded) width else leadingPlaceable.width + gap + actionsPlaceable.width
            val actionsX = layoutWidth - actionsPlaceable.width
            return layout(constraints.constrainWidth(layoutWidth), constraints.constrainHeight(rowHeight)) {
                leadingPlaceable.placeRelative(0, (rowHeight - leadingPlaceable.height) / 2)
                actionsPlaceable.placeRelative(actionsX, (rowHeight - actionsPlaceable.height) / 2)
            }
        }
        val leadingPlaceable = leading.measure(
            Constraints(maxWidth = if (bounded) width else Constraints.Infinity, maxHeight = constraints.maxHeight),
        )
        val actionsPlaceable = actions.measure(
            Constraints(
                minWidth = if (bounded) width else 0,
                maxWidth = if (bounded) width else Constraints.Infinity,
                maxHeight = constraints.maxHeight,
            ),
        )
        val layoutWidth = if (bounded) width else maxOf(leadingPlaceable.width, actionsPlaceable.width)
        val totalHeight = leadingPlaceable.height + gap + actionsPlaceable.height
        return layout(constraints.constrainWidth(layoutWidth), constraints.constrainHeight(totalHeight)) {
            leadingPlaceable.placeRelative(0, 0)
            actionsPlaceable.placeRelative(0, leadingPlaceable.height + gap)
        }
    }

    /** One row only while the summary stays calm in it: whole on one line, or wrapped in at least half of the bar. */
    private fun fitsBeside(actions: Int, leadingMin: Int, leadingWhole: Int, width: Int): Boolean =
        actions.toLong() + gap + maxOf(leadingMin, minOf(leadingWhole, width / 2)) <= width

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width, min = true)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width, min = false)

    private fun IntrinsicMeasureScope.intrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int, min: Boolean): Int {
        val leading = measurables.firstOrNull { it.barPart() == BarPart.Leading }
        val actions = measurables.first { it.barPart() == BarPart.Actions }
        fun heightOf(measurable: IntrinsicMeasurable, w: Int): Int =
            if (min) measurable.minIntrinsicHeight(w) else measurable.maxIntrinsicHeight(w)
        if (leading == null) return heightOf(actions, width)
        val actionsNatural = actions.maxIntrinsicWidth(0)
        val leadingMin = leading.minIntrinsicWidth(0)
        val inline = width == Constraints.Infinity || fitsBeside(actionsNatural, leadingMin, leading.maxIntrinsicWidth(0), width)
        if (!inline) return heightOf(leading, width) + gap + heightOf(actions, width)
        val leadingRoom = if (width == Constraints.Infinity) Constraints.Infinity else (width - actionsNatural - gap).coerceAtLeast(0)
        return maxOf(heightOf(leading, leadingRoom), heightOf(actions, width))
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val leading = measurables.firstOrNull { it.barPart() == BarPart.Leading }
        val actions = measurables.first { it.barPart() == BarPart.Actions }
        val actionsMin = actions.minIntrinsicWidth(height)
        if (leading == null) return actionsMin
        return maxOf(leading.minIntrinsicWidth(height), actionsMin)
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val leading = measurables.firstOrNull { it.barPart() == BarPart.Leading }
        val actions = measurables.first { it.barPart() == BarPart.Actions }
        val actionsMax = actions.maxIntrinsicWidth(height)
        if (leading == null) return actionsMax
        return leading.maxIntrinsicWidth(height) + gap + actionsMax
    }
}

@Preview
@Composable
private fun WeaveBottomActionBarPreview() {
    WeavePreview {
        WeaveBottomActionBar(
            leading = {
                Column {
                    WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    WeaveAmountText(1_299_00, "INR")
                }
            },
            actions = { WeaveButton("Pay", onClick = {}) },
        )
    }
}
