package com.muthukumar.weave

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale

/** When an amount shows a sign: only for negatives, for every value, or never. */
public enum class WeaveSign { Negative, Always, Never }

/** How a [WeaveFormat.duration] is spelled: `1h 20m`, `1 hour 20 minutes` or `1:20:00`. */
public enum class WeaveDurationStyle { Short, Long, Clock }

/**
 * Every number, amount, date and duration Weave prints, in one place, so a total reads the same in a row, a
 * summary and a snackbar. English output; the locale decides grouping, separators and the currency's own form.
 *
 * - **The minus is always U+2212** ("−"), first, for amounts, numbers, percents and durations. The locale's own
 *   negative form (a trailing sign, parentheses) is never used, so a column of numbers lines up. A value that
 *   rounds to zero has no sign.
 * - **Amounts** take minor units (`amount(120050, "INR")` is ₹1,200.50) or a [BigDecimal] of major units. The
 *   currency decides the decimals (INR 2, JPY 0, KWD 3); a whole amount shows none ("₹1,200") and any other
 *   shows all of them ("₹1,200.50"). Rounding is half up. An unknown code is printed as the code ("XYZ 1,200"),
 *   never thrown.
 * - **Compact** keeps K, M, B in every locale; rupees (and numbers read in a locale whose country is IN) step
 *   1,000 → 1 lakh → 1 crore and read "₹15K", "₹1.5L", "₹2.3Cr". At most one decimal, no ".0"; rounding may carry
 *   into the next unit (₹99,950 is "₹1L", not "₹100K"), and a thousand of the largest unit is grouped ("1,200B",
 *   "₹1,200Cr"). [fileSize] is the same over binary multiples (1024: "940 B", "1.4 MB").
 * - **Nothing here is shared between threads**: every call builds its own formatter, because [NumberFormat] is
 *   not thread-safe and a cached one would print another thread's grouping.
 *
 * ```kotlin
 * WeaveFormat.amount(120050, "INR")                     // "₹1,200.50"
 * WeaveFormat.amount(1200, "JPY", sign = WeaveSign.Always)  // "+¥1,200"
 * WeaveFormat.number(1234567.0, compact = true)         // "1.2M"
 * WeaveFormat.relativeTime(savedAt)                     // "5m ago", "Yesterday", "12 Dec"
 * ```
 */
public object WeaveFormat {
    /** U+2212: a real minus, one width of a digit, so a column of numbers lines up. */
    private const val MINUS: String = "\u2212"

    private const val PLUS: String = "+"

    /** U+2013: the dash used for a value that is not a number, and between two dates. */
    private const val DASH: String = "\u2013"

    /** Compact units. K, M and B in every locale, K, L and Cr for rupees: a suffix to search for, not a word. */
    private val COMPACT_UNITS: List<String> = listOf("", "K", "M", "B")

    private val INDIAN_UNITS: List<String> = listOf("", "K", "L", "Cr")

    /** The value of each compact unit: a thousand, a million, a billion; a thousand, a lakh, a crore. */
    private val COMPACT_SCALES: List<BigDecimal> = listOf(BigDecimal.ONE, 1e3.toBigDecimal(), 1e6.toBigDecimal(), 1e9.toBigDecimal())
    private val INDIAN_SCALES: List<BigDecimal> = listOf(BigDecimal.ONE, 1e3.toBigDecimal(), 1e5.toBigDecimal(), 1e7.toBigDecimal())

    private val THOUSAND: BigDecimal = BigDecimal.valueOf(1_000)

    private val BINARY_STEP: BigDecimal = BigDecimal.valueOf(1_024)

    private val FILE_UNITS: List<String> = listOf("B", "KB", "MB", "GB", "TB", "PB")

    /** Decimals assumed for a currency code Java does not know; most currencies have two. */
    private const val FALLBACK_DECIMALS: Int = 2

    /** Digits grouped before the first separator (everywhere) and after it (in Indian grouping). */
    private const val PRIMARY_GROUP: Int = 3
    private const val SECONDARY_GROUP: Int = 2

    // region amounts

    /**
     * An amount in minor units: `minor` 120050 in [currency] "INR" is ₹1,200.50.
     *
     * @param minor the amount in the currency's smallest unit (paise, cents, yen); negative for money out.
     * @param currency an ISO 4217 code ("INR", "USD"); an unknown one is printed as the code instead of throwing.
     * @param sign [WeaveSign.Negative] shows U+2212 only for negative values, [WeaveSign.Always] adds "+" to the
     *   rest, [WeaveSign.Never] shows no sign at all.
     * @param compact true prints a compact number above a thousand ("₹1.2M"; rupees in K, L and Cr: "₹1.5L");
     *   the currency stays in front.
     * @param locale decides grouping, separators and the currency's own shape (Indian grouping for `en-IN`).
     */
    public fun amount(
        minor: Long,
        currency: String,
        sign: WeaveSign = WeaveSign.Negative,
        compact: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String = amount(BigDecimal.valueOf(minor).movePointLeft(decimalsOf(currency)), currency, sign, compact, locale)

    /**
     * An amount in major units: `BigDecimal("1200.50")` in "INR" is ₹1,200.50. Rounding to the currency's
     * decimals is half up, so nothing is lost or invented beyond the last unit.
     *
     * @param value the amount in the currency's main unit, e.g. rupees, not paise.
     * @param currency an ISO 4217 code; an unknown one is printed as the code instead of throwing.
     * @param sign see the minor-units overload.
     * @param compact true prints K, M and B above a thousand.
     * @param locale decides grouping, separators and the currency's own shape.
     */
    public fun amount(
        value: BigDecimal,
        currency: String,
        sign: WeaveSign = WeaveSign.Negative,
        compact: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String {
        val decimals = decimalsOf(currency)
        val rounded = value.setScale(decimals, RoundingMode.HALF_UP)
        val magnitude = rounded.abs()
        val whole = magnitude.signum() == 0 || magnitude.stripTrailingZeros().scale() <= 0
        val body = when {
            compact && magnitude.setScale(0, RoundingMode.HALF_UP) >= THOUSAND -> {
                val money = moneyShape(locale, currency)
                val (number, unit) = compactNumber(magnitude, indian = isRupees(currency), locale)
                money.prefix + number + unit + money.suffix
            }
            else -> {
                val money = moneyShape(locale, currency)
                money.prefix + decimal(magnitude, if (whole) 0 else decimals, locale) + money.suffix
            }
        }
        return signPrefix(rounded.signum(), sign) + body
    }

    // endregion
    // region numbers

    /**
     * A number with [decimals] digits after the separator and the locale's grouping ("1,204", "1,20,000").
     * Uses U+2212 for a negative value; a value that rounds to zero has no sign.
     *
     * @param value the number; NaN and infinity print as "–" instead of throwing.
     * @param decimals digits after the decimal separator, kept even when they are zeros ("12.0"); negative
     *   values are treated as 0.
     * @param compact true prints K, M and B above a thousand with at most one decimal ("1.2K", "3.4M"), and no
     *   ".0"; below a thousand the number is printed normally. In a locale whose country is IN the steps are
     *   1,000 → 1 lakh → 1 crore ("15K", "1.5L", "2.3Cr").
     * @param locale decides grouping and separators.
     */
    public fun number(
        value: Double,
        decimals: Int = 0,
        compact: Boolean = false,
        locale: Locale = Locale.getDefault(),
    ): String {
        if (!value.isFinite()) return DASH
        val magnitude = BigDecimal.valueOf(kotlin.math.abs(value))
        if (compact && magnitude.setScale(0, RoundingMode.HALF_UP) >= THOUSAND) {
            // A compact value is never zero after rounding, so its sign is the value's own.
            val (number, unit) = compactNumber(magnitude, indian = indianLocale(locale), locale)
            return (if (value < 0.0) MINUS else "") + number + unit
        }
        val digits = decimals.coerceAtLeast(0)
        val rounded = magnitude.setScale(digits, RoundingMode.HALF_UP)
        val negative = value < 0.0 && rounded.signum() != 0
        return signPrefix(if (negative) -1 else rounded.signum(), WeaveSign.Negative) + decimal(rounded, digits, locale)
    }

    /**
     * A share of a whole as a percentage: 0.125 with one decimal is "12.5%". The value is multiplied by a
     * hundred, so pass the fraction, not the percentage. English output with "." as the separator, because the
     * result is short and sits beside a number the caller already formatted.
     *
     * @param fraction the share, 0.125 for 12.5%.
     * @param decimals digits after the decimal separator; negative values are treated as 0.
     * @param signed true adds "+" to positive and zero values; negatives always get U+2212.
     */
    public fun percent(fraction: Double, decimals: Int = 0, signed: Boolean = false): String {
        if (!fraction.isFinite()) return DASH
        val value = BigDecimal.valueOf(fraction).movePointRight(2).setScale(decimals.coerceAtLeast(0), RoundingMode.HALF_UP)
        val sign = when {
            value.signum() < 0 -> MINUS
            value.signum() == 0 -> ""
            signed -> PLUS
            else -> ""
        }
        return sign + value.abs().toPlainString() + "%"
    }

    /**
     * A file size over binary multiples: 1024 bytes is "1 KB", 1_468_006 is "1.4 MB", 940 is "940 B". At most
     * one decimal, never ".0", and a negative size (a signed difference) keeps its U+2212.
     *
     * @param bytes the size in bytes; [Long.MIN_VALUE] and every other value print without throwing.
     */
    public fun fileSize(bytes: Long): String {
        val magnitude = BigDecimal.valueOf(bytes).abs()
        var unit = 0
        var scaled = magnitude
        while (scaled >= BINARY_STEP && unit < FILE_UNITS.lastIndex) {
            unit++
            scaled = magnitude.divide(BINARY_STEP.pow(unit), 1, RoundingMode.HALF_UP)
        }
        val number = if (unit == 0) magnitude.setScale(0, RoundingMode.HALF_UP).toPlainString() else trimZeros(scaled)
        val sign = if (bytes < 0L) MINUS else ""
        return sign + number + " " + FILE_UNITS[unit]
    }

    // endregion
    // region durations

    /**
     * A length of time: `1h 20m`, `1 hour 20 minutes` or `1:20:00`. The first two styles show the largest
     * unit and the next one only when it is not zero; [WeaveDurationStyle.Clock] shows minutes and seconds under
     * an hour ("5:00") and adds hours from the first one ("1:20:00"), with hours growing past a day (26:15:00)
     * rather than starting a days field.
     *
     * A negative duration keeps its U+2212 ("−1m 30s"), but a duration whose every shown unit is zero carries
     * no sign at all ("0s", "0:00"): a zero is not negative.
     *
     * @param duration the length; sub-second parts are dropped, so 900 ms is zero.
     * @param style [WeaveDurationStyle.Short] for dense UI, [WeaveDurationStyle.Long] for a sentence,
     *   [WeaveDurationStyle.Clock] for a running timer.
     */
    public fun duration(duration: Duration, style: WeaveDurationStyle = WeaveDurationStyle.Short): String {
        val negative = duration.isNegative
        val total = if (negative) duration.abs().seconds else duration.seconds
        val days = total / SECONDS_PER_DAY
        val hours = (total % SECONDS_PER_DAY) / SECONDS_PER_HOUR
        val minutes = (total % SECONDS_PER_HOUR) / SECONDS_PER_MINUTE
        val seconds = total % SECONDS_PER_MINUTE
        val sign = if (negative && total != 0L) MINUS else ""
        return sign + when (style) {
            WeaveDurationStyle.Short -> when {
                days > 0L -> pair(days, "d", hours, "h")
                hours > 0L -> pair(hours, "h", minutes, "m")
                minutes > 0L -> pair(minutes, "m", seconds, "s")
                else -> "${seconds}s"
            }
            WeaveDurationStyle.Long -> when {
                days > 0L -> words(days, "day", hours, "hour")
                hours > 0L -> words(hours, "hour", minutes, "minute")
                minutes > 0L -> words(minutes, "minute", seconds, "second")
                else -> words(seconds, "second")
            }
            WeaveDurationStyle.Clock -> if (total >= SECONDS_PER_HOUR) {
                "${days * HOURS_PER_DAY + hours}:${pad(minutes)}:${pad(seconds)}"
            } else {
                "${minutes}:${pad(seconds)}"
            }
        }
    }

    // endregion
    // region dates and times

    /**
     * A day in words: "Today", "Tomorrow", "Yesterday", the weekday within six days ("Monday"), then "12 Dec" and
     * "12 Dec 2027" once the year is not [today]'s. English and zero-padded as little as possible.
     *
     * @param date the day to print.
     * @param today the day [date] is compared with; pass the user's today, so tests and screens agree.
     */
    public fun relativeDate(date: LocalDate, today: LocalDate = LocalDate.now()): String {
        val days = ChronoUnit.DAYS.between(today, date)
        return when (days) {
            0L -> "Today"
            1L -> "Tomorrow"
            -1L -> "Yesterday"
            in -6L..6L -> date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
            else -> shortDate(date, today)
        }
    }

    /**
     * How long ago something happened, or when it will happen: "Just now" under a minute either way, "5m ago"
     * under an hour, "2h ago" under a day, then the [relativeDate] rule ("Yesterday", "12 Dec").
     *
     * The sub-day steps measure real elapsed time, so a day with a clock change still reads "2h ago" or
     * "Yesterday" correctly; the date steps use [zone].
     *
     * @param instant the moment to print.
     * @param now the moment to compare with; pass the caller's clock, so tests and screens agree.
     * @param zone the zone the day is taken in, so midnight and the year boundary fall on the user's calendar.
     */
    public fun relativeTime(instant: Instant, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val elapsed = Duration.between(now, instant)
        // Positive elapsed means the moment is still to come.
        val future = elapsed > Duration.ZERO
        val since = elapsed.abs()
        return when {
            since < Duration.ofMinutes(1) -> "Just now"
            future -> relativeDate(instant.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate())
            since < Duration.ofHours(1) -> "${since.toMinutes()}m ago"
            since < Duration.ofHours(24) -> "${since.toHours()}h ago"
            else -> relativeDate(instant.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate())
        }
    }

    /**
     * A clock time: "14:05" with [is24Hour], "2:05 PM" without. English, so the half of the day is spelled AM
     * or PM; midnight reads "00:05" or "12:05 AM".
     *
     * @param time the time of day; seconds are dropped.
     * @param is24Hour true for a 24-hour clock (the user's setting).
     */
    public fun time(time: LocalTime, is24Hour: Boolean): String = if (is24Hour) {
        "${pad(time.hour.toLong())}:${pad(time.minute.toLong())}"
    } else {
        val hour = time.hour % HALF_DAY
        "${if (hour == 0) HALF_DAY else hour}:${pad(time.minute.toLong())} ${if (time.hour < HALF_DAY) "AM" else "PM"}"
    }

    /**
     * A span of days: one day reads as [relativeDate] ("Today", "12 Dec"); inside one month "12–18 Dec"; across
     * months "28 Dec – 3 Jan". The en dash touches both numbers inside a month and is spaced between two dates.
     *
     * A year is printed only where it is not [today]'s: on each date when the span crosses a year boundary
     * ("3 Mar 2024 – 5 Apr"), and once, at the end, when both ends are in the same year ("12–18 Dec 2027").
     *
     * @param range the first and last day, both included.
     * @param today the day the year is compared with.
     */
    public fun dateRange(range: WeaveDateRange, today: LocalDate = LocalDate.now()): String {
        val start = range.start
        val end = range.endInclusive
        if (start == end) return relativeDate(start, today)
        val sameYear = start.year == end.year
        val startYear = if (sameYear) "" else year(start, today)
        val endYear = year(end, today)
        return if (sameYear && start.month == end.month) {
            "${start.dayOfMonth}$DASH${end.dayOfMonth} ${month(end)}$endYear"
        } else {
            "${start.dayOfMonth} ${month(start)}$startYear $DASH ${end.dayOfMonth} ${month(end)}$endYear"
        }
    }

    // endregion
    // region helpers

    /** A currency's decimals: INR 2, JPY 0, KWD 3; two for a code Java does not know. */
    private fun decimalsOf(currency: String): Int {
        val digits = currencyOrNull(currency)?.defaultFractionDigits ?: return FALLBACK_DECIMALS
        return if (digits < 0) FALLBACK_DECIMALS else digits
    }

    private fun currencyOrNull(currency: String): Currency? =
        runCatching { Currency.getInstance(currency.uppercase(Locale.ROOT)) }.getOrNull()

    /** How an amount is put together in one locale: what goes before and after the number. */
    private class MoneyShape(val prefix: String, val suffix: String)

    /**
     * The text around the number for [currency] in [locale], taken from that locale's own currency pattern: the
     * symbol before the number ("₹"), after it ("1 200 €") or a code for a currency Java does not know.
     */
    private fun moneyShape(locale: Locale, currency: String): MoneyShape {
        val known = currencyOrNull(currency)
        if (known == null) return MoneyShape(currency.uppercase(Locale.ROOT) + " ", "")
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.currency = known
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 0
        val decimal = formatter as? DecimalFormat
            ?: return MoneyShape(known.getSymbol(locale) + " ", "")
        return MoneyShape(decimal.positivePrefix, decimal.positiveSuffix)
    }

    /**
     * A non-negative value in the locale's own digits, separators and grouping, with exactly [decimals] digits
     * after the separator, rounded half up.
     *
     * The grouping is done here rather than by [NumberFormat] because a platform formatter does not always
     * carry CLDR's secondary grouping: Indian locales (country IN) group 3 then 2 — 12,34,567 — and every other
     * locale groups in threes.
     */
    private fun decimal(value: BigDecimal, decimals: Int, locale: Locale): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val indian = locale.country.equals("IN", ignoreCase = true)
        val text = value.abs().setScale(decimals, RoundingMode.HALF_UP).toPlainString()
        val whole = text.substringBefore('.')
        val fraction = text.substringAfter('.', "")
        val grouped = group(whole, symbols.groupingSeparator, if (indian) SECONDARY_GROUP else PRIMARY_GROUP)
        val number = if (decimals == 0) grouped else grouped + symbols.decimalSeparator + fraction
        return localizeDigits(number, symbols.zeroDigit)
    }

    /** Inserts [separator] every [primary] digits from the right and every [secondary] above that. */
    private fun group(whole: String, separator: Char, secondary: Int): String {
        if (whole.length <= PRIMARY_GROUP) return whole
        val builder = StringBuilder()
        var left = whole.length
        var step = PRIMARY_GROUP
        while (left > 0) {
            val from = (left - step).coerceAtLeast(0)
            builder.insert(0, whole.substring(from, left))
            if (from > 0) builder.insert(0, separator)
            left = from
            step = secondary
        }
        return builder.toString()
    }

    /** "1234" → "١٢٣٤" in a locale that draws other digits; ASCII elsewhere. */
    private fun localizeDigits(text: String, zero: Char): String =
        if (zero == '0') text else text.map { if (it in '0'..'9') zero + (it - '0') else it }.joinToString("")

    /**
     * A compact magnitude: the number with at most one decimal and no ".0", and the unit that goes with it — K,
     * M, B, or K, L, Cr when [indian]. Rounding may carry into the next unit, so 999,950 is "1M" and never
     * "1000K", and ₹99,950 is "₹1L". A thousand of the largest unit is grouped ("1,200B", "1,200Cr").
     */
    private fun compactNumber(magnitude: BigDecimal, indian: Boolean, locale: Locale): Pair<String, String> {
        val scales = if (indian) INDIAN_SCALES else COMPACT_SCALES
        val units = if (indian) INDIAN_UNITS else COMPACT_UNITS
        // Whole units first: 999.96 is already a thousand, so it reads "1K" and never "999.96".
        val whole = magnitude.setScale(0, RoundingMode.HALF_UP)
        var unit = 0
        var scaled = whole
        // Step up while the value fills the next unit: 1,000 K is an M, and 100 L is a Cr.
        while (unit + 1 < scales.size && scaled >= scales[unit + 1].divide(scales[unit])) {
            unit++
            scaled = whole.divide(scales[unit], 1, RoundingMode.HALF_UP)
        }
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val number = if (scaled >= THOUSAND) {
            decimal(scaled, 0, locale)
        } else {
            localizeDigits(trimZeros(scaled).replace('.', symbols.decimalSeparator), symbols.zeroDigit)
        }
        return number to units[unit]
    }

    /** Rupees compact the Indian way, whatever locale is printing them. */
    private fun isRupees(currency: String): Boolean = currency.equals("INR", ignoreCase = true)

    /** A number read in India steps by lakh and crore too. */
    private fun indianLocale(locale: Locale): Boolean = locale.country.equals("IN", ignoreCase = true)

    /** "1.0" → "1", "1.40" → "1.4": compact numbers never end in a zero decimal. */
    private fun trimZeros(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()

    /** The sign an amount or number carries: nothing for zero, and nothing at all for [WeaveSign.Never]. */
    private fun signPrefix(signum: Int, sign: WeaveSign): String = when {
        sign == WeaveSign.Never || signum == 0 -> ""
        signum < 0 -> MINUS
        sign == WeaveSign.Always -> PLUS
        else -> ""
    }

    /** "1d 2h": the larger unit, and the next one when it is not zero. */
    private fun pair(large: Long, largeUnit: String, small: Long, smallUnit: String): String =
        if (small == 0L) "$large$largeUnit" else "$large$largeUnit $small$smallUnit"

    /** "1 day 2 hours": the larger unit, and the next one when it is not zero. */
    private fun words(large: Long, largeUnit: String, small: Long = 0L, smallUnit: String = ""): String {
        val first = "$large $largeUnit${if (large == 1L) "" else "s"}"
        if (small == 0L) return first
        return "$first $small $smallUnit${if (small == 1L) "" else "s"}"
    }

    private fun pad(value: Long): String = value.toString().padStart(2, '0')

    private fun month(date: LocalDate): String = date.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)

    /** " 2027" when the year is not [today]'s, so an old date is never ambiguous. */
    private fun year(date: LocalDate, today: LocalDate): String = if (date.year == today.year) "" else " ${date.year}"

    private fun shortDate(date: LocalDate, today: LocalDate): String =
        "${date.dayOfMonth} ${month(date)}${year(date, today)}"

    private const val SECONDS_PER_MINUTE: Long = 60L
    private const val SECONDS_PER_HOUR: Long = 3_600L
    private const val SECONDS_PER_DAY: Long = 86_400L
    private const val HOURS_PER_DAY: Long = 24L
    private const val HALF_DAY: Int = 12

    // endregion
}
