package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
 * @param dividerInset start inset of dividers, `space4` by default so the line starts under the text.
 * @param content the items: `item { WeaveListRow(…) }`.
 */
@WeaveChanged("0.5.0", "Default separator follows the theme (dividers under Borders), divider inset defaults to space4, and a gap group draws separate cards at space2 apart with full corners.")
@Composable
public fun WeaveGroupLayout(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator? = null,
    dividerInset: Dp = Weave.space.space4,
    content: WeaveGroupScope.() -> Unit,
) {
    val items = GroupItems().apply(content).items
    val colors = Weave.colors
    val container = Weave.shapes.container
    val bordered = Weave.style.elevation == WeaveElevation.Borders
    val sep = separator ?: if (bordered) WeaveGroupSeparator.Divider else WeaveGroupSeparator.Gap
    val inset = if (dividerInset == Dp.Unspecified) Weave.space.space4 else dividerInset
    val isGap = sep == WeaveGroupSeparator.Gap
    val hairline = Weave.stroke.hairline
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
                val cardModifier = if (isGap) {
                    Modifier.clip(container)
                        .background(colors.surface)
                        .then(if (bordered) Modifier.groupBorder(container, colors.border, drawTop = true, drawBottom = true) else Modifier)
                } else {
                    Modifier.fillMaxWidth().background(colors.surface)
                }
                val body: @Composable () -> Unit = {
                    Column {
                        if (separated) {
                            when (sep) {
                                WeaveGroupSeparator.Gap -> Spacer(Modifier.height(gap))
                                WeaveGroupSeparator.Divider -> Box(Modifier.fillMaxWidth().background(colors.surface)) {
                                    Spacer(Modifier.padding(start = inset).fillMaxWidth().height(hairline).background(colors.divider))
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().then(cardModifier)) {
                            CompositionLocalProvider(LocalGroupPosition provides itemPos) { item.content() }
                        }
                    }
                }
                val visible = item.visible
                if (visible == null) body() else AnimatedVisibility(visible, enter = enter, exit = exit, label = "weave-group-item") { body() }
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
