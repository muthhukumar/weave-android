package com.muthukumar.weave.components

import androidx.compose.ui.semantics.Role
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import kotlin.math.ceil

/** One line of a [WeaveLineChart]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSeries(val label: String, val values: List<Float>, val color: Color? = null)

/** One part of a [WeaveStackedBar]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSegment(val label: String, val value: Float, val color: Color? = null)

/** 0 → 1 once per [key]: charts draw in when they appear and when their data changes. */
@Composable
private fun drawIn(key: Any): State<Float> {
    val reveal = remember(key) { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(key) { reveal.animateTo(1f, motion.gentle()) }
    return reveal.asState()
}

@Composable
private fun paletteColor(i: Int, given: Color?): Color =
    given ?: Weave.colors.palette.let { p -> if (p.isEmpty()) Weave.colors.accent else p[i % p.size] }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(entries: List<Pair<String, Color>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveForEach(entries, key = { it.first }) { (label, color) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                Box(Modifier.size(Weave.space.space2).clip(Weave.shapes.pill).background(color))
                WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}

/**
 * A line chart for one or more series over the same steps, on a dashed grid, with a legend. Lines draw
 * in from the left; a new data set fades through.
 *
 * @param series the lines.
 * @param modifier applied to the chart; it fills the width.
 * @param height the plot height.
 * @param legend false hides the legend (one obvious series).
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveLineChart(series: List<WeaveSeries>, modifier: Modifier = Modifier, height: Dp = Weave.space.space18 * 2, legend: Boolean = true) {
    val motion = Weave.motion
    val colors = series.mapIndexed { i, s -> paletteColor(i, s.color) }
    val grid = Weave.colors.divider
    AnimatedContent(series, modifier, transitionSpec = { motion.fadeThrough() }, label = "weave-linechart") { data ->
        val reveal by drawIn(data)
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Canvas(Modifier.fillMaxWidth().height(height).semantics { contentDescription = "Line chart: " + data.joinToString { it.label } }) {
                val all = data.flatMap { it.values }
                val max = all.maxOrNull() ?: 1f
                val min = (all.minOrNull() ?: 0f).coerceAtMost(0f)
                val span = (max - min).takeIf { it > 0f } ?: 1f
                val dash = PathEffect.dashPathEffect(floatArrayOf(size.height / 40f, size.height / 40f))
                for (k in 0..3) {
                    val y = size.height * k / 3f
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f, pathEffect = dash)
                }
                val stroke = size.height / 70f
                clipRect(right = size.width * reveal) {
                    data.forEachIndexed { i, s ->
                        if (s.values.size < 2) return@forEachIndexed
                        val path = Path()
                        s.values.forEachIndexed { j, v ->
                            val x = size.width * j / (s.values.size - 1)
                            val y = stroke + (size.height - 2 * stroke) * (1f - (v - min) / span)
                            if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, colors.getOrElse(i) { Color.Unspecified }, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
            WeaveVisible(data.map { it.label }.zip(colors).takeIf { legend }) { Legend(it) }
        }
    }
}

@Preview
@Composable
private fun WeaveLineChartPreview() {
    WeavePreview { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f)))) }
}

/**
 * A bar chart: one bar per value with a label under it. Bars grow from the baseline; a new data set
 * fades through.
 *
 * @param values the bar values.
 * @param labels a short label per bar ("M", "T", …).
 * @param modifier applied to the chart.
 * @param height the plot height.
 * @param color the bar colour.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = Weave.space.space18 * 2,
    color: Color = Weave.colors.accent,
) {
    val motion = Weave.motion
    AnimatedContent(values, modifier, transitionSpec = { motion.fadeThrough() }, label = "weave-barchart") { data ->
        val reveal by drawIn(data)
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
            Canvas(Modifier.fillMaxWidth().height(height)) {
                val max = (data.maxOrNull() ?: 1f).takeIf { it > 0f } ?: 1f
                val slot = size.width / data.size.coerceAtLeast(1)
                val bar = slot * 0.56f
                data.forEachIndexed { i, v ->
                    val h = size.height * (v / max) * reveal
                    drawRoundRect(color, Offset(i * slot + (slot - bar) / 2, size.height - h), Size(bar, h), CornerRadius(bar / 4, bar / 4))
                }
            }
            EqualWidthRow(Modifier.fillMaxWidth()) {
                WeaveForEach(labels.withIndex().toList(), key = { it.index }) { (_, label) ->
                    WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary, textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveBarChartPreview() {
    WeavePreview { WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F")) }
}

/**
 * One horizontal bar split into parts (where the time or money went), with a legend row per part
 * showing its value. Parts grow in from the start.
 *
 * @param segments the parts.
 * @param modifier applied to the column.
 * @param format turns a value into its legend text.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveStackedBar(segments: List<WeaveSegment>, modifier: Modifier = Modifier, format: (Float) -> String = { "%.0f".format(it) }) {
    val colors = segments.mapIndexed { i, s -> paletteColor(i, s.color) }
    val reveal by drawIn(segments)
    val track = Weave.colors.surfaceRaised
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
        Canvas(Modifier.fillMaxWidth().height(Weave.space.space3).clip(Weave.shapes.pill)) {
            drawRect(track)
            val total = segments.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
            var x = 0f
            segments.forEachIndexed { i, s ->
                val w = size.width * (s.value / total) * reveal
                drawRect(colors[i], Offset(x, 0f), Size(w, size.height))
                x += w
            }
        }
        WeaveForEach(segments.zip(colors), key = { it.first.label }) { (s, color) ->
            Row(Modifier.fillMaxWidth().heightIn(min = Weave.space.space6), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                Box(Modifier.size(Weave.space.space2).clip(Weave.shapes.pill).background(color))
                WeaveText(s.label, Modifier.weight(1f), style = Weave.type.callout)
                WeaveText(format(s.value), style = Weave.type.callout, color = Weave.colors.textSecondary)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveStackedBarPreview() {
    WeavePreview { WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f), WeaveSegment("Other", 250f))) }
}

/**
 * A tiny trend line with no axes, for rows and stat tiles. Draws in from the left.
 *
 * @param values the points.
 * @param modifier applied to the line; give it a size (defaults to a small inline size).
 * @param color the line colour.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveSparkline(values: List<Float>, modifier: Modifier = Modifier, color: Color = Weave.colors.accent) {
    val reveal by drawIn(values)
    Canvas(modifier.defaultMinSize(Weave.space.space18, Weave.space.space6)) {
        if (values.size < 2) return@Canvas
        val max = values.max()
        val min = values.min()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val stroke = size.height / 14f
        val path = Path()
        values.forEachIndexed { j, v ->
            val x = size.width * j / (values.size - 1)
            val y = stroke + (size.height - 2 * stroke) * (1f - (v - min) / span)
            if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        clipRect(right = size.width * reveal) { drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
    }
}

@Preview
@Composable
private fun WeaveSparklinePreview() {
    WeavePreview { WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f)) }
}

/**
 * A grid of cells shaded by value (activity per day, habit streaks). Cells fade up to their shade.
 *
 * @param values one value per cell, 0 to 1, row by row.
 * @param columns cells per row (7 for weeks).
 * @param modifier applied to the grid; it fills the width.
 * @param color the colour of a full cell.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveHeatmap(values: List<Float>, columns: Int, modifier: Modifier = Modifier, color: Color = Weave.colors.accent) {
    val reveal by drawIn(values)
    val empty = Weave.colors.surfaceRaised
    val rows = ceil(values.size / columns.coerceAtLeast(1).toFloat()).toInt().coerceAtLeast(1)
    Canvas(modifier.fillMaxWidth().aspectRatio(columns.coerceAtLeast(1) / rows.toFloat())) {
        val cell = size.width / columns
        val gap = cell * 0.14f
        values.forEachIndexed { i, v ->
            val x = (i % columns) * cell
            val y = (i / columns) * cell
            drawRoundRect(empty, Offset(x + gap / 2, y + gap / 2), Size(cell - gap, cell - gap), CornerRadius(gap, gap))
            drawRoundRect(color.copy(alpha = v.coerceIn(0f, 1f) * reveal), Offset(x + gap / 2, y + gap / 2), Size(cell - gap, cell - gap), CornerRadius(gap, gap))
        }
    }
}

@Preview
@Composable
private fun WeaveHeatmapPreview() {
    WeavePreview { WeaveHeatmap(List(28) { (it % 5) / 4f }, columns = 7) }
}

/**
 * A month calendar: weekday header and a grid of days; tap a day to select it, and marked days show a
 * dot. Changing month slides sideways.
 *
 * @param month the month shown.
 * @param modifier applied to the calendar.
 * @param selected the selected day.
 * @param onSelect called with the tapped day.
 * @param marked days with a dot (have events).
 * @param firstDay the day weeks start on.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveCalendarMonth(
    month: YearMonth,
    modifier: Modifier = Modifier,
    selected: LocalDate? = null,
    onSelect: (LocalDate) -> Unit = {},
    marked: Set<LocalDate> = emptySet(),
    firstDay: DayOfWeek = DayOfWeek.SUNDAY,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val today = remember { LocalDate.now() }
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    AnimatedContent(month, modifier, transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) }, label = "weave-calendar") { m ->
        val weeks = remember(m, firstDay) {
            val first = m.atDay(1)
            val lead = (first.dayOfWeek.value - firstDay.value + 7) % 7
            val cells = List(lead) { null } + (1..m.lengthOfMonth()).map { m.atDay(it) }
            cells.chunked(7).map { w -> w + List(7 - w.size) { null } }
        }
        Column {
            EqualWidthRow(Modifier.fillMaxWidth()) {
                WeaveForEach((0L until 7L).map { firstDay.plus(it) }, key = { it }) { d ->
                    WeaveText(d.getDisplayName(JavaTextStyle.NARROW, locale), style = Weave.type.caption, color = c.textTertiary, textAlign = TextAlign.Center)
                }
            }
            WeaveForEach(weeks.withIndex().toList(), key = { it.index }) { (_, week) ->
                EqualWidthRow(Modifier.fillMaxWidth()) {
                    WeaveForEach(week.withIndex().toList(), key = { it.index }) { (_, day) ->
                        val isSelected = day != null && day == selected
                        val ground by selectionColor(isSelected, if (isSelected) c.accent else Color.Transparent, "weave-calendar-day")
                        val inkTarget = when {
                            day == null -> Color.Transparent
                            isSelected -> c.onAccent
                            day == today -> c.accentText
                            else -> c.text
                        }
                        // The label's colour moves with the circle, so a newly picked day never flashes.
                        val ink by selectionColor(isSelected, inkTarget, "weave-calendar-ink")
                        val dot by snappyColor(if (day in marked) c.accent else Color.Transparent, "weave-calendar-dot")
                        Column(
                            Modifier.heightIn(min = Weave.size.touchMin).padding(Weave.space.space05),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(Weave.space.space10)
                                    .then(
                                        if (day != null) {
                                            Modifier.weaveSelect(isSelected, { onSelect(day) }, Weave.shapes.pill, ink = Color.Transparent, ground = ground, role = Role.RadioButton)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                WeaveText(day?.dayOfMonth?.toString().orEmpty(), style = Weave.type.callout, color = ink)
                            }
                            Box(Modifier.padding(top = Weave.space.space05).size(Weave.space.space1).clip(Weave.shapes.pill).background(dot))
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveCalendarMonthPreview() {
    WeavePreview { WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11)) }
}
