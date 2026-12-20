package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.VerticalAlignmentLine
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/** Where an item sits in a [WeaveGroupLayout]. */
public enum class WeaveGroupPosition { Single, Top, Middle, Bottom }

/** What separates the items of a [WeaveGroupLayout]. */
public enum class WeaveGroupSeparator {
    /** A thin gap of the ground behind the group: each item is its own card (iOS-style settings). */
    Gap,

    /** One continuous card with a hairline `divider` between items. */
    Divider,
}

/** The position of the item being composed in a [WeaveGroupLayout]; null outside a group. */
public val LocalGroupPosition: ProvidableCompositionLocal<WeaveGroupPosition?> = staticCompositionLocalOf { null }

/**
 * The vertical line where a row's text starts, in the row's own coordinates. A group reads this line while measuring
 * the row below a divider and starts that divider at the line, so a row with a leading icon, avatar or checkbox lines
 * its group's dividers up with its text. In a right-to-left layout the line is the text's right edge.
 *
 * [WeaveListRow] and [WeaveSkeletonRow] provide it themselves. A hand-built row can provide it with
 * `Modifier.layout`, reporting the start edge of its text column:
 *
 * ```
 * Row(Modifier.layout { measurable, constraints ->
 *     val row = measurable.measure(constraints)
 *     val line = if (layoutDirection == LayoutDirection.Rtl) row.width else 0
 *     layout(row.width, row.height, mapOf(WeaveTextStartLine to line)) { row.place(0, 0) }
 * }) { ... }
 * ```
 *
 * Without a line a group draws the divider `space4` from the start edge.
 */
public val WeaveTextStartLine: VerticalAlignmentLine = VerticalAlignmentLine { a, b -> minOf(a, b) }

/** Declares a [WeaveGroupLayout]'s items. Conditional items are fine: positions follow what is declared. */
public interface WeaveGroupScope {
    /** One item; [key] keeps its state when items before it come and go. */
    public fun item(key: Any? = null, content: @Composable () -> Unit)

    /**
     * An item that comes and goes with [visible] (a row shown only while a switch is on): it and the
     * separator above it expand and collapse together with `Weave.motion.expandCollapse()`, instead of
     * popping in. Give it a [key] when items before it are conditional too.
     */
    public fun animatedItem(visible: Boolean, key: Any? = null, content: @Composable () -> Unit) {
        if (visible) item(key, content)
    }
}

private class GroupItem(val key: Any?, val visible: Boolean?, val content: @Composable () -> Unit)

private class GroupItems : WeaveGroupScope {
    val items = mutableListOf<GroupItem>()
    override fun item(key: Any?, content: @Composable () -> Unit) {
        items += GroupItem(key, null, content)
    }
    override fun animatedItem(visible: Boolean, key: Any?, content: @Composable () -> Unit) {
        items += GroupItem(key, visible, content)
    }
}

/**
 * Grouped items (settings rows, grouped cards) on the theme's surface. A divider group clips its outer corners
 * once (`Weave.shapes.container`) and draws one outline and inset hairlines; a gap group draws each item as a
 * separate card with its own full corners and outline, `space2` apart. Each item draws its wash in
 * [weaveItemShape] and knows its [LocalGroupPosition].
 *
 * @param modifier applied to the group.
 * @param separator a gap between items, or hairline dividers; null uses the theme's (dividers under Borders,
 *   gaps otherwise).
 * @param dividerInset start inset of dividers; `Dp.Unspecified` (the default) starts each divider at the text start
 *   of the row below it, falling back to `space4` when that row provides no [WeaveTextStartLine]. Pass a value to
 *   force one.
 * @param content the items: `item { WeaveListRow(…) }`.
 */
@WeaveChanged("0.5.0", "Default separator follows the theme (dividers under Borders, gaps otherwise), each divider aligns with the text start of the row below it automatically unless dividerInset is set, and a gap group draws separate cards at space2 apart with full corners.")
@Composable
public fun WeaveGroupLayout(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator? = null,
    dividerInset: Dp = Dp.Unspecified,
    content: WeaveGroupScope.() -> Unit,
) {
    val items = GroupItems().apply(content).items
    val colors = Weave.colors
    val container = Weave.shapes.container
    val bordered = Weave.style.elevation == WeaveElevation.Borders
    val sep = separator ?: if (bordered) WeaveGroupSeparator.Divider else WeaveGroupSeparator.Gap
    val isGap = sep == WeaveGroupSeparator.Gap
    val gap = Weave.space.space2
    val (enter, exit) = Weave.motion.expandCollapse()
    // Positions count the items that are (or are becoming) visible; one on its way out keeps Middle.
    val shown = items.filter { it.visible != false }
    val outerBorder = if (bordered && !isGap) {
        Modifier.groupBorder(container, colors.border, drawTop = true, drawBottom = true)
    } else {
        Modifier
    }
    val groupModifier = if (isGap) Modifier else Modifier.clip(container).then(outerBorder)
    Column(modifier.fillMaxWidth().then(groupModifier)) {
        items.forEachIndexed { i, item ->
            key(item.key ?: i) {
                val at = shown.indexOf(item)
                val pos = if (at < 0) WeaveGroupPosition.Middle else position(at, shown.size)
                val itemPos = if (isGap) WeaveGroupPosition.Single else pos
                // A separator sits above an item only when something visible is above it.
                val separated = items.subList(0, i).any { it.visible != false }
                val cardModifier = Modifier
                    .fillMaxWidth()
                    .then(if (isGap) Modifier.clip(container) else Modifier)
                    .then(if (isGap) Modifier.background(colors.surface) else Modifier)
                    .then(if (isGap && bordered) Modifier.groupBorder(container, colors.border, drawTop = true, drawBottom = true) else Modifier)
                val row: @Composable () -> Unit = {
                    GroupItemStack(cardModifier) {
                        CompositionLocalProvider(LocalGroupPosition provides itemPos) { item.content() }
                    }
                }
                val body: @Composable () -> Unit = {
                    if (isGap) {
                        Column {
                            if (separated) Spacer(Modifier.height(gap))
                            row()
                        }
                    } else {
                        WeaveGroupItemLayout(
                            showDivider = separated,
                            modifier = Modifier.background(colors.surface),
                            dividerInset = dividerInset,
                        ) { row() }
                    }
                }
                val visible = item.visible
                if (visible == null) body() else AnimatedVisibility(visible, enter = enter, exit = exit, label = "weave-group-item") { body() }
            }
        }
    }
}

/**
 * One item of a divider group: the hairline above the row and then the row itself. The content is stacked vertically
 * (a row may emit more than one layout, such as a row with a menu, dialog or sheet, or several rows); all of it is
 * measured, and the divider starts at [WeaveTextStartLine] read from the topmost part that provides one (mirrored in
 * right-to-left layouts so it starts at the text's right edge), or at [dividerInset] when given, or at `space4` when
 * no part provides a line. The divider runs from there to the group's end edge.
 *
 * Both [WeaveGroupLayout] and [weaveGroup] use this layout, so a group and a lazy group align their dividers the
 * same way with no state between rows.
 *
 * @param showDivider true draws the hairline above the row; false draws only the row.
 * @param modifier applied to the item.
 * @param dividerInset explicit start inset of the divider; `Dp.Unspecified` reads the row's line.
 * @param content the row.
 */
@Composable
public fun WeaveGroupItemLayout(
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    dividerInset: Dp = Dp.Unspecified,
    content: @Composable () -> Unit,
) {
    val dividerColor = Weave.colors.divider
    val hairline = Weave.stroke.hairline
    val fallbackInset = Weave.space.space4
    Layout(
        content = {
            if (showDivider) {
                Box(Modifier.fillMaxWidth().height(hairline).background(dividerColor))
            }
            GroupItemStack(content = content)
        },
        modifier = modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val dividerPx = if (showDivider) hairline.roundToPx() else 0
        val rowConstraints = if (constraints.hasBoundedHeight) {
            val maxHeight = (constraints.maxHeight - dividerPx).coerceAtLeast(0)
            constraints.copy(minHeight = minOf(constraints.minHeight, maxHeight), maxHeight = maxHeight)
        } else {
            constraints
        }
        val row = measurables.last().measure(rowConstraints)
        val rtl = layoutDirection == LayoutDirection.Rtl
        val line = row[WeaveTextStartLine]
        val startOffset = when {
            dividerInset != Dp.Unspecified -> dividerInset.roundToPx()
            line == AlignmentLine.Unspecified -> fallbackInset.roundToPx()
            rtl -> row.width - line
            else -> line
        }.coerceIn(0, row.width)
        val dividerWidth = (row.width - startOffset).coerceAtLeast(0)
        val divider = if (showDivider) {
            measurables.first().measure(Constraints.fixed(dividerWidth, dividerPx))
        } else {
            null
        }
        layout(row.width, row.height + dividerPx) {
            divider?.place(if (rtl) 0 else startOffset, 0)
            row.place(0, dividerPx)
        }
    }
}

/**
 * Stacks content vertically like a Column (several children, or none), and passes on the [WeaveTextStartLine] of the
 * topmost child that provides one. Empty popup placeholders and other children without a line are skipped, so a row
 * followed by a menu still tells the group where its text starts.
 */
@Composable
private fun GroupItemStack(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(modifier = modifier, content = content) { measurables, constraints ->
        var remaining = constraints.maxHeight
        val placeables = measurables.map { measurable ->
            val childConstraints = if (remaining == Constraints.Infinity) {
                constraints.copy(minWidth = 0, minHeight = 0)
            } else {
                constraints.copy(minWidth = 0, minHeight = 0, maxHeight = remaining)
            }
            measurable.measure(childConstraints).also {
                if (remaining != Constraints.Infinity) remaining = (remaining - it.height).coerceAtLeast(0)
            }
        }
        val width = (placeables.maxOfOrNull { it.width } ?: 0).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = placeables.sumOf { it.height }.coerceIn(constraints.minHeight, constraints.maxHeight)
        val line = placeables.firstNotNullOfOrNull { placeable ->
            placeable[WeaveTextStartLine].takeIf { it != AlignmentLine.Unspecified }
        }
        val alignmentLines = if (line != null) mapOf<AlignmentLine, Int>(WeaveTextStartLine to line) else emptyMap()
        layout(width, height, alignmentLines) {
            var y = 0
            for (placeable in placeables) {
                placeable.placeRelative(0, y)
                y += placeable.height
            }
        }
    }
}

/** Draws a single-pixel inset border over content using the exact same arc/line geometry as `WeaveLazyGroup`. */
private fun Modifier.groupBorder(shape: CornerBasedShape, color: Color, drawTop: Boolean, drawBottom: Boolean): Modifier = drawWithContent {
    drawContent()
    val stroke = 1f
    val half = stroke / 2f
    val w = size.width
    val h = size.height
    val maxR = minOf(w, h) / 2f
    val box = Size(w, h)
    val rtl = layoutDirection == LayoutDirection.Rtl
    val rTS = shape.topStart.toPx(box, this).coerceAtMost(maxR)
    val rTE = shape.topEnd.toPx(box, this).coerceAtMost(maxR)
    val rBS = shape.bottomStart.toPx(box, this).coerceAtMost(maxR)
    val rBE = shape.bottomEnd.toPx(box, this).coerceAtMost(maxR)
    val rTL = if (rtl) rTE else rTS
    val rTR = if (rtl) rTS else rTE
    val rBL = if (rtl) rBE else rBS
    val rBR = if (rtl) rBS else rBE
    drawGroupOutline(color, w, h, half, rTL, rTR, rBL, rBR, drawTop, drawBottom, Stroke(stroke))
}

private fun DrawScope.drawGroupOutline(
    color: Color,
    w: Float,
    h: Float,
    half: Float,
    rTL: Float,
    rTR: Float,
    rBL: Float,
    rBR: Float,
    drawTop: Boolean,
    drawBottom: Boolean,
    line: Stroke,
) {
    val sw = line.width
    val leftTop = if (drawTop) rTL else 0f
    val rightTop = if (drawTop) rTR else 0f
    val leftBottom = if (drawBottom) rBL else 0f
    val rightBottom = if (drawBottom) rBR else 0f
    drawLine(color, Offset(half, leftTop), Offset(half, h - leftBottom), strokeWidth = sw)
    drawLine(color, Offset(w - half, rightTop), Offset(w - half, h - rightBottom), strokeWidth = sw)
    if (drawTop) {
        if (rTL > half) drawArc(color, 180f, 90f, false, Offset(half, half), Size((rTL - half) * 2f, (rTL - half) * 2f), style = line)
        if (rTR > half) drawArc(color, 270f, 90f, false, Offset(w - rTR * 2f + half, half), Size((rTR - half) * 2f, (rTR - half) * 2f), style = line)
        drawLine(color, Offset(rTL, half), Offset(w - rTR, half), strokeWidth = sw)
    }
    if (drawBottom) {
        if (rBL > half) drawArc(color, 90f, 90f, false, Offset(half, h - rBL * 2f + half), Size((rBL - half) * 2f, (rBL - half) * 2f), style = line)
        if (rBR > half) drawArc(color, 0f, 90f, false, Offset(w - rBR * 2f + half, h - rBR * 2f + half), Size((rBR - half) * 2f, (rBR - half) * 2f), style = line)
        drawLine(color, Offset(rBL, h - half), Offset(w - rBR, h - half), strokeWidth = sw)
    }
}

private fun position(index: Int, count: Int): WeaveGroupPosition = when {
    count == 1 -> WeaveGroupPosition.Single
    index == 0 -> WeaveGroupPosition.Top
    index == count - 1 -> WeaveGroupPosition.Bottom
    else -> WeaveGroupPosition.Middle
}

/**
 * The shape an item draws its wash in: its corners follow the group's outer corners inside a [WeaveGroupLayout]
 * (`control` radius, clipped by the group's `container` shape), [standalone] outside one.
 */
@Composable
@ReadOnlyComposable
public fun weaveItemShape(standalone: Shape = Weave.shapes.control): Shape {
    val pos = LocalGroupPosition.current ?: return standalone
    val control = Weave.shapes.control
    return when (pos) {
        WeaveGroupPosition.Single -> control
        WeaveGroupPosition.Top -> RoundedCornerShape(
            topStart = control.topStart, topEnd = control.topEnd,
            bottomStart = CornerSize(0f), bottomEnd = CornerSize(0f),
        )
        WeaveGroupPosition.Bottom -> RoundedCornerShape(
            topStart = CornerSize(0f), topEnd = CornerSize(0f),
            bottomStart = control.bottomStart, bottomEnd = control.bottomEnd,
        )
        WeaveGroupPosition.Middle -> RectangleShape
    }
}
