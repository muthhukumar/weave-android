package com.muthukumar.weave.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.animateWeaveColor
import java.math.BigDecimal

/**
 * An amount of money in the theme's figures: a price, a balance, a total, a transaction. Every way it is
 * printed comes from `WeaveFormat.amount`, so amounts read the same in a row, a summary and a receipt.
 *
 * It never wraps and never ends in an ellipsis, because a cut amount is a wrong amount: it stays on one line
 * and the flexible thing beside it (usually the title) gives way instead.
 *
 * A screen reader hears money, not a minus sign: "minus ₹1,200", "plus ₹1,200" under [WeaveSign.Always], and
 * ", pending" when [pending]. With [compact] it hears the full amount ("₹1.5L" is read badly).
 *
 * [colored] must never be the only sign: with [WeaveSign.Never] the direction is lost for everyone who cannot
 * see the colour, so keep the default [WeaveSign.Negative] (or say the direction in words beside it) whenever
 * [colored] is on.
 *
 * @param minor the amount in the currency's smallest unit (paise, cents, yen); negative for money out.
 * @param currency an ISO 4217 code ("INR", "USD"); printed with the composition locale's grouping.
 * @param modifier applied to the amount's node.
 * @param style the type role; its tabular-figure setting is kept and `tnum` is added to it.
 * @param sign when a sign is shown: negatives only, every value, or never.
 * @param colored true tints a positive amount `trendUp` and a negative one `trendDown`; zero stays in the
 *   surrounding ink, and [pending] wins over it.
 * @param pending true marks the amount as not settled: `textSecondary` and ", pending" to a screen reader.
 * @param compact true prints the compact form ("₹1.5L", "₹15K"); a screen reader still hears the full amount.
 * @param rolling true rolls the changed digits with `WeaveRollingNumber` instead of swapping the text.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["amount", "money", "currency", "price", "transaction", "balance"])
@Composable
public fun WeaveAmountText(
    minor: Long,
    currency: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.bodyStrong,
    sign: WeaveSign = WeaveSign.Negative,
    colored: Boolean = false,
    pending: Boolean = false,
    compact: Boolean = false,
    rolling: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val text = WeaveFormat.amount(minor, currency, sign, compact, locale)
    val spoken = spokenAmount(WeaveFormat.amount(minor, currency, sign, compact = false, locale), pending)
    AmountText(text, spoken, tint(minor.compareTo(0), colored, pending), style, minor.toDouble().takeIf { rolling }, modifier)
}

/**
 * A [WeaveAmountText] from an amount in major units (rupees, dollars, not paise), for values that are not whole
 * minor units, such as a percentage of a total rounded once. The options mean exactly what they do on the
 * minor-units overload.
 *
 * @param value the amount in the currency's main unit, e.g. `BigDecimal("1200.50")`.
 * @param currency an ISO 4217 code; printed with the composition locale's grouping.
 * @param modifier applied to the amount's node.
 * @param style the type role; `tnum` is added to its own font features.
 * @param sign when a sign is shown: negatives only, every value, or never.
 * @param colored true tints a positive amount `trendUp` and a negative one `trendDown`; zero keeps the ink.
 * @param pending true marks the amount as not settled.
 * @param compact true prints the compact form; a screen reader still hears the full amount.
 * @param rolling true rolls the changed digits instead of swapping the text.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["amount", "money", "decimal", "balance", "total"])
@Composable
public fun WeaveAmountText(
    value: BigDecimal,
    currency: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Weave.type.bodyStrong,
    sign: WeaveSign = WeaveSign.Negative,
    colored: Boolean = false,
    pending: Boolean = false,
    compact: Boolean = false,
    rolling: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val text = WeaveFormat.amount(value, currency, sign, compact, locale)
    val spoken = spokenAmount(WeaveFormat.amount(value, currency, sign, compact = false, locale), pending)
    // Less than the smallest unit prints as zero, and a zero has no colour.
    val signum = if (text.any { it.isDigit() && Character.digit(it, 10) != 0 }) value.signum() else 0
    AmountText(text, spoken, tint(signum, colored, pending), style, value.toDouble().takeIf { rolling }, modifier)
}

@Composable
private fun tint(signum: Int, colored: Boolean, pending: Boolean): Color {
    val c = Weave.colors
    return when {
        pending -> c.textSecondary
        !colored -> Weave.contentColor
        signum < 0 -> c.trendDown
        signum > 0 -> c.trendUp
        else -> Weave.contentColor
    }
}

@Composable
private fun AmountText(
    text: String,
    spoken: String,
    color: Color,
    style: TextStyle,
    rollingValue: Double?,
    modifier: Modifier,
) {
    val figures = style.withTabularFigures()
    val described = modifier.clearAndSetSemantics { contentDescription = spoken }
    if (rollingValue != null) {
        RollingDigits(text, rollingValue, described, figures, color)
        return
    }
    val animated = animateWeaveColor(color)
    BasicText(
        text = text,
        modifier = described,
        style = figures,
        overflow = TextOverflow.Clip,
        softWrap = false,
        maxLines = 1,
        color = { animated.value },
    )
}

/**
 * What a screen reader hears for an amount: the minus is the word "minus" (U+2212 is read badly or skipped),
 * a plus under [WeaveSign.Always] is "plus", and a pending amount ends in ", pending".
 */
private fun spokenAmount(shown: String, pending: Boolean): String {
    val spoken = shown.replace("\u2212", "minus ").replace("+", "plus ")
    return if (pending) "$spoken, pending" else spoken
}

/**
 * [this] style with tabular figures on, keeping the features it already asked for ("ss01" stays "ss01").
 * A style that already enables `tnum` is returned untouched, so the feature is never listed twice.
 */
internal fun TextStyle.withTabularFigures(): TextStyle {
    val features = fontFeatureSettings
    return when {
        features == null -> copy(fontFeatureSettings = "tnum")
        "tnum" in features -> this
        features.isBlank() -> copy(fontFeatureSettings = "tnum")
        else -> copy(fontFeatureSettings = "$features, tnum")
    }
}

@Preview
@Composable
private fun WeaveAmountTextPreview() {
    WeavePreview {
        WeaveAmountText(1200_00, "INR", colored = true)
    }
}
