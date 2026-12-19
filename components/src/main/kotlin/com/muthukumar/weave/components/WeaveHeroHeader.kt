package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Measured
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.getTextLayoutResult
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveHeading
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** How a [WeaveHeroHeader] lines its title block up. */
public enum class WeaveHeroAlignment {
    /** Everything starts at the start edge; on Medium and wider windows the stats stand at the end of the title block. */
    Start,

    /** Everything is centred, stats and actions included, on every window. */
    Center,
}

/** One figure of a [WeaveHeroHeader]: a value over its label, tappable when [onClick] is set. */
@Immutable
public data class WeaveHeroStat(val label: String, val value: String, val onClick: (() -> Unit)? = null)

/**
 * The top of a detail or profile screen: an optional cover band, a leading avatar or tile overlapping it,
 * a title, supporting words, figures and actions. Every slot is optional and a missing slot takes no
 * room; a slot that arrives or leaves later opens and closes with the theme's motion.
 *
 * With [media], [leading] overlaps the cover's bottom edge by half, with the gap between them cut out of
 * the cover — never a painted ring — so it shows whatever the cover is. Without [media], [leading]
 * simply stands at the top. The title is a heading in the display style when it fits on one line, otherwise
 * in the headline style, wrapping to at most three lines; it never pushes [leading] out. Stats are figures over captions, said as one node each
 * ("Followers, 1,24,500") and buttons only when they are tappable; at double text size or on a narrow
 * window they wrap, whole, to their own rows. Actions wrap under each other rather than shrinking.
 *
 * [alignment] `Start` lines everything from the start edge and, on Medium and wider windows, puts the
 * stats at the end of the title block (beside a wide leading where there is room); `Center` centres the
 * leading, the words, the stats and the actions on every window. The leading and the title share a row
 * on Medium and wider only when there is no cover and the title still has room to breathe.
 *
 * The header adds no status-bar padding and no connection to a top bar: an app that runs the cover under
 * the status bar insets its own scrolling content (for example with the scaffold's top insets), and an
 * app that wants the collapse puts the header in the scrolling content under its `WeaveTopBar` with a
 * scroll behaviour, so the bar picks the title up as the header scrolls away.
 *
 * TalkBack reads, in order: the title (a heading), the subtitle, the meta line, each stat as
 * "label, value", then the actions. The cover is not announced unless the app describes its picture.
 *
 * @param title the heading, in the display style when it fits on one line and the headline style otherwise, at most three lines.
 * @param modifier applied to the header.
 * @param subtitle supporting words under the title, in the callout style; null shows nothing.
 * @param meta a small line under the subtitle (chips, a status dot, an amount); null shows nothing.
 * @param leading an avatar, icon tile or logo. With [media] it overlaps the cover's bottom edge by half;
 *   without, it stands at the top (or beside the title on Medium and wider windows).
 * @param media a cover band across the top, at the `mediaRatio` shape; describe its picture yourself if
 *   it should be announced, or pass a decorative picture that says nothing.
 * @param stats the figures under the meta line, two to four usual; empty leaves no row.
 * @param actions a row of actions under the stats (a follow toggle, a message button); they wrap.
 * @param alignment how the leading, the words, the stats and the actions line up.
 */
@WeaveComponent(
    WeaveCategory.Layout,
    since = "0.2.0",
    keywords = ["hero", "header", "profile", "cover", "stats", "follow", "detail"],
)
@Composable
public fun WeaveHeroHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    meta: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    media: (@Composable () -> Unit)? = null,
    stats: List<WeaveHeroStat> = emptyList(),
    actions: (@Composable RowScope.() -> Unit)? = null,
    alignment: WeaveHeroAlignment = WeaveHeroAlignment.Start,
) {
    val centered = alignment == WeaveHeroAlignment.Center

    // The last slot of each kind stays drawn while it closes, so nothing changes to nothing mid-motion.
    val mediaHolder = remember { SlotHolder() }
    if (media != null) mediaHolder.current = media
    val leadingHolder = remember { SlotHolder() }
    if (leading != null) leadingHolder.current = leading
    val statsHolder = remember { StatsHolder(stats) }
    if (stats.isNotEmpty()) statsHolder.current = stats
    val actionsHolder = remember { ActionsHolder() }
    if (actions != null) actionsHolder.current = actions

    val cut = remember { MediaCut() }
    val leadingDrawing = rememberGraphicsLayer()
    val (enter, exit) = Weave.motion.expandCollapse()

    Layout(
        modifier = modifier,
        measurePolicy = rememberHeroHeaderMeasurePolicy(centered = centered, cut = cut),
        content = {
            // Each animated slot sits in its own box, so the layout always has its five children to measure:
            // a settled-invisible AnimatedVisibility emits no measurable of its own.
            Box {
                AnimatedVisibility(media != null, enter = enter, exit = exit, label = "weave-hero-media") {
                    Box(Modifier.fillMaxSize().heroMediaCut(cut, leadingDrawing)) { mediaHolder.current?.invoke() }
                }
            }
            Box(Modifier.heroLeadingDrawing(leadingDrawing)) {
                AnimatedVisibility(leading != null, enter = enter, exit = exit, label = "weave-hero-leading") {
                    leadingHolder.current?.invoke()
                }
            }
            HeroTitleBlock(title, subtitle, meta, centered)
            Box {
                AnimatedVisibility(stats.isNotEmpty(), enter = enter, exit = exit, label = "weave-hero-stats") {
                    HeroStats(statsHolder.current, centered)
                }
            }
            Box {
                AnimatedVisibility(actions != null, enter = enter, exit = exit, label = "weave-hero-actions") {
                    actionsHolder.current?.let { HeroActions(it, centered) }
                }
            }
        },
    )
}

/**
 * The one placement layout behind [WeaveHeroHeader] and [WeaveSkeletonHeader]: five slots in order — media,
 * leading, title block, stats, actions. Fills the available width and gives each slot the hero's insets, gaps
 * and wrap rules on Compact and wider windows; writes [MediaCut] where the needed cover meets the leading.
 */
@Composable
internal fun rememberHeroHeaderMeasurePolicy(centered: Boolean, cut: MediaCut): MeasurePolicy {
    val isMedium = Weave.window.width != WeaveWidthClass.Compact
    val gutter = Weave.space.screenGutter
    val gapAfterLeading = Weave.space.space3
    val gapAfterMedia = Weave.space.space4
    val gapRow = Weave.space.space4
    val gapBeforeStats = Weave.space.space4
    val gapBeforeActions = Weave.space.space4
    val minTitleWidth = Weave.space.space18 * 3
    val cutGap = Weave.stroke.emphasis
    val mediaRatio = Weave.metrics.mediaRatio
    return remember(
        centered,
        cut,
        isMedium,
        gutter,
        gapAfterLeading,
        gapAfterMedia,
        gapRow,
        gapBeforeStats,
        gapBeforeActions,
        minTitleWidth,
        cutGap,
        mediaRatio,
    ) {
        MeasurePolicy { measurables, constraints ->
            var available = constraints.maxWidth
            if (available == Constraints.Infinity) {
                available = maxOf(measurables[TITLE_BLOCK].maxIntrinsicWidth(Constraints.Infinity), constraints.minWidth)
            }
            val gutterPx = gutter.roundToPx()
            val contentWidth = (available - gutterPx * 2).coerceAtLeast(0)
            val bandHeight = (available / mediaRatio).roundToInt()

            val mediaPlaceable = measurables[MEDIA].measure(
                Constraints(minWidth = available, maxWidth = available, minHeight = 0, maxHeight = bandHeight),
            )
            val leadingPlaceable = measurables[LEADING].measure(
                Constraints(minWidth = 0, maxWidth = available, minHeight = 0, maxHeight = Constraints.Infinity),
            )
            val packedStatsWidth = measurables[STATS].maxIntrinsicWidth(Constraints.Infinity)
            val packedStatsHeight = if (packedStatsWidth > 0) measurables[STATS].maxIntrinsicHeight(packedStatsWidth) else 0

            val hasMedia = mediaPlaceable.height > 0
            val hasLeading = leadingPlaceable.height > 0
            val hasStats = packedStatsHeight > 0 && packedStatsWidth > 0
            val gapRowPx = gapRow.roundToPx()
            val leadingBeside = isMedium && !centered && !hasMedia && hasLeading
            val statsCandidate = isMedium && !centered && hasStats
            val besideTitleWidth = contentWidth -
                (if (leadingBeside) leadingPlaceable.width + gapRowPx else 0) -
                (if (statsCandidate) packedStatsWidth + gapRowPx else 0)
            val statsBeside = statsCandidate && besideTitleWidth >= minTitleWidth.roundToPx()

            val titleWidth = when {
                leadingBeside && statsBeside -> besideTitleWidth
                leadingBeside -> contentWidth - leadingPlaceable.width - gapRowPx
                statsBeside -> contentWidth - packedStatsWidth - gapRowPx
                else -> contentWidth
            }.coerceAtLeast(0)
            val titlePlaceable = measurables[TITLE_BLOCK].measure(
                Constraints(minWidth = 0, maxWidth = titleWidth, minHeight = 0, maxHeight = Constraints.Infinity),
            )
            val statsWidth = if (statsBeside) packedStatsWidth else contentWidth
            val statsPlaceable = measurables[STATS].measure(
                Constraints(minWidth = 0, maxWidth = statsWidth, minHeight = 0, maxHeight = Constraints.Infinity),
            )
            val actionsPlaceable = measurables[ACTIONS].measure(
                Constraints(minWidth = 0, maxWidth = contentWidth, minHeight = 0, maxHeight = Constraints.Infinity),
            )

            val mediaHeight = mediaPlaceable.height
            val leadingWidth = leadingPlaceable.width
            val leadingHeight = leadingPlaceable.height
            // A gap is never taller than what it belongs to, so a slot that opens or closes brings its gap along smoothly.
            fun gapFor(gap: Dp, slot: Int) = minOf(gap.roundToPx(), slot)
            val leadingOverlap = minOf(leadingHeight / 2, mediaHeight)
            var leadingX = gutterPx
            var leadingY = mediaHeight
            var titleX = gutterPx
            var titleY: Int
            if (hasMedia && hasLeading) {
                leadingX = if (centered) (available - leadingWidth) / 2 else gutterPx
                leadingY = mediaHeight - leadingOverlap
                titleY = leadingY + leadingHeight + gapFor(gapAfterLeading, leadingHeight)
            } else if (leadingBeside) {
                leadingX = gutterPx
                leadingY = 0
                titleX = gutterPx + leadingWidth + gapRowPx
                titleY = 0
            } else if (hasLeading) {
                leadingX = if (centered) (available - leadingWidth) / 2 else gutterPx
                titleY = mediaHeight + leadingHeight + gapFor(gapAfterLeading, leadingHeight)
            } else {
                titleY = mediaHeight + gapFor(gapAfterMedia, mediaHeight)
            }

            var bottom = 0
            val placements = mutableListOf<Triple<Placeable, Int, Int>>()
            fun place(placeable: Placeable, x: Int, y: Int) {
                placements += Triple(placeable, x, y)
                bottom = maxOf(bottom, y + placeable.height)
            }
            place(mediaPlaceable, 0, 0)
            if (hasLeading) place(leadingPlaceable, leadingX, leadingY)

            cut.active = hasMedia && hasLeading
            if (cut.active) {
                cut.x = (if (layoutDirection == LayoutDirection.Rtl) available - leadingX - leadingWidth else leadingX).toFloat()
                cut.y = leadingY.toFloat()
                cut.gap = cutGap.roundToPx().toFloat()
            }

            place(titlePlaceable, titleX, titleY)
            val titleBottom = titleY + titlePlaceable.height
            val besideBottom = if (leadingBeside) maxOf(titleBottom, leadingHeight) else titleBottom

            val statsX: Int
            val statsY: Int
            if (statsBeside) {
                statsX = available - gutterPx - statsPlaceable.width
                statsY = titleY
            } else {
                statsX = gutterPx
                statsY = besideBottom + gapFor(gapBeforeStats, statsPlaceable.height)
            }
            if (statsPlaceable.height > 0) place(statsPlaceable, statsX, statsY)
            val statsBottom = if (statsPlaceable.height > 0) statsY + statsPlaceable.height else besideBottom

            if (actionsPlaceable.height > 0) {
                val base = if (statsPlaceable.height > 0) statsBottom else besideBottom
                place(actionsPlaceable, gutterPx, base + gapFor(gapBeforeActions, actionsPlaceable.height))
            }

            val width = available.coerceIn(constraints.minWidth, if (constraints.maxWidth == Constraints.Infinity) available else constraints.maxWidth)
            val height = bottom.coerceIn(constraints.minHeight, if (constraints.maxHeight == Constraints.Infinity) bottom else constraints.maxHeight)
            layout(width, height) {
                for ((placeable, x, y) in placements) placeable.placeRelative(x, y)
            }
        }
    }
}

/** The title block: the heading, its subtitle and its meta line, opening and closing with motion. */
@Composable
private fun HeroTitleBlock(
    title: String,
    subtitle: String?,
    meta: (@Composable () -> Unit)?,
    centered: Boolean,
) {
    val metaHolder = remember { SlotHolder() }
    if (meta != null) metaHolder.current = meta
    val (enter, exit) = Weave.motion.expandCollapse()
    val textAlign = if (centered) TextAlign.Center else null
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        HeroTitleText(title, textAlign)
        WeaveVisible(subtitle) { text ->
            WeaveText(
                text,
                Modifier.padding(top = Weave.space.space1),
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
                maxLines = 2,
                textAlign = textAlign,
            )
        }
        AnimatedVisibility(meta != null, enter = enter, exit = exit, label = "weave-hero-meta") {
            Box(Modifier.padding(top = Weave.space.space2)) { metaHolder.current?.invoke() }
        }
    }
}

/**
 * The title in display when one line fits the measured width, otherwise headline. A [TextMeasurer] lays it out into
 * snapshot state, so a new title or width redraws at once, and the full available width aligns it for centre and
 * right-to-left text. Intrinsic sizes are measured without subcomposing.
 */
@Composable
private fun HeroTitleText(title: String, textAlign: TextAlign?) {
    val display = Weave.type.display
    val headline = Weave.type.headline
    val measurer = rememberTextMeasurer()
    val direction = LocalLayoutDirection.current
    val color = animateWeaveColor(Weave.contentColor)
    val last = remember { mutableStateOf<TextLayoutResult?>(null) }
    val displayFit = remember(title, display, measurer, direction) {
        val measured = measurer.measure(AnnotatedString(title), style = display, softWrap = false, layoutDirection = direction)
        (measured.lineCount == 1) to measured.size.width
    }
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .weaveHeading()
            .semantics {
                this[SemanticsProperties.Text] = listOf(AnnotatedString(title))
                getTextLayoutResult { out ->
                    last.value?.let { out += it }
                    true
                }
            }
            .drawBehind { last.value?.let { drawText(it, color = color.value) } },
        content = {},
        measurePolicy = object : MeasurePolicy {
            override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
                val fits = displayFit.first && (!constraints.hasBoundedWidth || displayFit.second <= constraints.maxWidth)
                val style = (if (fits) display else headline).let { if (textAlign == null) it else it.copy(textAlign = textAlign) }
                val result = measurer.measure(
                    text = AnnotatedString(title),
                    style = style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 3,
                    // Lay the text out across the full width so its alignment (centre, or start in right-to-left) lines the ink up.
                    constraints = if (constraints.hasBoundedWidth) {
                        Constraints(minWidth = constraints.maxWidth, maxWidth = constraints.maxWidth)
                    } else {
                        Constraints()
                    },
                    layoutDirection = direction,
                )
                if (last.value?.layoutInput != result.layoutInput || last.value?.size != result.size) last.value = result
                val width = if (constraints.hasBoundedWidth) constraints.maxWidth else result.size.width
                val height = result.size.height.coerceIn(constraints.minHeight, if (constraints.maxHeight == Constraints.Infinity) result.size.height else constraints.maxHeight)
                return layout(width, height) {}
            }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
                val measured = measurer.measure(AnnotatedString(title), style = headline, layoutDirection = direction)
                return measured.size.width
            }

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
                val measured = measurer.measure(AnnotatedString(title), style = display, maxLines = 1, softWrap = false, layoutDirection = direction)
                return measured.size.width
            }

            override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
                val fits = displayFit.first && (width == Constraints.Infinity || displayFit.second <= width)
                val measured = measurer.measure(
                    AnnotatedString(title),
                    style = if (fits) display else headline,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 3,
                    constraints = if (width == Constraints.Infinity) Constraints() else Constraints(maxWidth = width),
                    layoutDirection = direction,
                )
                return measured.size.height
            }

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
                minIntrinsicHeight(measurables, width)
        },
    )
}

/**
 * The figures: packed onto rows that fit the width, each stat at least its own words wide and sharing
 * what is left evenly, so a long number at double text wraps whole to a row of its own — never cut,
 * never squeezed into its neighbour.
 */
@Composable
private fun HeroStats(stats: List<WeaveHeroStat>, centered: Boolean) {
    val gapX = Weave.space.space4
    val gapY = Weave.space.space4
    val policy = object : MeasurePolicy {
        private fun packRows(widths: List<Int>, targetWidth: Int, gapXPx: Int): List<List<Int>> {
            val rows = mutableListOf<MutableList<Int>>()
            var rowWidth = 0
            for ((index, width) in widths.withIndex()) {
                if (rows.isEmpty()) rows += mutableListOf<Int>()
                val currentRow = rows.last()
                val needed = if (currentRow.isEmpty()) width else rowWidth + gapXPx + width
                if (currentRow.isEmpty() || needed <= targetWidth) {
                    currentRow += index
                    rowWidth = needed
                } else {
                    rows += mutableListOf(index)
                    rowWidth = width
                }
            }
            return rows
        }

        override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
            val widths = measurables.map { it.minIntrinsicWidth(height) }
            return if (widths.isEmpty()) 0 else widths.sum() + gapX.roundToPx() * (widths.size - 1)
        }

        override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
            val widths = measurables.map { it.maxIntrinsicWidth(height) }
            return if (widths.isEmpty()) 0 else widths.sum() + gapX.roundToPx() * (widths.size - 1)
        }

        override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
            packedHeight(measurables, width, min = true)

        override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
            packedHeight(measurables, width, min = false)

        private fun IntrinsicMeasureScope.packedHeight(
            measurables: List<IntrinsicMeasurable>,
            width: Int,
            min: Boolean,
        ): Int {
            if (measurables.isEmpty()) return 0
            val widths = measurables.map { if (min) it.minIntrinsicWidth(Constraints.Infinity) else it.maxIntrinsicWidth(Constraints.Infinity) }
            val target = if (width == Constraints.Infinity) widths.sum() + gapX.roundToPx() * (widths.size - 1) else width
            val rows = packRows(widths, target, gapX.roundToPx())
            val heights = measurables.mapIndexed { index, measurable ->
                if (min) measurable.minIntrinsicHeight(widths[index]) else measurable.maxIntrinsicHeight(widths[index])
            }
            val rowHeights = rows.map { row -> row.maxOfOrNull { heights[it] } ?: 0 }
            return rowHeights.sum() + gapY.roundToPx() * (rows.size - 1)
        }

        override fun MeasureScope.measure(
            measurables: List<Measurable>,
            constraints: Constraints,
        ): MeasureResult {
            val gapXPx = gapX.roundToPx()
            val gapYPx = gapY.roundToPx()
            val intrinsicWidths = measurables.map { it.maxIntrinsicWidth(Constraints.Infinity) }
            val packedWidth = if (intrinsicWidths.isEmpty()) 0 else intrinsicWidths.sum() + gapXPx * (intrinsicWidths.size - 1)
            val targetWidth = if (constraints.maxWidth == Constraints.Infinity) {
                maxOf(packedWidth, constraints.minWidth)
            } else {
                constraints.maxWidth.coerceAtLeast(constraints.minWidth)
            }
            val rows = packRows(intrinsicWidths, targetWidth, gapXPx)
            val widths = IntArray(intrinsicWidths.size)
            for (row in rows) {
                val taken = row.sumOf { intrinsicWidths[it] } + gapXPx * (row.size - 1)
                val extra = (targetWidth - taken).coerceAtLeast(0)
                val each = if (row.isEmpty()) 0 else extra / row.size
                row.forEachIndexed { position, statIndex ->
                    val remainder = if (position == row.lastIndex) extra - each * row.size else 0
                    widths[statIndex] = intrinsicWidths[statIndex] + each + remainder
                }
            }
            val placeables = measurables.mapIndexed { index, measurable ->
                measurable.measure(
                    Constraints(minWidth = widths[index], maxWidth = widths[index], minHeight = 0, maxHeight = Constraints.Infinity),
                )
            }
            val rowHeights = rows.map { row -> row.maxOfOrNull { placeables[it].height } ?: 0 }
            val totalHeight = if (rows.isEmpty()) 0 else rowHeights.sum() + gapYPx * (rows.size - 1)
            val heightMax = if (constraints.maxHeight == Constraints.Infinity) totalHeight else constraints.maxHeight
            return layout(targetWidth, totalHeight.coerceIn(constraints.minHeight, heightMax)) {
                var y = 0
                rows.forEachIndexed { rowIndex, row ->
                    var x = 0
                    for (statIndex in row) {
                        placeables[statIndex].placeRelative(x, y)
                        x += widths[statIndex] + gapXPx
                    }
                    y += rowHeights[rowIndex] + gapYPx
                }
            }
        }
    }
    Layout(
        content = { for (stat in stats) HeroStatItem(stat, centered) },
        measurePolicy = policy,
    )
}

/** One figure: its value over its label, said once as "label, value", a button only when tappable. */
@Composable
private fun HeroStatItem(stat: WeaveHeroStat, centered: Boolean) {
    val spoken = listOf(stat.label, stat.value).filter { it.isNotBlank() }.joinToString(", ")
    val description = Modifier.semantics {
        if (spoken.isNotEmpty()) this[SemanticsProperties.ContentDescription] = listOf(spoken)
    }
    if (stat.onClick != null) {
        WeaveSurface(
            WeaveAction.Click(stat.onClick),
            WeaveIndication.TonalRipple,
            description.sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin),
            shape = Weave.shapes.container,
            contentAlignment = if (centered) Alignment.TopCenter else Alignment.TopStart,
        ) {
            HeroStatWords(stat, centered)
        }
    } else {
        Column(description) { HeroStatWords(stat, centered) }
    }
}

/** A stat's visible words. They say nothing themselves: the stat's one node already said them. */
@Composable
private fun HeroStatWords(stat: WeaveHeroStat, centered: Boolean) {
    val textAlign = if (centered) TextAlign.Center else null
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(Weave.space.space05),
    ) {
        WeaveText(
            stat.value,
            Modifier.clearAndSetSemantics { },
            style = Weave.type.figure,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
        )
        WeaveText(
            stat.label,
            Modifier.clearAndSetSemantics { },
            style = Weave.type.caption,
            color = Weave.colors.textSecondary,
            maxLines = 2,
            textAlign = textAlign,
        )
    }
}

/** The actions row: a wrapping row, so at double text the buttons step under each other whole. */
@Composable
private fun HeroActions(actions: @Composable RowScope.() -> Unit, centered: Boolean) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2, if (centered) Alignment.CenterHorizontally else Alignment.Start),
        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
    ) {
        val flow = this
        val row = object : RowScope {
            override fun Modifier.weight(weight: Float, fill: Boolean): Modifier = with(flow) { this@weight.weight(weight, fill) }
            override fun Modifier.align(alignment: Alignment.Vertical): Modifier = with(flow) { this@align.align(alignment) }
            override fun Modifier.alignBy(alignmentLine: HorizontalAlignmentLine): Modifier =
                with(flow) { this@alignBy.alignBy(alignmentLine) }
            override fun Modifier.alignBy(alignmentLineBlock: (Measured) -> Int): Modifier =
                with(flow) { this@alignBy.alignBy(alignmentLineBlock) }
            override fun Modifier.alignByBaseline(): Modifier = with(flow) { this@alignByBaseline.alignByBaseline() }
        }
        with(row) { actions() }
    }
}

/**
 * Cuts the leading's silhouette, grown by the gap, out of the cover under it, so the gap shows what lies under the
 * header rather than a painted ring. The silhouette is the leading's own drawing, moved by the gap in every direction:
 * round for an avatar, square for a tile. Its place is written by the header's layout and read here while drawing.
 */
internal fun Modifier.heroMediaCut(cut: MediaCut, leading: GraphicsLayer): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (cut.active) {
                val canvas = drawContext.canvas
                canvas.saveLayer(size.toRect(), cut.erase)
                for (step in 0 until CUT_STEPS) {
                    val angle = 2f * PI.toFloat() * step / CUT_STEPS
                    translate(cut.x + cut.gap * cos(angle), cut.y + cut.gap * sin(angle)) { drawLayer(leading) }
                }
                canvas.restore()
            }
        }

/** Directions the silhouette is moved in: enough for a smooth edge at the width of the gap. */
private const val CUT_STEPS: Int = 24

/** The last slot lambda drawn while a slot closes. */
private class SlotHolder {
    var current: (@Composable () -> Unit)? = null
}

/** The last actions slot drawn while it closes. */
private class ActionsHolder {
    var current: (@Composable RowScope.() -> Unit)? = null
}

/** The last stats drawn while the row closes. */
private class StatsHolder(initial: List<WeaveHeroStat>) {
    var current: List<WeaveHeroStat> = initial
}

/** Records the leading's silhouette into [leadingDrawing] for the cover's cut-out gap. */
internal fun Modifier.heroLeadingDrawing(leadingDrawing: GraphicsLayer): Modifier =
    drawWithContent {
        leadingDrawing.record { this@drawWithContent.drawContent() }
        drawLayer(leadingDrawing)
    }

/** Where the leading stands over the cover, written in layout and read while the cover draws. */
internal class MediaCut {
    val erase = Paint().apply { blendMode = BlendMode.DstOut }
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var gap: Float = 0f
}

private const val MEDIA: Int = 0
private const val LEADING: Int = 1
private const val TITLE_BLOCK: Int = 2
private const val STATS: Int = 3
private const val ACTIONS: Int = 4

@Preview
@Composable
private fun WeaveHeroHeaderPreview() {
    WeavePreview {
        WeaveHeroHeader(
            "Priya Raman",
            subtitle = "Illustrator in Chennai",
            leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Xl) },
            stats = listOf(WeaveHeroStat("Followers", "1,24,500", onClick = {}), WeaveHeroStat("Following", "312")),
            actions = { WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary) },
        )
    }
}

@Preview
@Composable
private fun WeaveHeroHeaderCenterPreview() {
    WeavePreview {
        WeaveHeroHeader(
            "Priya Raman",
            leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Lg) },
            alignment = WeaveHeroAlignment.Center,
        )
    }
}
