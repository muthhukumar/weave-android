package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/** Whether a [WeaveTrend]'s change is a share of a whole (0.12 is 12%) or a number on its own (12). */
public enum class WeaveTrendFormat { Percent, Number }

/**
 * A change beside a figure: "12% up from last month", a count of new items. An arrow shows the direction, the
 * value has no sign of its own, and the colour says whether the direction is good news.
 *
 * [change] is a fraction for [WeaveTrendFormat.Percent], exactly like `WeaveFormat.percent`: 0.12 shows
 * "12%", 0.125 shows "12.5%". With [WeaveTrendFormat.Number] it is the number itself (12 shows "12"). At most
 * one decimal is shown, and a ".0" is dropped. A value that rounds to zero at that precision is "No change" —
 * no arrow, `textSecondary` — and NaN or infinity shows "–" and is announced as "No data".
 *
 * Say what the change is measured against with [label] ("vs last month"), because "12%" alone does not say.
 *
 * @param change the change: a fraction for [WeaveTrendFormat.Percent] (0.12 is 12%), the value itself for
 *   [WeaveTrendFormat.Number].
 * @param modifier applied to the arrow, value and label.
 * @param format whether [change] is a share of a whole or a plain number.
 * @param goodWhenUp true when a rise is good (revenue, speed); false when it is bad (cost, errors, latency),
 *   which swaps the colours so a rise reads `trendDown`.
 * @param label the words after the value ("vs last month"); null shows nothing there.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["delta", "change", "trend", "kpi", "percent"])
@Composable
public fun WeaveTrend(
    change: Double,
    modifier: Modifier = Modifier,
    format: WeaveTrendFormat = WeaveTrendFormat.Percent,
    goodWhenUp: Boolean = true,
    label: String? = null,
) {
    val c = Weave.colors
    val locale = LocalConfiguration.current.locales[0]
    val spoken = spokenTrend(change, format, goodWhenUp, locale, label)
    val caption = Weave.type.caption.withTabularFigures()
    val described = modifier.clearAndSetSemantics { contentDescription = spoken }
    if (!change.isFinite()) {
        TrendRow(described, null, "–", c.textSecondary, label, caption)
        return
    }
    val shown = BigDecimal.valueOf(kotlin.math.abs(change))
        .let { if (format == WeaveTrendFormat.Percent) it.movePointRight(2) else it }
        .setScale(1, RoundingMode.HALF_UP)
    if (shown.signum() == 0) {
        TrendRow(described, null, "No change", c.textSecondary, label, caption)
        return
    }
    val whole = shown.stripTrailingZeros().scale() <= 0
    val decimals = if (whole) 0 else 1
    val value = if (format == WeaveTrendFormat.Percent) {
        WeaveFormat.percent(kotlin.math.abs(change), decimals)
    } else {
        WeaveFormat.number(shown.toDouble(), decimals, locale = locale)
    }
    val rising = change > 0.0
    val good = if (rising) goodWhenUp else !goodWhenUp
    TrendRow(
        modifier = described,
        icon = if (rising) Weave.icons.trendUp else Weave.icons.trendDown,
        value = value,
        tint = if (good) c.trendUp else c.trendDown,
        label = label,
        style = caption,
    )
}

@Composable
private fun TrendRow(
    modifier: Modifier,
    icon: ImageVector?,
    value: String,
    tint: Color,
    label: String?,
    style: TextStyle,
) {
    // A long label wraps under itself; the arrow and the value stay on its first line, centred on that line
    // rather than on the whole block.
    val lineHeight = with(LocalDensity.current) { if (style.lineHeight.isSp) style.lineHeight.toDp() else 0.dp }
    val arrowTop = ((lineHeight - Weave.size.iconSm) * 0.5f).coerceAtLeast(0.dp)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        verticalAlignment = Alignment.Top,
    ) {
        // The arrow repeats what the value and the screen reader already say, so it is decorative.
        if (icon != null) {
            WeaveIcon(icon, contentDescription = null, modifier = Modifier.padding(top = arrowTop), tint = tint, size = Weave.size.iconSm)
        }
        WeaveText(value, style = style, color = tint, maxLines = 1)
        if (label != null) WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary)
    }
}

/** What a screen reader hears: the direction, the value as shown, the label, then "good" or "bad". */
private fun spokenTrend(
    change: Double,
    format: WeaveTrendFormat,
    goodWhenUp: Boolean,
    locale: Locale,
    label: String?,
): String {
    if (!change.isFinite()) return "No data"
    val shown = BigDecimal.valueOf(kotlin.math.abs(change))
        .let { if (format == WeaveTrendFormat.Percent) it.movePointRight(2) else it }
        .setScale(1, RoundingMode.HALF_UP)
    val after = if (label == null) "" else " $label"
    if (shown.signum() == 0) return "No change$after"
    val whole = shown.stripTrailingZeros().scale() <= 0
    val decimals = if (whole) 0 else 1
    val value = if (format == WeaveTrendFormat.Percent) {
        WeaveFormat.percent(kotlin.math.abs(change), decimals)
    } else {
        WeaveFormat.number(shown.toDouble(), decimals, locale = locale)
    }
    val rising = change > 0.0
    val good = if (rising) goodWhenUp else !goodWhenUp
    return "${if (rising) "Up" else "Down"} $value$after, ${if (good) "good" else "bad"}"
}

@Preview
@Composable
private fun WeaveTrendPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveTrend(0.12, label = "vs last month")
            WeaveTrend(0.03, goodWhenUp = false, label = "cost")
        }
    }
}
