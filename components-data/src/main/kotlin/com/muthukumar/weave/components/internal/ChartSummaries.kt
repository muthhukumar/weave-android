package com.muthukumar.weave.components.internal

import com.muthukumar.weave.components.WeaveSegment
import com.muthukumar.weave.components.WeaveSeries
import androidx.compose.ui.text.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** A chart value in a screen-reader summary: whole numbers without a decimal tail, others to one decimal. */
internal fun chartNumber(value: Float): String {
    if (!value.isFinite()) return "0"
    if (abs(value - round(value)) < 0.05f) return round(value).toLong().toString()
    return String.format(Locale.US, "%.1f", value)
}

private fun plural(count: Int, one: String, many: String): String = if (count == 1) one else many

private fun trimmedLabel(label: String, max: Int = 24): String {
    val text = label.trim()
    return if (text.length <= max) text else text.take(max - 1) + "\u2026"
}

internal fun lineChartSummary(series: List<WeaveSeries>): String {
    val withValues = series.filter { s -> s.values.any { it.isFinite() } }
    if (withValues.isEmpty()) return "Line chart, no data."
    val points = withValues.maxOf { it.values.count { v -> v.isFinite() } }
    val parts = withValues.mapIndexed { index, s ->
        val finite = s.values.filter { it.isFinite() }
        val name = trimmedLabel(s.label.ifBlank { "Series " + (index + 1) })
        val lowValue = finite.min()
        val highValue = finite.max()
        val last = chartNumber(finite.last())
        if (finite.size > 10) {
            val high = chartNumber(highValue)
            val at = finite.indexOf(highValue) + 1
            name + " range " + chartNumber(lowValue) + " to " + high + ", highest " + high + " at point " + at + ", last " + last
        } else {
            name + " " + chartNumber(lowValue) + " to " + chartNumber(highValue) + ", last " + last
        }
    }
    return "Line chart, " + series.size + " series over " + points + " " + plural(points, "point", "points") + ": " + parts.joinToString("; ") + "."
}

internal fun barChartSummary(values: List<Float>, labels: List<String>): String {
    if (values.isEmpty()) return "Bar chart, no data."
    val clean = values.map { if (it.isFinite()) it else 0f }
    if (clean.size > 10) {
        val low = clean.min()
        val high = clean.max()
        val highest = clean.indexOf(high)
        val label = labels.getOrNull(highest)?.takeIf { it.isNotBlank() }?.let { trimmedLabel(it) } ?: ("bar " + (highest + 1))
        return "Bar chart of " + clean.size + " " + plural(clean.size, "bar", "bars") + ": range " + chartNumber(low) +
            " to " + chartNumber(high) + ", highest " + chartNumber(high) + " at " + label + ", last " + chartNumber(clean.last()) + "."
    }
    val parts = values.mapIndexed { i, v ->
        val name = labels.getOrNull(i)?.takeIf { it.isNotBlank() }?.let { trimmedLabel(it) } ?: ("bar " + (i + 1))
        val value = chartNumber(if (v.isFinite()) v else 0f)
        name + " " + value
    }
    return "Bar chart of " + values.size + " " + plural(values.size, "bar", "bars") + ": " + parts.joinToString(", ") + "."
}

internal fun stackedBarSummary(segments: List<WeaveSegment>, format: (Float) -> String): String {
    if (segments.isEmpty()) return "Stacked bar, no data."
    if (segments.size > 10) {
        val clean = segments.map { if (it.value.isFinite()) it.value else 0f }
        val low = clean.min()
        val high = clean.max()
        val highest = clean.indexOf(high)
        val label = segments.getOrNull(highest)?.label?.takeIf { it.isNotBlank() }?.let { trimmedLabel(it) } ?: ("part " + (highest + 1))
        return "Stacked bar of " + segments.size + " parts: range " + format(low) + " to " + format(high) +
            ", highest " + format(high) + " at " + label + ", last " + format(clean.last()) + "."
    }
    val parts = segments.mapIndexed { i, s ->
        val name = s.label.ifBlank { "Part " + (i + 1) }
        trimmedLabel(name) + " " + format(if (s.value.isFinite()) s.value else 0f)
    }
    return "Stacked bar: " + parts.joinToString(", ") + "."
}

internal fun heatmapSummary(values: List<Float>, columns: Int): String {
    if (values.isEmpty()) return "Heatmap, no data."
    val clean = values.map { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
    val cells = values.size.toString() + " " + plural(values.size, "cell", "cells")
    if (clean.size > 10) {
        val low = clean.min()
        val high = clean.max()
        val highest = clean.indexOf(high) + 1
        return "Heatmap of " + cells + ": range " + chartNumber(low) + " to " + chartNumber(high) +
            ", highest " + chartNumber(high) + " at cell " + highest + ", last " + chartNumber(clean.last()) + "."
    }
    val shaded = clean.filter { it > 0f }
    if (shaded.isEmpty()) return "Heatmap, " + cells + ", all empty."
    return "Heatmap, " + cells + ", " + shaded.size + " shaded, " + chartNumber(shaded.min()) + " to " + chartNumber(shaded.max()) + "."
}

/**
 * Which label interval fits [widths] inside a bar chart's slots: every label when each fits its own slot, otherwise
 * every second, third… so no shown label is wider than the room its interval leaves. At worst the first label shows.
 */
internal fun labelStep(widths: List<Float>, slotWidth: Float, gap: Float): Int {
    val n = widths.size
    if (n <= 0) return 1
    if (slotWidth <= 0f) return n
    for (step in 1..n) {
        val allowed = slotWidth * step - gap
        var fits = true
        var i = 0
        while (i < n) {
            if (widths[i] > allowed) {
                fits = false
                break
            }
            i += step
        }
        if (fits) return step
    }
    return n
}

/**
 * Widths of a stacked bar's parts in [out], for positive values only: [gap] of ground between neighbours already
 * taken out, and every positive part at least [minWidth] wide when there is room. Empty or all-zero data leaves zeros.
 */
internal fun stackedWidthsInto(values: FloatArray, totalWidth: Float, gap: Float, minWidth: Float, out: FloatArray) {
    val n = values.size
    for (i in 0 until n) out[i] = 0f
    if (n == 0 || totalWidth <= 0f) return
    var positive = 0
    var total = 0f
    for (i in 0 until n) {
        val v = values[i]
        if (v.isFinite() && v > 0f) {
            positive++
            total += v
        }
    }
    if (positive == 0 || total <= 0f) return
    val gaps = if (positive > 1) gap * (positive - 1) else 0f
    val available = (totalWidth - gaps).coerceAtLeast(0f)
    if (available <= 0f) return
    val minW = minOf(minWidth.coerceAtLeast(0f), available / positive)
    if (minW * positive >= available) {
        val each = available / positive
        for (i in 0 until n) if (values[i].isFinite() && values[i] > 0f) out[i] = each
        return
    }
    var low = 0f
    var high = available / total
    var mid = high
    repeat(28) {
        mid = (low + high) / 2f
        var sum = 0f
        for (i in 0 until n) {
            val v = values[i]
            if (v.isFinite() && v > 0f) sum += maxOf(minW, mid * v)
        }
        if (sum < available) low = mid else high = mid
    }
    val scale = (low + high) / 2f
    var sum = 0f
    var largest = -1
    var largestValue = 0f
    for (i in 0 until n) {
        val v = values[i]
        if (v.isFinite() && v > 0f) {
            val w = maxOf(minW, scale * v)
            out[i] = w
            sum += w
            if (v > largestValue) {
                largestValue = v
                largest = i
            }
        }
    }
    if (largest >= 0) out[largest] = (out[largest] + (available - sum)).coerceAtLeast(0f)
}

/** [stackedWidthsInto] for a plain list, so tests can state the geometry without a canvas. */
internal fun stackedSegmentWidths(values: List<Float>, totalWidth: Float, gap: Float, minWidth: Float): List<Float> {
    val out = FloatArray(values.size)
    stackedWidthsInto(values.toFloatArray(), totalWidth, gap, minWidth, out)
    return out.toList()
}

/** [this] style with tabular figures (tnum), keeping any features the style already asks for. */
internal fun TextStyle.withTabularFigures(): TextStyle {
    val features = fontFeatureSettings
    return when {
        features.isNullOrBlank() -> copy(fontFeatureSettings = "tnum")
        "tnum" in features -> this
        else -> copy(fontFeatureSettings = "$features, tnum")
    }
}
