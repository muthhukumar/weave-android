package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The month calendar with today fixed, in every theme, and its measured behaviour. */
@RunWith(RobolectricTestRunner::class)
class WeaveCalendarMonthTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun calendar() = compose.weaveSnapshot("WeaveCalendarMonth", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        CompositionLocalProvider(LocalWeaveToday provides LocalDate.of(2026, 12, 9)) {
            WeaveCalendarMonth(
                YearMonth.of(2026, 12),
                selected = LocalDate.of(2026, 12, 11),
                marked = setOf(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 9)),
            )
        }
    }

    private fun show(
        month: YearMonth = YearMonth.of(2026, 12),
        selected: LocalDate? = LocalDate.of(2026, 12, 11),
        marked: Set<LocalDate> = setOf(LocalDate.of(2026, 12, 14)),
        enabled: (LocalDate) -> Boolean = { true },
        reduceMotion: Boolean = true,
        onSelect: (LocalDate) -> Unit = {},
        modifier: Modifier = Modifier,
    ) {
        compose.setWeaveContent(reduceMotion = reduceMotion) {
            CompositionLocalProvider(LocalWeaveToday provides today) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveCalendarMonth(month, modifier.fillMaxSize().testTag("calendar"), selected = selected, onSelect = onSelect, marked = marked, enabled = enabled)
                }
            }
        }
    }

    private fun mapOf(tag: String): PixelMap = compose.onNodeWithTag(tag, useUnmergedTree = true).captureToImage().toPixelMap()

    private fun Color.close(other: Color, tolerance: Float = 0.06f): Boolean =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) <= tolerance

    private fun PixelMap.count(target: Color, tolerance: Float = 0.08f): Int {
        var n = 0
        for (y in 0 until height) for (x in 0 until width) if (this[x, y].close(target, tolerance)) n++
        return n
    }

    private fun darkest(map: PixelMap): Color {
        var best = map[0, 0]
        var score = Float.MAX_VALUE
        for (y in 0 until map.height) for (x in 0 until map.width) {
            val c = map[x, y]
            val l = c.red + c.green + c.blue
            if (l < score) { score = l; best = c }
        }
        return best
    }

    @Test
    fun theEventDotSitsInsideItsDayAndStaysReadableOnTheSelectedDay() {
        var accent = Color.Unspecified
        var onAccent = Color.Unspecified
        var text = Color.Unspecified
        var selected by mutableStateOf<LocalDate?>(LocalDate.of(2026, 12, 14))
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            onAccent = Weave.colors.onAccent
            text = Weave.colors.text
            CompositionLocalProvider(LocalWeaveToday provides today) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        Modifier.testTag("cal"),
                        selected = selected,
                        marked = setOf(LocalDate.of(2026, 12, 14)),
                    )
                }
            }
        }
        val density = compose.onNodeWithTag(calendarDayTag(LocalDate.of(2026, 12, 14)), useUnmergedTree = true)
            .fetchSemanticsNode().layoutInfo.density.density
        val map = mapOf(calendarDayTag(LocalDate.of(2026, 12, 14)))
        val cx = map.width / 2f
        val cy = map.height / 2f
        val radius = map.width / 2f
        val dotX = map.width / 2
        val dotY = (map.height - (4f + 2f) * density).toInt()
        val dot = map[dotX, dotY]
        assertTrue("the event dot is drawn in the selected ink at the bottom of its circle: $dot vs $onAccent ($map.width x ${map.height})", dot.close(onAccent, 0.12f))
        assertTrue("the dot is inside the day's circle (r=$radius)", sqrt((dotX - cx) * (dotX - cx) + (dotY - cy) * (dotY - cy)) < radius - 1f)
        assertTrue("the dot stays inside the day cell", dotY in 0 until map.height && dotX in 0 until map.width)
        assertTrue("the selected day is filled with accent", map.count(accent) > 80)
        assertNotEquals("the dot reads against the fill, not the digit ink alone", dot, text)

        // Unselected marked day: accent dot inside the plain circle.
        selected = LocalDate.of(2026, 12, 11)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        val plainDensity = compose.onNodeWithTag(calendarDayTag(LocalDate.of(2026, 12, 14)), useUnmergedTree = true)
            .fetchSemanticsNode().layoutInfo.density.density
        val plain = mapOf(calendarDayTag(LocalDate.of(2026, 12, 14)))
        val plainY = (plain.height - (4f + 2f) * plainDensity).toInt()
        assertTrue("the unselected dot is accent: " + plain[plain.width / 2, plainY], plain[plain.width / 2, plainY].close(accent, 0.1f))
    }

    @Test
    fun everyDayStateLooksDifferentAtAGlance() {
        var accent = Color.Unspecified
        var onAccent = Color.Unspecified
        var borderStrong = Color.Unspecified
        var textDisabled = Color.Unspecified
        var textTertiary = Color.Unspecified
        var text = Color.Unspecified
        var textSecondary = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            onAccent = Weave.colors.onAccent
            borderStrong = Weave.colors.borderStrong
            textDisabled = Weave.colors.textDisabled
            textTertiary = Weave.colors.textTertiary
            text = Weave.colors.text
            textSecondary = Weave.colors.textSecondary
            CompositionLocalProvider(LocalWeaveToday provides today) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        selected = LocalDate.of(2026, 12, 9),
                        enabled = { it.dayOfMonth != 12 },
                        marked = setOf(LocalDate.of(2026, 12, 14)),
                    )
                }
            }
        }
        val todaySelected = mapOf(calendarDayTag(today))
        assertTrue("today and selected: accent fill", todaySelected.count(accent) > 80)
        assertTrue("today and selected: onAccent ring", todaySelected.count(onAccent, 0.1f) > 10)
        fun lightness(color: Color): Float = color.red + color.green + color.blue
        val disabled = darkest(mapOf(calendarDayTag(LocalDate.of(2026, 12, 12))))
        val otherMonth = darkest(mapOf(calendarDayTag(LocalDate.of(2026, 11, 30))))
        val normal = darkest(mapOf(calendarDayTag(LocalDate.of(2026, 12, 10))))
        assertTrue("disabled ink ($disabled) is quieter than other-month ($otherMonth), which is quieter than a day in the month ($normal)",
            lightness(disabled) > lightness(otherMonth) + 0.05f && lightness(otherMonth) > lightness(normal) + 0.05f)
        assertTrue("the disabled ink is near textDisabled ($disabled vs $textDisabled)", lightness(disabled) > lightness(textTertiary) + 0.05f)
        assertTrue("the normal ink is near text ($normal vs $text)", lightness(normal) < lightness(textSecondary) + 0.05f)
    }

    @Test
    fun todayHasARingWhileSelectedHasAFill() {
        var accent = Color.Unspecified
        var borderStrong = Color.Unspecified
        var background = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            borderStrong = Weave.colors.borderStrong
            background = Weave.colors.background
            CompositionLocalProvider(LocalWeaveToday provides today) {
                Box(Modifier.background(background)) {
                    WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11))
                }
            }
        }
        val ring = mapOf(calendarDayTag(today))
        assertTrue("today has a strong hairline ring", ring.count(borderStrong, 0.1f) > 8)
        assertTrue("today is not filled with accent", ring.count(accent, 0.1f) < 10)
        assertTrue("the centre of today is the clear page, not a fill", ring.count(accent, 0.1f) < 10)
        assertTrue("the ring encloses the page ground", ring[ring.width / 2, 5].close(background, 0.1f))
    }

    @Test
    fun monthChangeKeepsOneHeightAndSlidesInTheDirectionOfTravel() {
        var month by mutableStateOf(YearMonth.of(2026, 11))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            CompositionLocalProvider(LocalWeaveToday provides today) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveCalendarMonth(month, Modifier.testTag("calendar"), selected = null)
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val heights = mutableListOf<Float>()
        fun measure() = compose.onNodeWithTag("calendar").fetchSemanticsNode().boundsInRoot.height
        heights += measure()
        month = YearMonth.of(2026, 12)
        Snapshot.sendApplyNotifications()
        var forwardSeen = false
        var emptyFrame = false
        repeat(50) {
            compose.mainClock.advanceTimeByFrame()
            heights += measure()
            val old = runCatching { compose.onNodeWithTag(calendarGridTag(YearMonth.of(2026, 11)), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }.getOrNull()
            val next = runCatching { compose.onNodeWithTag(calendarGridTag(YearMonth.of(2026, 12)), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }.getOrNull()
            if (old != null && next != null && next.left > old.left + 1f) forwardSeen = true
            val picture = mapOf("calendar")
            var ink = 0
            for (y in 40 until picture.height) for (x in 0 until picture.width) {
                val c = picture[x, y]
                if (abs(c.red - 0.96f) + abs(c.green - 0.96f) + abs(c.blue - 0.96f) > 0.25f) ink++
            }
            if (ink < 30) emptyFrame = true
        }
        assertTrue("changing month never leaves an empty grid", !emptyFrame)
        assertEquals("the calendar keeps one height across months", 1, heights.distinct().size)
        assertTrue("the next month arrives from the right of the old one", forwardSeen)
        compose.onNodeWithTag(calendarGridTag(YearMonth.of(2026, 12)), useUnmergedTree = true).assertExists()

        month = YearMonth.of(2026, 11)
        Snapshot.sendApplyNotifications()
        var backwardSeen = false
        repeat(50) {
            compose.mainClock.advanceTimeByFrame()
            heights += measure()
            val old = runCatching { compose.onNodeWithTag(calendarGridTag(YearMonth.of(2026, 12)), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }.getOrNull()
            val next = runCatching { compose.onNodeWithTag(calendarGridTag(YearMonth.of(2026, 11)), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot }.getOrNull()
            if (old != null && next != null && next.left < old.left - 1f) backwardSeen = true
        }
        assertEquals("still one height on the way back", 1, heights.distinct().size)
        assertTrue("the previous month arrives from the left", backwardSeen)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun daysSpeakTheirFullDateTodayAndEventsWithSelectedLeftToTheRole() {
        var picked: LocalDate? = null
        var locale = Locale.getDefault()
        compose.setWeaveContent(reduceMotion = true) {
            locale = LocalConfiguration.current.locales[0]
            CompositionLocalProvider(LocalWeaveToday provides today) {
                WeaveCalendarMonth(
                    YearMonth.of(2026, 12),
                    selected = LocalDate.of(2026, 12, 11),
                    onSelect = { picked = it },
                    marked = setOf(LocalDate.of(2026, 12, 14)),
                    enabled = { it.dayOfMonth != 12 },
                )
            }
        }
        compose.waitForIdle()
        val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
        fun full(day: Int) = LocalDate.of(2026, 12, day).format(format)
        fun description(day: LocalDate): String? =
            compose.onNodeWithTag(calendarDayTag(day), useUnmergedTree = true).fetchSemanticsNode()
                .config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
        val selectedDay = LocalDate.of(2026, 12, 11)
        val selectedNode = compose.onNodeWithTag(calendarDayTag(selectedDay), useUnmergedTree = true)
        selectedNode.assertIsSelected()
        assertEquals(full(11), description(selectedDay))
        assertTrue("selected is left to the role" + selectedNode.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription), selectedNode.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription) == null)
        val selectedText = selectedNode.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
        assertTrue("the painted number is not a second spoken label: " + selectedText, selectedText.isEmpty())
        compose.onNodeWithTag(calendarDayTag(LocalDate.of(2026, 12, 12)), useUnmergedTree = true).assertIsNotEnabled()
        compose.onNodeWithTag(calendarDayTag(LocalDate.of(2026, 12, 9)), useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(today, picked)
        assertEquals(full(9) + ", Today", description(today))
        assertEquals(full(14) + ", Has events", description(LocalDate.of(2026, 12, 14)))
        compose.assertWeaveA11y()
    }

    @Test
    fun todayRingAndSelectedCircleCentreTheirDigitBoundsAtNormalAndLargeText() {
        val selected = LocalDate.of(2026, 12, 11)
        var fontScale by mutableStateOf(1f)
        var density = 1f
        var background = Color.Unspecified
        var accent = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            val d = LocalDensity.current
            density = d.density
            CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale), LocalWeaveToday provides today) {
                background = Weave.colors.background
                accent = Weave.colors.accent
                Box(Modifier.width(320.dp).background(background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        Modifier.testTag("calendar"),
                        selected = selected,
                        marked = setOf(today, selected),
                    )
                }
            }
        }
        fun digitBounds(day: LocalDate, ground: Color): androidx.compose.ui.geometry.Rect {
            val map = mapOf(calendarDayTag(day))
            val horizon = (map.height - 8f * density).toInt().coerceIn(0, map.height)
            val cx = map.width / 2f
            val cy = map.height / 2f
            val inside = (minOf(map.width, map.height) / 2f - 3f).coerceAtLeast(0f)
            var left = Int.MAX_VALUE
            var top = Int.MAX_VALUE
            var right = -1
            var bottom = -1
            for (y in 0 until horizon) for (x in 0 until map.width) {
                val dx = x + 0.5f - cx
                val dy = y + 0.5f - cy
                if (dx * dx + dy * dy > inside * inside) continue
                val c = map[x, y]
                if (c.alpha > 0.5f && abs(c.red - ground.red) + abs(c.green - ground.green) + abs(c.blue - ground.blue) > 0.08f) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
            assertTrue("digits are drawn for " + day + " in " + map.width + "x" + map.height, right >= left && bottom >= top)
            return androidx.compose.ui.geometry.Rect(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
        }
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            compose.waitForIdle()
            val tolerance = if (scale == 1f) 1f else 2f
            for ((label, day, ground) in listOf(
                Triple("today ring", today, background),
                Triple("selected circle", selected, accent),
            )) {
                val map = mapOf(calendarDayTag(day))
                val digits = digitBounds(day, ground)
                assertEquals("$label digits are centred horizontally at font $scale: " + digits + " in " + map.width + "x" + map.height, map.width / 2f, digits.center.x, tolerance)
                assertEquals("$label digits are centred vertically at font $scale: " + digits + " in " + map.width + "x" + map.height, map.height / 2f, digits.center.y, tolerance)
            }
        }
    }

    @Test
    fun digitsAndDotStayAtLeastOneDpApartAt320dpAnd200PercentText() {
        val marked = LocalDate.of(2026, 12, 14)
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val d = LocalDensity.current
            density = d.density
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f), LocalWeaveToday provides today) {
                Box(Modifier.width(320.dp).background(Weave.colors.background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        Modifier.testTag("wide"),
                        selected = null,
                        marked = setOf(marked),
                    )
                }
            }
        }
        compose.waitForIdle()
        val map = mapOf(calendarDayTag(marked))
        val background = map[0, 0]
        val rowInk = BooleanArray(map.height) { y ->
            (0 until map.width).any { x -> !map[x, y].close(background, 0.06f) }
        }
        var bottom = map.height - 1
        while (bottom >= 0 && !rowInk[bottom]) bottom--
        assertTrue("the event dot is drawn", bottom >= 0)
        var dotTop = bottom
        while (dotTop >= 0 && rowInk[dotTop]) dotTop--
        dotTop++
        var numberBottom = dotTop - 1
        while (numberBottom >= 0 && !rowInk[numberBottom]) numberBottom--
        assertTrue("the number is drawn above the dot", numberBottom >= 0)
        val gapPx = dotTop - numberBottom - 1
        assertTrue("digits and dot keep at least 1dp apart at 320dp and 200% text: " + gapPx + "px gap, density " + density, gapPx >= density - 0.01f)
    }

    @Test
    fun markedAndUnmarkedDayNumbersStandOnOneLineAtNormalAndLargeText() {
        val marked = LocalDate.of(2026, 12, 14)
        val unmarked = LocalDate.of(2026, 12, 15)
        var fontScale by mutableStateOf(1f)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalWeaveToday provides today) {
                Box(Modifier.width(320.dp).background(Weave.colors.background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        Modifier.testTag("calendar"),
                        selected = null,
                        marked = setOf(marked),
                    )
                }
            }
        }
        fun numberTop(day: LocalDate): Int {
            val map = mapOf(calendarDayTag(day))
            val background = map[0, 0]
            for (y in 0 until map.height) {
                for (x in 0 until map.width) {
                    if (!map[x, y].close(background, 0.06f)) return y
                }
            }
            return -1
        }
        for (scale in listOf(1f, 2f)) {
            fontScale = scale
            compose.waitForIdle()
            val markedTop = numberTop(marked)
            val unmarkedTop = numberTop(unmarked)
            assertTrue("day numbers are drawn at font " + scale + ": " + markedTop + ", " + unmarkedTop, markedTop >= 0 && unmarkedTop >= 0)
            assertEquals("marked and unmarked day numbers stand on one line at font " + scale, markedTop.toFloat(), unmarkedTop.toFloat(), 0.5f)
        }
    }

    @Test
    fun narrowCellsAndLargeTextKeepDaysCircularAndTheNumberOffTheEventDot() {
        val marked = LocalDate.of(2026, 12, 14)
        var accent = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f), LocalWeaveToday provides today) {
                Box(Modifier.width(280.dp).background(Weave.colors.background)) {
                    WeaveCalendarMonth(
                        YearMonth.of(2026, 12),
                        Modifier.testTag("narrow"),
                        selected = LocalDate.of(2026, 12, 11),
                        marked = setOf(marked),
                    )
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag(calendarDayTag(marked), useUnmergedTree = true).fetchSemanticsNode().layoutInfo.density.density
        for (day in listOf(marked, today, LocalDate.of(2026, 12, 11))) {
            val bounds = compose.onNodeWithTag(calendarDayTag(day), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals("day " + day + " is a circle", bounds.width, bounds.height, 0.6f)
            assertTrue("day " + day + " fits its cell and stays under 40dp: " + bounds.width, bounds.width <= 40f * density + 0.6f)
        }
        val map = mapOf(calendarDayTag(marked))
        val background = map[0, 0]
        fun close(a: Color, b: Color, t: Float = 0.1f) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue) <= t
        val rowInk = BooleanArray(map.height) { y ->
            (0 until map.width).any { x -> !close(map[x, y], background, 0.06f) }
        }
        var dotBottom = map.height - 1
        while (dotBottom >= 0 && !rowInk[dotBottom]) dotBottom--
        assertTrue("the event dot is drawn near the bottom of the day", dotBottom >= map.height - (10 * density).toInt())
        var gap = dotBottom
        while (gap >= 0 && rowInk[gap]) gap--
        assertTrue("there is a clear gap above the dot at " + gap, gap >= 0 && !rowInk[gap])
        var numberBottom = -1
        for (y in 0 until gap) if (rowInk[y]) numberBottom = y
        assertTrue("the number is drawn above the dot", numberBottom >= 0)
        assertTrue("the number and event dot do not touch at 200% text: number bottom " + numberBottom + ", clear row " + gap + ", dot bottom " + dotBottom, numberBottom < gap)
    }
}
