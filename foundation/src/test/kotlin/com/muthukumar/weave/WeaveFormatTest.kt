package com.muthukumar.weave

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

/**
 * WeaveFormat: amounts, numbers, files, durations, dates and times, each with a fixed locale and zone so the
 * machine's settings can never change an expectation.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveFormatTest {
    private val enIN = Locale.forLanguageTag("en-IN")
    private val enUS = Locale.US
    private val utc = ZoneId.of("UTC")

    // region amounts

    @Test
    fun aWholeAmountShowsNoDecimals() {
        assertEquals("₹1,200", WeaveFormat.amount(120_000, "INR", locale = enIN))
        assertEquals("\$1,200", WeaveFormat.amount(120_000, "USD", locale = enUS))
    }

    @Test
    fun anyOtherAmountShowsEveryDecimalOfTheCurrency() {
        assertEquals("₹1,200.50", WeaveFormat.amount(120_050, "INR", locale = enIN))
        assertEquals("\$1,200.50", WeaveFormat.amount(120_050, "USD", locale = enUS))
    }

    @Test
    fun theCurrencyDecidesTheDecimals() {
        assertEquals("￥1,200", WeaveFormat.amount(1_200, "JPY", locale = Locale.JAPAN))
        // KWD has three decimals, so 1,500 minor units is one and a half dinars.
        assertEquals("KWD1.500", WeaveFormat.amount(1_500, "KWD", locale = enUS))
    }

    @Test
    fun indianGroupingComesFromTheLocale() {
        assertEquals("₹1,23,456.78", WeaveFormat.amount(12_345_678, "INR", locale = enIN))
    }

    @Test
    fun westernGroupingComesFromTheLocale() {
        assertEquals("\$12,345,678", WeaveFormat.amount(1_234_567_800, "USD", locale = enUS))
    }

    @Test
    fun anAmountInMajorUnitsIsNotInMinorOnes() {
        assertEquals("₹1,200.50", WeaveFormat.amount(BigDecimal("1200.5"), "INR", locale = enIN))
        assertEquals("₹1,200", WeaveFormat.amount(BigDecimal("1200"), "INR", locale = enIN))
    }

    @Test
    fun theMinusIsTheRealOne() {
        assertEquals("−₹1,200", WeaveFormat.amount(-120_000, "INR", locale = enIN))
        assertEquals("−\$1,200.50", WeaveFormat.amount(-120_050, "USD", locale = enUS))
    }

    @Test
    fun signAlwaysAddsAPlusToTheRest() {
        assertEquals("+₹1,200", WeaveFormat.amount(120_000, "INR", sign = WeaveSign.Always, locale = enIN))
        assertEquals("−₹1,200", WeaveFormat.amount(-120_000, "INR", sign = WeaveSign.Always, locale = enIN))
    }

    @Test
    fun signNeverShowsNoSignAtAll() {
        assertEquals("₹1,200", WeaveFormat.amount(-120_000, "INR", sign = WeaveSign.Never, locale = enIN))
    }

    @Test
    fun aValueThatRoundsToZeroHasNoSign() {
        assertEquals("₹0", WeaveFormat.amount(BigDecimal("-0.001"), "INR", locale = enIN))
        assertEquals("0", WeaveFormat.number(-0.4))
        assertEquals("0%", WeaveFormat.percent(-0.001))
    }

    @Test
    fun anUnknownCurrencyShowsTheCodeInsteadOfThrowing() {
        assertEquals("XYZ 1,200.50", WeaveFormat.amount(120_050, "XYZ", locale = enUS))
    }

    @Test
    fun roundingIsHalfUp() {
        assertEquals("₹1,200.51", WeaveFormat.amount(BigDecimal("1200.505"), "INR", locale = enIN))
        assertEquals("₹1.24", WeaveFormat.amount(BigDecimal("1.235"), "INR", locale = enIN))
    }

    @Test
    fun aCompactAmountKeepsTheCurrencyAndTheUnit() {
        // 120,000,000 paise is twelve lakh rupees: the Indian unit, whatever the locale.
        assertEquals("₹12L", WeaveFormat.amount(120_000_000, "INR", compact = true, locale = enIN))
        assertEquals("$1.2M", WeaveFormat.amount(120_000_000, "USD", compact = true, locale = enUS))
    }

    /** Rupees read in thousands, lakhs and crores wherever they are printed. */
    @Test
    fun rupeesCompactAsThousandsLakhsAndCrores() {
        assertEquals("₹15K", WeaveFormat.amount(BigDecimal("15000"), "INR", compact = true, locale = enIN))
        assertEquals("₹1.5L", WeaveFormat.amount(BigDecimal("150000"), "INR", compact = true, locale = enIN))
        assertEquals("₹2.3Cr", WeaveFormat.amount(BigDecimal("23000000"), "INR", compact = true, locale = enIN))
    }

    @Test
    fun theValueBelowEachRupeeStepKeepsItsUnit() {
        assertEquals("₹999", WeaveFormat.amount(BigDecimal("999"), "INR", compact = true, locale = enIN))
        assertEquals("₹99.9K", WeaveFormat.amount(BigDecimal("99900"), "INR", compact = true, locale = enIN))
        assertEquals("₹99L", WeaveFormat.amount(BigDecimal("9900000"), "INR", compact = true, locale = enIN))
        assertEquals("₹999Cr", WeaveFormat.amount(BigDecimal("9990000000"), "INR", compact = true, locale = enIN))
    }

    /** Rounding may carry into the next unit, so nothing ever reads "100K" or "100L". */
    @Test
    fun rupeeRoundingMovesUpAUnit() {
        assertEquals("₹1L", WeaveFormat.amount(BigDecimal("99950"), "INR", compact = true, locale = enIN))
        assertEquals("₹1Cr", WeaveFormat.amount(BigDecimal("9995000"), "INR", compact = true, locale = enIN))
        assertEquals("₹10Cr", WeaveFormat.amount(BigDecimal("99999999"), "INR", compact = true, locale = enIN))
    }

    @Test
    fun aboveAThousandCroreTheNumberIsGroupedTheIndianWay() {
        assertEquals("₹1,200Cr", WeaveFormat.amount(BigDecimal("12000000000"), "INR", compact = true, locale = enIN))
        assertEquals("₹1,000Cr", WeaveFormat.amount(BigDecimal("10000000000"), "INR", compact = true, locale = enIN))
    }

    @Test
    fun aNegativeCompactAmountKeepsTheMinusAndItsUnit() {
        assertEquals("−₹15K", WeaveFormat.amount(BigDecimal("-15000"), "INR", compact = true, locale = enIN))
        assertEquals("−$1.2M", WeaveFormat.amount(BigDecimal("-1200000"), "USD", compact = true, locale = enUS))
    }

    /** The currency picks the steps, not the locale: rupees in en-US, dollars in en-IN. */
    @Test
    fun theCurrencyPicksTheRupeeStepsNotTheLocale() {
        assertEquals("₹1.5L", WeaveFormat.amount(BigDecimal("150000"), "INR", compact = true, locale = enUS))
        assertEquals("$1.5M", WeaveFormat.amount(BigDecimal("1500000"), "USD", compact = true, locale = enIN))
    }

    @Test
    fun aLongMinorValueDoesNotOverflow() {
        val text = WeaveFormat.amount(Long.MIN_VALUE, "INR", compact = true, locale = enIN)
        assertTrue(text, text.startsWith("−₹") && text.endsWith("Cr"))
    }

    // endregion
    // region numbers

    @Test
    fun aNumberGroupsByItsLocale() {
        assertEquals("1,20,000", WeaveFormat.number(120_000.0, locale = enIN))
        assertEquals("120,000", WeaveFormat.number(120_000.0, locale = enUS))
    }

    @Test
    fun decimalsAreKeptEvenWhenTheyAreZeros() {
        assertEquals("12.0", WeaveFormat.number(12.0, decimals = 1))
        assertEquals("12%", WeaveFormat.percent(0.12))
    }

    @Test
    fun compactStaysKMBWithOneDecimalAndNoTrailingZero() {
        assertEquals("1K", WeaveFormat.number(1_000.0, compact = true))
        assertEquals("1.2K", WeaveFormat.number(1_234.0, compact = true))
        assertEquals("3.4M", WeaveFormat.number(3_400_000.0, compact = true))
        assertEquals("2B", WeaveFormat.number(2_000_000_000.0, compact = true))
        assertEquals("999", WeaveFormat.number(999.0, compact = true))
    }

    @Test
    fun compactRoundingMovesUpAUnit() {
        assertEquals("1M", WeaveFormat.number(999_950.0, compact = true))
        assertEquals("1K", WeaveFormat.number(999.96, compact = true))
        assertEquals("1L", WeaveFormat.number(99_950.0, compact = true, locale = enIN))
    }

    @Test
    fun aThousandOfTheLargestUnitIsGrouped() {
        assertEquals("1,200B", WeaveFormat.number(1_200_000_000_000.0, compact = true, locale = enUS))
    }

    @Test
    fun aNumberInAnIndianLocaleStepsByLakhAndCrore() {
        assertEquals("15K", WeaveFormat.number(15_000.0, compact = true, locale = enIN))
        assertEquals("1.5L", WeaveFormat.number(150_000.0, compact = true, locale = enIN))
        assertEquals("2.3Cr", WeaveFormat.number(23_000_000.0, compact = true, locale = enIN))
        assertEquals("150K", WeaveFormat.number(150_000.0, compact = true, locale = enUS))
    }

    @Test
    fun aNegativeNumberKeepsTheRealMinus() {
        assertEquals("−1,204", WeaveFormat.number(-1_204.0, locale = enUS))
        assertEquals("−1.2K", WeaveFormat.number(-1_234.0, compact = true, locale = enUS))
    }

    @Test
    fun nanAndInfinityReadAsADash() {
        assertEquals("–", WeaveFormat.number(Double.NaN))
        assertEquals("–", WeaveFormat.number(Double.POSITIVE_INFINITY))
        assertEquals("–", WeaveFormat.number(Double.NEGATIVE_INFINITY))
        assertEquals("–", WeaveFormat.percent(Double.NaN))
    }

    @Test
    fun aPercentIsTheFractionTimesAHundred() {
        assertEquals("12.5%", WeaveFormat.percent(0.125, decimals = 1))
        assertEquals("12%", WeaveFormat.percent(0.124))
        assertEquals("−12%", WeaveFormat.percent(-0.12))
        assertEquals("+12%", WeaveFormat.percent(0.12, signed = true))
    }

    // endregion
    // region files

    @Test
    fun aFileSizeStepsBy1024() {
        assertEquals("940 B", WeaveFormat.fileSize(940))
        assertEquals("1 KB", WeaveFormat.fileSize(1_024))
        assertEquals("1.4 MB", WeaveFormat.fileSize(1_468_006))
        assertEquals("1 GB", WeaveFormat.fileSize(1_024L * 1_024 * 1_024))
        assertEquals("1 TB", WeaveFormat.fileSize(1_024L * 1_024 * 1_024 * 1_024))
    }

    @Test
    fun aFileSizeThatRoundsUpChangesUnit() {
        assertEquals("1 MB", WeaveFormat.fileSize(1_048_575))
    }

    @Test
    fun aNegativeFileSizeKeepsItsSign() {
        assertEquals("−1.4 MB", WeaveFormat.fileSize(-1_468_006))
        assertEquals("−8192 PB", WeaveFormat.fileSize(Long.MIN_VALUE))
    }

    // endregion
    // region durations

    @Test
    fun zeroReadsAsZero() {
        assertEquals("0s", WeaveFormat.duration(Duration.ZERO))
        assertEquals("0 seconds", WeaveFormat.duration(Duration.ZERO, WeaveDurationStyle.Long))
        assertEquals("0:00", WeaveFormat.duration(Duration.ZERO, WeaveDurationStyle.Clock))
    }

    @Test
    fun underAMinuteReadsInSeconds() {
        assertEquals("45s", WeaveFormat.duration(Duration.ofSeconds(45)))
        assertEquals("45 seconds", WeaveFormat.duration(Duration.ofSeconds(45), WeaveDurationStyle.Long))
        assertEquals("1 second", WeaveFormat.duration(Duration.ofSeconds(1), WeaveDurationStyle.Long))
        assertEquals("0:45", WeaveFormat.duration(Duration.ofSeconds(45), WeaveDurationStyle.Clock))
        assertEquals("0:30", WeaveFormat.duration(Duration.ofSeconds(30), WeaveDurationStyle.Clock))
    }

    @Test
    fun minutesAndHoursUseTwoUnits() {
        assertEquals("1m 30s", WeaveFormat.duration(Duration.ofSeconds(90)))
        assertEquals("1 minute 30 seconds", WeaveFormat.duration(Duration.ofSeconds(90), WeaveDurationStyle.Long))
        assertEquals("1h 20m", WeaveFormat.duration(Duration.ofMinutes(80)))
        assertEquals("1 hour 20 minutes", WeaveFormat.duration(Duration.ofMinutes(80), WeaveDurationStyle.Long))
        assertEquals("2 hours", WeaveFormat.duration(Duration.ofHours(2), WeaveDurationStyle.Long))
        assertEquals("5:00", WeaveFormat.duration(Duration.ofMinutes(5), WeaveDurationStyle.Clock))
        assertEquals("1:20:00", WeaveFormat.duration(Duration.ofMinutes(80), WeaveDurationStyle.Clock))
    }

    @Test
    fun overADayUsesDaysAndKeepsGrowing() {
        assertEquals("2d 3h", WeaveFormat.duration(Duration.ofHours(51)))
        assertEquals("2 days 3 hours", WeaveFormat.duration(Duration.ofHours(51), WeaveDurationStyle.Long))
        assertEquals("1 day", WeaveFormat.duration(Duration.ofHours(24), WeaveDurationStyle.Long))
        assertEquals("25:00:00", WeaveFormat.duration(Duration.ofHours(25), WeaveDurationStyle.Clock))
    }

    @Test
    fun aNegativeDurationKeepsItsSign() {
        assertEquals("−1m 30s", WeaveFormat.duration(Duration.ofSeconds(-90)))
        assertEquals("−1:30:00", WeaveFormat.duration(Duration.ofMinutes(-90), WeaveDurationStyle.Clock))
        assertEquals("−0:30", WeaveFormat.duration(Duration.ofSeconds(-30), WeaveDurationStyle.Clock))
    }

    /** Every shown unit is zero, so the value is zero: it carries no sign, in every style. */
    @Test
    fun aDurationThatRoundsToZeroHasNoSign() {
        assertEquals("0s", WeaveFormat.duration(Duration.ofMillis(-900)))
        assertEquals("0 seconds", WeaveFormat.duration(Duration.ofMillis(-900), WeaveDurationStyle.Long))
        assertEquals("0:00", WeaveFormat.duration(Duration.ofMillis(-900), WeaveDurationStyle.Clock))
        // A sign comes back with the first whole second, even when only the minutes field shows it.
        assertEquals("−0:01", WeaveFormat.duration(Duration.ofSeconds(-1), WeaveDurationStyle.Clock))
    }

    // endregion
    // region dates and times

    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun relativeDateNamesTheDaysAroundToday() {
        assertEquals("Today", WeaveFormat.relativeDate(today, today))
        assertEquals("Tomorrow", WeaveFormat.relativeDate(today.plusDays(1), today))
        assertEquals("Yesterday", WeaveFormat.relativeDate(today.minusDays(1), today))
    }

    @Test
    fun relativeDateNamesTheWeekdayWithinAWeek() {
        assertEquals("Thursday", WeaveFormat.relativeDate(today.plusDays(3), today))
        assertEquals("Tuesday", WeaveFormat.relativeDate(today.minusDays(6), today))
        // Seven days away is a date, not a weekday.
        assertEquals("21 Dec", WeaveFormat.relativeDate(today.plusDays(7), today))
    }

    @Test
    fun relativeDatePrintsADateWithTheYearOnlyWhenItIsNotThisOne() {
        assertEquals("12 Jan", WeaveFormat.relativeDate(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 6, 1)))
        assertEquals("12 Jan 2027", WeaveFormat.relativeDate(LocalDate.of(2027, 1, 12), today))
        assertEquals("2 Dec 2027", WeaveFormat.relativeDate(LocalDate.of(2027, 12, 2), today))
    }

    @Test
    fun relativeTimeReadsJustNowUnderAMinuteEitherWay() {
        val now = Instant.parse("2026-12-14T10:00:00Z")
        assertEquals("Just now", WeaveFormat.relativeTime(now.minusSeconds(30), now, utc))
        assertEquals("Just now", WeaveFormat.relativeTime(now.plusSeconds(30), now, utc))
    }

    @Test
    fun relativeTimeCountsMinutesThenHours() {
        val now = Instant.parse("2026-12-14T10:00:00Z")
        assertEquals("5m ago", WeaveFormat.relativeTime(now.minusSeconds(300), now, utc))
        assertEquals("59m ago", WeaveFormat.relativeTime(now.minusSeconds(3_599), now, utc))
        assertEquals("2h ago", WeaveFormat.relativeTime(now.minusSeconds(2 * 3_600), now, utc))
        assertEquals("23h ago", WeaveFormat.relativeTime(now.minusSeconds(23 * 3_600 + 3_599), now, utc))
    }

    @Test
    fun relativeTimeCountsHoursAcrossMidnight() {
        val now = Instant.parse("2026-12-14T00:10:00Z")
        assertEquals("1h ago", WeaveFormat.relativeTime(now.minusSeconds(90 * 60), now, utc))
        // Past a day the date rule takes over, and two calendar days back is a weekday, not "Yesterday".
        assertEquals("Saturday", WeaveFormat.relativeTime(now.minusSeconds(25 * 3_600), now, utc))
    }

    @Test
    fun relativeTimeUsesTheDateRuleForAFutureBeyondAMinute() {
        val now = Instant.parse("2026-12-14T10:00:00Z")
        assertEquals("Today", WeaveFormat.relativeTime(now.plusSeconds(4 * 60 * 60), now, utc))
        assertEquals("Wednesday", WeaveFormat.relativeTime(now.plusSeconds(2 * 24 * 60 * 60), now, utc))
    }

    @Test
    fun relativeTimeCrossesTheYearBoundary() {
        val now = Instant.parse("2027-01-01T02:00:00Z")
        assertEquals("4h ago", WeaveFormat.relativeTime(Instant.parse("2026-12-31T22:00:00Z"), now, utc))
        assertEquals("Yesterday", WeaveFormat.relativeTime(Instant.parse("2026-12-31T00:00:00Z"), now, utc))
    }

    @Test
    fun relativeTimeCountsRealHoursOnAClockChangeDay() {
        // London moves the clock forward on 29 March 2026: 22 real hours span 23 wall-clock hours.
        val london = ZoneId.of("Europe/London")
        val now = Instant.parse("2026-03-29T21:00:00Z")
        assertEquals("22h ago", WeaveFormat.relativeTime(Instant.parse("2026-03-28T23:00:00Z"), now, london))
        // And a day and a half later the date rule has taken over.
        assertEquals("Yesterday", WeaveFormat.relativeTime(Instant.parse("2026-03-28T20:00:00Z"), now, london))
    }

    @Test
    fun aClockTimeFollowsTheUserSetting() {
        assertEquals("14:05", WeaveFormat.time(LocalTime.of(14, 5), is24Hour = true))
        assertEquals("2:05 PM", WeaveFormat.time(LocalTime.of(14, 5), is24Hour = false))
        assertEquals("00:05", WeaveFormat.time(LocalTime.of(0, 5), is24Hour = true))
        assertEquals("12:05 AM", WeaveFormat.time(LocalTime.of(0, 5), is24Hour = false))
        assertEquals("12:00 PM", WeaveFormat.time(LocalTime.NOON, is24Hour = false))
    }

    @Test
    fun aDateRangeOfOneDayReadsAsADate() {
        assertEquals("Today", WeaveFormat.dateRange(WeaveDateRange(today, today), today))
        assertEquals("12 Jan 2027", WeaveFormat.dateRange(WeaveDateRange(LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 12)), today))
    }

    @Test
    fun aDateRangeInsideOneMonthSharesTheMonth() {
        val range = WeaveDateRange(LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 18))
        assertEquals("12–18 Dec", WeaveFormat.dateRange(range, today))
    }

    @Test
    fun aDateRangeInsideOneMonthInAnotherYearShowsTheYearOnce() {
        val range = WeaveDateRange(LocalDate.of(2027, 12, 12), LocalDate.of(2027, 12, 18))
        assertEquals("12–18 Dec 2027", WeaveFormat.dateRange(range, today))
    }

    @Test
    fun aDateRangeAcrossMonthsShowsBoth() {
        val range = WeaveDateRange(LocalDate.of(2026, 11, 28), LocalDate.of(2026, 12, 3))
        assertEquals("28 Nov – 3 Dec", WeaveFormat.dateRange(range, today))
    }

    @Test
    fun aDateRangeAcrossYearsShowsTheYearOfEachDateThatIsNotTodays() {
        // 2026 is today's year, so only the second date says its own.
        assertEquals(
            "28 Dec – 3 Jan 2027",
            WeaveFormat.dateRange(WeaveDateRange(LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 3)), today),
        )
        // Both years differ from today's: each date carries its own.
        assertEquals(
            "3 Mar 2024 – 5 Apr",
            WeaveFormat.dateRange(WeaveDateRange(LocalDate.of(2024, 3, 3), LocalDate.of(2026, 4, 5)), today),
        )
        assertEquals(
            "28 Dec 2027 – 3 Jan",
            WeaveFormat.dateRange(WeaveDateRange(LocalDate.of(2027, 12, 28), LocalDate.of(2028, 1, 3)), LocalDate.of(2028, 6, 1)),
        )
    }

    @Test
    fun aDateRangeInOneYearShowsItOnceAtTheEnd() {
        val range = WeaveDateRange(LocalDate.of(2024, 3, 3), LocalDate.of(2024, 4, 5))
        assertEquals("3 Mar – 5 Apr 2024", WeaveFormat.dateRange(range, today))
        val thisYear = WeaveDateRange(LocalDate.of(2026, 3, 3), LocalDate.of(2026, 4, 5))
        assertEquals("3 Mar – 5 Apr", WeaveFormat.dateRange(thisYear, today))
    }

    // endregion
}
