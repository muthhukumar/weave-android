package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.internal.barChartSummary
import com.muthukumar.weave.components.internal.chartY
import com.muthukumar.weave.components.internal.domainMax
import com.muthukumar.weave.components.internal.domainMin
import com.muthukumar.weave.components.internal.heatmapSummary
import com.muthukumar.weave.components.internal.lineChartSummary
import com.muthukumar.weave.components.internal.dotArrival
import com.muthukumar.weave.components.internal.labelStep
import com.muthukumar.weave.components.internal.monotoneSegments
import com.muthukumar.weave.components.internal.stackedBarSummary
import com.muthukumar.weave.components.internal.stackedSegmentWidths
import com.muthukumar.weave.components.internal.withTabularFigures
import com.muthukumar.weave.testing.assertWeaveA11y
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Measured behaviour of the charts: geometry, baseline, draw-in, morph, summaries, heatmap steps and edges. */
@RunWith(RobolectricTestRunner::class)
class WeaveChartsBehaviorTest {
    @get:Rule val compose = createComposeRule()

    private val light: WeaveMode = TestThemes.default.modes.first { !it.isDark }
    private val dark: WeaveMode = TestThemes.default.modes.first { it.isDark }

    private fun Color.dist(other: Color): Float =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue)

    private fun capture(tag: String = "frame"): PixelMap =
        compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun inkCount(map: PixelMap, ground: Color, threshold: Float = 0.1f): Int {
        var count = 0
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (map[x, y].dist(ground) > threshold) count++
        }
        return count
    }

    private fun setIn(mode: WeaveMode, reduceMotion: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = mode, reduceMotion = reduceMotion) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) { content() }
            }
        }
    }

    /** A monotone curve never leaves the range of the two points around it, and has a real slope at every join. */
    @Test
    fun monotoneCurveNeverLeavesTheRangeOfItsNeighbours() {
        val values = listOf(3f, 5f, 4f, 7f, 6f, 8f, 2f, 9f, 5f, 10f, 10f, 7f)
        val points = values.mapIndexed { i, v -> Offset(i.toFloat() * 20f, 100f - v * 5f) }
        val segments = monotoneSegments(points)
        assertEquals(values.size - 1, segments.size)
        for ((i, seg) in segments.withIndex()) {
            val low = minOf(seg.y0, seg.y1) - 0.02f
            val high = maxOf(seg.y0, seg.y1) + 0.02f
            for (step in 0..40) {
                val t = step / 40f
                val y = seg.yAt(t)
                assertTrue("segment $i leaves neighbours at t=$t: $y not in $low..$high", y in low..high)
                val x = seg.xAt(t)
                assertTrue("segment $i x moves outside its interval at t=$t: $x", x >= seg.x0 - 0.05f && x <= seg.x1 + 0.05f)
            }
            if (values[i] == values[i + 1]) {
                assertTrue("flat segment $i is not flat", abs(seg.yAt(0.5f) - seg.y0) < 0.02f)
            }
        }
        // At a point that is not a local peak or valley, the curve has a real slope on both sides (not a flat step).
        for (i in 1 until values.size - 1) {
            val strict = values[i] != values[i - 1] && values[i] != values[i + 1]
            val extremum = (values[i] > values[i - 1] && values[i] > values[i + 1]) ||
                (values[i] < values[i - 1] && values[i] < values[i + 1])
            if (strict && !extremum) {
                assertTrue("incoming slope at point $i is flat", abs(segments[i - 1].c2y - segments[i - 1].y1) > 0.001f)
                assertTrue("outgoing slope at point $i is flat", abs(segments[i].c1y - segments[i].y0) > 0.001f)
            }
        }
        // The slope just before and just after every inner point is the same (no kink).
        for (i in 1 until segments.size) {
            val before = 3f * (segments[i - 1].y1 - segments[i - 1].c2y)
            val after = 3f * (segments[i].c1y - segments[i].y0)
            assertTrue("kink at inner point $i: before=$before after=$after", abs(before - after) < 0.02f)
        }
        assertTrue(dotArrival(0.8f) == 0f && dotArrival(0.9f) in 0.01f..0.99f && dotArrival(1f) == 1f)
    }

    /** With negative values the baseline sits at zero inside the plot, not at the bottom edge. */
    @Test
    fun baselineIsAtZeroWithNegativeValues() {
        val lo = domainMin(-4f, 3f, 0.08f)
        val hi = domainMax(-4f, 3f, 0.08f)
        val zero = chartY(0f, lo, hi, 10f, 110f)
        assertTrue("zero is inside the plot", zero in 15f..105f)
        assertTrue("negative values sit below zero", chartY(-4f, lo, hi, 10f, 110f) > zero)
        assertTrue("positive values sit above zero", chartY(3f, lo, hi, 10f, 110f) < zero)

        var bg = Color.Unspecified
        var axis = Color.Unspecified
        setIn(light, reduceMotion = true) {
            bg = Weave.colors.background
            axis = Weave.colors.chartAxis
            Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                WeaveLineChart(
                    listOf(WeaveSeries("Net", listOf(-4f, 3f, -2f, 2f))),
                    Modifier.width(Weave.space.space18 * 3),
                    height = Weave.space.space18 * 2,
                    legend = false,
                )
            }
        }
        val map = capture()
        fun coverage(y: Int): Float {
            var count = 0
            for (x in 0 until map.width) if (map[x, y].dist(bg) > 0.02f) count++
            return count.toFloat() / map.width
        }
        val rows = (0 until map.height).filter { coverage(it) > 0.85f }
        assertTrue("a solid grid and baseline are drawn (rows $rows)", rows.size >= 3)
        val axisRow = rows.maxBy { y ->
            var score = 0f
            for (x in 0 until map.width) score += (1f - map[x, y].dist(axis).coerceAtMost(1f))
            score
        }
        assertTrue("the zero baseline is inside the plot at y=$axisRow of ${map.height}", axisRow > map.height * 0.15f && axisRow < map.height * 0.75f)
        var below = 0
        for (y in (axisRow + 2) until map.height) for (x in 0 until map.width) {
            if (map[x, y].dist(bg) > 0.15f && map[x, y].dist(axis) > 0.15f) below++
        }
        assertTrue("the negative part of the line is drawn below the zero baseline", below > 10)
    }

    /** After the chart's saveable state is restored it does not draw in again: the bars are already there. */
    @Test
    fun chartDoesNotDrawInAgainAfterStateIsRestored() {
        val restoration = StateRestorationTester(compose)
        var bg = Color.Unspecified
        compose.mainClock.autoAdvance = false
        restoration.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    Box(Modifier.testTag("bars").width(Weave.space.space18 * 3)) {
                        WeaveBarChart(
                            listOf(4f, 2f),
                            listOf("A", "B"),
                            height = Weave.space.space14,
                            color = Weave.colors.accent,
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_200)
        compose.mainClock.advanceTimeByFrame()
        val settled = inkCount(capture("bars"), bg)
        assertTrue("the bars are visible once settled ($settled)", settled > 100)
        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeByFrame()
        val restored = inkCount(capture("bars"), bg)
        assertTrue("after restore the bars are already drawn ($restored vs $settled)", restored >= settled - 30)
    }

    private fun barHeight(map: PixelMap, leftHalf: Boolean, ground: Color, bar: Color): Int {
        val from = if (leftHalf) 0 else map.width / 2
        val to = if (leftHalf) map.width / 2 else map.width
        var minY = Int.MAX_VALUE
        var maxY = -1
        for (y in 0 until map.height) for (x in from until to) {
            if (map[x, y].dist(bar) < 0.12f) {
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        return if (maxY < minY) 0 else maxY - minY + 1
    }

    /** A same-count change morphs from the heights on screen instead of jumping to the new values. */
    @Test
    fun morphStartsFromTheValuesOnScreen() {
        var values by mutableStateOf(listOf(2f, 1f))
        var bg = Color.Unspecified
        var bar = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    bar = Weave.colors.accent
                    Box(Modifier.testTag("bars").width(Weave.space.space18 * 3)) {
                        WeaveBarChart(values, listOf("A", "B"), height = Weave.space.space18 * 2, color = bar)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val before = barHeight(capture("bars"), true, bg, bar)
        assertTrue("initial first bar is tall ($before)", before > 40)
        compose.runOnUiThread { values = listOf(1f, 2f) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val early = barHeight(capture("bars"), true, bg, bar)
        assertTrue("the first bar starts from its on-screen height ($early vs $before)", early > before * 0.8f)
        compose.mainClock.advanceTimeBy(1_500)
        compose.mainClock.advanceTimeByFrame()
        val after = barHeight(capture("bars"), true, bg, bar)
        assertTrue("the first bar settles at half height ($after vs $before)", after.toFloat() in (before * 0.35f)..(before * 0.65f))
    }

    /** Any positive heatmap value is visibly different from empty, in even steps, in both light and dark modes. */
    @Test
    fun smallHeatmapValueDiffersFromEmptyInBothModes() {
        val values = listOf(0f, 0.01f, 0.21f, 0.41f, 0.61f, 0.81f)
        var mode by mutableStateOf(light)
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = mode, reduceMotion = true) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    Box(Modifier.testTag("heat").width(Weave.space.space18 * 3)) {
                        WeaveHeatmap(values, columns = values.size)
                    }
                }
            }
        }
        for (m in TestThemes.default.modes) {
            mode = m
            compose.waitForIdle()
            val map = capture("heat")
            val cell = map.width / values.size
            val y = map.height / 2
            val colours = values.indices.map { i -> map[i * cell + cell / 2, y] }
            val empty = colours[0]
            val distances = colours.drop(1).map { it.dist(empty) }
            assertTrue("${m.key}: a tiny positive value is visible ($distances)", distances.first() > 0.03f)
            for (i in 1 until distances.size) {
                assertTrue("${m.key}: heat steps rise evenly and visibly ($distances)", distances[i] > distances[i - 1] + 0.01f)
            }
        }
    }

    @Test
    fun barLabelsSkipRatherThanCutOff() {
        assertEquals(2, labelStep(listOf(80f, 80f, 90f, 80f, 80f, 90f, 80f), slotWidth = 52f, gap = 4f))
        assertEquals(3, labelStep(List(30) { 20f }, slotWidth = 10f, gap = 4f))
        assertEquals(1, labelStep(listOf(10f, 10f, 10f), slotWidth = 40f, gap = 4f))
        assertEquals(7, labelStep(List(7) { 200f }, slotWidth = 30f, gap = 4f))
    }

    @Test
    fun stackedBarKeepsGapAndTinyPartVisible() {
        val widths = stackedSegmentWidths(listOf(1200f, 3f, 400f), totalWidth = 300f, gap = 2f, minWidth = 4f)
        assertTrue("every positive part is visible: $widths", widths.all { it > 0f })
        assertTrue("the tiny part keeps at least the minimum width", widths[1] >= 4f - 0.05f)
        assertTrue("widths and gaps fill the bar", abs(widths.sum() + 2f * 2f - 300f) < 0.2f)
        assertTrue(widths[0] > widths[2] && widths[2] > widths[1])
        val zero = stackedSegmentWidths(listOf(0f, -2f, 0f), 300f, 2f, 4f)
        assertTrue("zero and negative values draw nothing", zero.all { it == 0f })

        var bg = Color.Unspecified
        var first = Color.Unspecified
        var tiny = Color.Unspecified
        var barHeight = 0f
        var inset = 0f
        setIn(light, reduceMotion = true) {
            bg = Weave.colors.background
            first = Weave.colors.palette[0]
            tiny = Weave.colors.palette[1]
            barHeight = Weave.space.space3.value
            inset = Weave.space.space4.value
            Box(Modifier.padding(Weave.space.space4)) {
                Box(Modifier.width(Weave.space.space18 * 4).testTag("frame")) {
                    WeaveStackedBar(
                        listOf(
                            WeaveSegment("Rent", 1200f, first),
                            WeaveSegment("Tiny", 3f, tiny),
                            WeaveSegment("Food", 400f, Weave.colors.palette[2]),
                        ),
                    )
                }
            }
        }
        val map = capture("frame")
        val width = map.width.toFloat()
        val y = (barHeight / 2f).toInt().coerceIn(0, map.height - 1)
        val widthsPx = stackedSegmentWidths(listOf(1200f, 3f, 400f), width, 2f, 4f)
        val tinyCenter = (widthsPx[0] + 2f + widthsPx[1] / 2f).toInt()
        val leftGap = (widthsPx[0] + 1f).toInt()
        val rightGap = (widthsPx[0] + 2f + widthsPx[1] + 1f).toInt()
        assertTrue("the tiny part is painted in its colour", map[tinyCenter, y].dist(tiny) < 0.15f)
        assertTrue("the gap shows the ground between parts", map[leftGap, y].dist(bg) < 0.08f)
        assertTrue("the second gap shows the ground between parts", map[rightGap, y].dist(bg) < 0.08f)
    }

    @Test
    fun chartSummariesAreReadByScreenReaders() {
        setIn(light, reduceMotion = true) {
            Column {
                WeaveLineChart(
                    listOf(
                        WeaveSeries("Done", listOf(2f, 8f, 4f)),
                        WeaveSeries("Added", listOf(3f, 5f, 6f)),
                    ),
                )
                WeaveBarChart(listOf(3f, 5f), listOf("Mon", "Tue"))
                WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f)))
                WeaveHeatmap(listOf(0f, 0.5f, 1f), columns = 3)
                WeaveSparkline(listOf(1f, 3f, 2f))
            }
        }
        compose.assertWeaveA11y()
        val descriptions = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().flatMap { it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        assertTrue("Line summary read: $descriptions", descriptions.any { it == "Line chart, 2 series over 3 points: Done 2 to 8, last 4; Added 3 to 6, last 6." })
        assertTrue("Bar summary read: $descriptions", descriptions.any { it == "Bar chart of 2 bars: Mon 3, Tue 5." })
        assertTrue("Stacked summary read: $descriptions", descriptions.any { it == "Stacked bar: Rent 1200, Food 400." })
        assertTrue("Heatmap summary read: $descriptions", descriptions.any { it == "Heatmap, 3 cells, 2 shaded, 0.5 to 1." })
        assertTrue("Sparkline beside a number is decorative", descriptions.none { it.contains("Sparkline") })
        val looseText = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
            .fetchSemanticsNodes()
        assertTrue("chart labels are not read as loose text", looseText.isEmpty())
    }

    @Test
    fun customChartDescriptionsReplaceSummaries() {
        setIn(light, reduceMotion = true) {
            Column {
                WeaveLineChart(listOf(WeaveSeries("Done", listOf(1f, 2f))), contentDescription = "Spending is up")
                WeaveSparkline(listOf(1f, 3f, 2f), contentDescription = "Trending up to 3")
            }
        }
        compose.assertWeaveA11y()
        assertTrue(compose.onAllNodesWithContentDescription("Spending is up", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue(compose.onAllNodesWithContentDescription("Trending up to 3", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
    }

    private fun assertCasesInsideFrame(
        cases: List<Pair<String, @Composable () -> Unit>>,
        wrap: LayoutDirection = LayoutDirection.Ltr,
        darkMode: Boolean = false,
    ) {
        var active by mutableStateOf(0)
        var bg = Color.Unspecified
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = if (darkMode) dark else light, reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides wrap) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        bg = Weave.colors.background
                        Box(Modifier.testTag("outer")) {
                            Box(Modifier.padding(Weave.space.space6)) {
                                Box(Modifier.testTag("frame")) { cases[active].second() }
                            }
                        }
                    }
                }
            }
        }
        for (i in cases.indices) {
            active = i
            compose.waitForIdle()
            val outer = compose.onNodeWithTag("outer").captureToImage().toPixelMap()
            val frameBounds = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
            val outerBounds = compose.onNodeWithTag("outer").fetchSemanticsNode().boundsInRoot
            val left = (frameBounds.left - outerBounds.left).toInt() - 1
            val top = (frameBounds.top - outerBounds.top).toInt() - 1
            val right = (frameBounds.right - outerBounds.left).toInt() + 1
            val bottom = (frameBounds.bottom - outerBounds.top).toInt() + 1
            var outside = 0
            for (y in 0 until outer.height) for (x in 0 until outer.width) {
                if (x in left..right && y in top..bottom) continue
                if (outer[x, y].dist(bg) > 0.06f) outside++
            }
            assertTrue("edge case '${cases[i].first}' paints outside its bounds ($outside pixels)", outside == 0)
        }
    }

    @Composable
    private fun Modifier.edgeWidth(): Modifier = width(Weave.space.space18 * 3)

    @Composable
    private fun Modifier.edgeHeight(): Modifier = height(Weave.space.space6)

    @Test
    fun everyEdgeCaseDrawsInsideItsBounds() {
        val longLabels = List(31) { i -> "A very long label for day number $i that must not overflow" }
        val cases = listOf<Pair<String, @Composable () -> Unit>>(
            "line empty" to { WeaveLineChart(emptyList(), Modifier.edgeWidth()) },
            "line empty series" to { WeaveLineChart(listOf(WeaveSeries("A", emptyList())), Modifier.edgeWidth()) },
            "line one" to { WeaveLineChart(listOf(WeaveSeries("A", listOf(5f))), Modifier.edgeWidth()) },
            "line equal" to { WeaveLineChart(listOf(WeaveSeries("A", List(8) { 5f })), Modifier.edgeWidth()) },
            "line zero" to { WeaveLineChart(listOf(WeaveSeries("A", List(8) { 0f })), Modifier.edgeWidth()) },
            "line negative" to { WeaveLineChart(listOf(WeaveSeries("A", listOf(-4f, 2f, -1f, 3f))), Modifier.edgeWidth()) },
            "line many" to { WeaveLineChart(listOf(WeaveSeries("A", List(40) { it - 12f }), WeaveSeries("A", List(40) { 10f - it })), Modifier.edgeWidth()) },
            "bar empty" to { WeaveBarChart(emptyList(), emptyList(), Modifier.edgeWidth()) },
            "bar one" to { WeaveBarChart(listOf(5f), listOf("Only"), Modifier.edgeWidth()) },
            "bar equal" to { WeaveBarChart(List(7) { 4f }, List(7) { "Day $it" }, Modifier.edgeWidth()) },
            "bar zero" to { WeaveBarChart(List(7) { 0f }, List(7) { "Day $it" }, Modifier.edgeWidth()) },
            "bar negative" to { WeaveBarChart(listOf(-4f, 2f, -1f), listOf("A", "B", "C"), Modifier.edgeWidth()) },
            "bar many long labels" to { WeaveBarChart(List(31) { it.toFloat() }, longLabels, Modifier.edgeWidth()) },
            "stacked empty" to { WeaveStackedBar(emptyList(), Modifier.edgeWidth()) },
            "stacked one" to { WeaveStackedBar(listOf(WeaveSegment("Only", 5f)), Modifier.edgeWidth()) },
            "stacked zero" to { WeaveStackedBar(listOf(WeaveSegment("A", 0f), WeaveSegment("B", 0f)), Modifier.edgeWidth()) },
            "stacked negative" to { WeaveStackedBar(listOf(WeaveSegment("A", -3f), WeaveSegment("B", 4f)), Modifier.edgeWidth()) },
            "stacked many" to { WeaveStackedBar(List(32) { WeaveSegment("Part $it", if (it == 3) 0.001f else it + 1f) }, Modifier.edgeWidth()) },
            "stacked long labels" to { WeaveStackedBar(listOf(WeaveSegment("A very long segment label that wraps", 10f), WeaveSegment("Another long label", 5f)), Modifier.edgeWidth()) },
            "spark empty" to { WeaveSparkline(emptyList(), Modifier.edgeWidth()) },
            "spark one" to { WeaveSparkline(listOf(5f), Modifier.edgeWidth()) },
            "spark equal" to { WeaveSparkline(List(8) { 5f }, Modifier.edgeWidth()) },
            "spark zero" to { WeaveSparkline(List(8) { 0f }, Modifier.edgeWidth()) },
            "spark negative" to { WeaveSparkline(listOf(-4f, 2f, -1f, 3f), Modifier.edgeWidth()) },
            "spark many" to { WeaveSparkline(List(40) { it - 12f }, Modifier.edgeWidth()) },
            "spark equal narrow" to { WeaveSparkline(List(8) { 5f }, Modifier.edgeHeight()) },
            "heat empty" to { WeaveHeatmap(emptyList(), columns = 7, modifier = Modifier.edgeWidth()) },
            "heat one" to { WeaveHeatmap(listOf(0.5f), columns = 7, modifier = Modifier.edgeWidth()) },
            "heat equal" to { WeaveHeatmap(List(14) { 0.5f }, columns = 7, modifier = Modifier.edgeWidth()) },
            "heat zero" to { WeaveHeatmap(List(14) { 0f }, columns = 7, modifier = Modifier.edgeWidth()) },
            "heat negative" to { WeaveHeatmap(listOf(-1f, 0f, 0.5f, 2f), columns = 2, modifier = Modifier.edgeWidth()) },
            "heat many" to { WeaveHeatmap(List(84) { (it % 9) / 8f }, columns = 7, modifier = Modifier.edgeWidth()) },
        )
        assertCasesInsideFrame(cases)
    }

    @Test
    fun chartsFlowRightToLeftWithoutLeavingBounds() {
        val cases = listOf<Pair<String, @Composable () -> Unit>>(
            "line" to { WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 5f, 3f))), Modifier.edgeWidth()) },
            "bar" to { WeaveBarChart(listOf(3f, 5f, 2f), listOf("الاثنين", "الثلاثاء", "الأربعاء"), Modifier.edgeWidth()) },
            "stacked" to { WeaveStackedBar(listOf(WeaveSegment("إيجار", 1200f), WeaveSegment("طعام", 400f)), Modifier.edgeWidth()) },
            "spark" to { WeaveSparkline(listOf(1f, 3f, 2f), Modifier.edgeWidth()) },
            "heat" to { WeaveHeatmap(List(14) { (it % 5) / 4f }, columns = 7, modifier = Modifier.edgeWidth()) },
        )
        assertCasesInsideFrame(cases, wrap = LayoutDirection.Rtl)
    }

    @Test
    fun darkChartsDrawInsideBounds() {
        assertCasesInsideFrame(
            listOf<Pair<String, @Composable () -> Unit>>(
                "bar" to { WeaveBarChart(listOf(3f, 5f, 2f), listOf("A", "B", "C"), Modifier.edgeWidth()) },
                "heat" to { WeaveHeatmap(List(14) { (it % 5) / 4f }, columns = 7, modifier = Modifier.edgeWidth()) },
            ),
            wrap = LayoutDirection.Rtl,
            darkMode = true,
        )
    }

    @Test
    fun chartsDrawInWithVisibleFrames() {
        var bg = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    Box(Modifier.testTag("line").width(Weave.space.space18 * 3)) {
                        WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 8f, 4f, 7f))), height = Weave.space.space18 * 2, legend = false)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val first = inkCount(capture("line"), bg)
        val counts = mutableListOf(first)
        repeat(10) {
            compose.mainClock.advanceTimeByFrame()
            counts += inkCount(capture("line"), bg)
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val settled = inkCount(capture("line"), bg)
        assertTrue("the line draws in over several frames: $counts settled=$settled", counts.distinct().size > 4)
        assertTrue("the first frame is partial (${counts.first()} of $settled)", counts.first() < settled * 0.85f)
        val restBefore = capture("line")
        compose.mainClock.advanceTimeByFrame()
        val restAfter = capture("line")
        var diff = 0
        for (y in 0 until restBefore.height) for (x in 0 until restBefore.width) if (restBefore[x, y] != restAfter[x, y]) diff++
        assertTrue("nothing keeps moving at rest ($diff pixels changed)", diff == 0)
    }

    @Test
    fun barChartBarsStartTogether() {
        var bg = Color.Unspecified
        var bar = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    bar = Weave.colors.accent
                    Box(Modifier.testTag("bars").width(Weave.space.space18 * 3)) {
                        WeaveBarChart(listOf(4f, 2f), listOf("A", "B"), height = Weave.space.space18 * 2, color = bar)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(80)
        val mid = capture("bars")
        val h1 = barHeight(mid, true, bg, bar)
        val h2 = barHeight(mid, false, bg, bar)
        assertTrue("both bars are growing in the middle ($h1, $h2)", h1 > 4 && h2 > 2)
        assertTrue("bars start together (ratio ${h1.toFloat() / h2})", abs(h1.toFloat() / h2 - 2f) < 0.35f)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val settled = capture("bars")
        val full1 = barHeight(settled, true, bg, bar)
        assertTrue("bars settle taller ($full1 vs $h1)", full1 > h1)
    }

    @Test
    fun heatmapWaveIsShortAndEndsRevealed() {
        var bg = Color.Unspecified
        var color = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    color = Weave.colors.accent
                    Box(Modifier.testTag("heat").width(Weave.space.space18 * 4)) {
                        WeaveHeatmap(List(42) { 1f }, columns = 7)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(50)
        val early = capture("heat")
        val cell = early.width / 7
        val rowH = early.height / 6
        val firstPoint = Pair(cell / 2, rowH / 2)
        val lastPoint = Pair(cell * 6 + cell / 2, rowH * 5 + rowH / 2)
        val first = early[firstPoint.first, firstPoint.second]
        val last = early[lastPoint.first, lastPoint.second]
        assertTrue("the last cell waits behind the first while the wave crosses", first.dist(bg) > last.dist(bg) + 0.01f)
        compose.mainClock.advanceTimeBy(250)
        val almost = capture("heat")
        compose.mainClock.advanceTimeBy(1_000)
        val settled = capture("heat")
        val settledFirst = settled[firstPoint.first, firstPoint.second]
        val settledLast = settled[lastPoint.first, lastPoint.second]
        assertTrue("the wave is essentially done by 300 ms", almost[lastPoint.first, lastPoint.second].dist(settledLast) < 0.09f)
        assertTrue("the wave ends fully revealed", settledFirst.dist(color) < 0.15f && settledLast.dist(color) < 0.15f)
    }

    @Test
    fun sparklineEqualValuesSitInTheMiddle() {
        var bg = Color.Unspecified
        var accent = Color.Unspecified
        setIn(light, reduceMotion = true) {
            bg = Weave.colors.background
            accent = Weave.colors.accent
            Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                Box(Modifier.width(Weave.space.space18 * 3).testTag("spark")) {
                    WeaveSparkline(List(10) { 5f })
                }
            }
        }
        val map = capture("spark")
        var minY = Int.MAX_VALUE
        var maxY = -1
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (map[x, y].dist(accent) < 0.15f) {
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
        assertTrue("the line is drawn", maxY >= minY)
        val center = (minY + maxY) / 2f
        assertTrue("equal values sit in the middle of the box (line center $center of ${map.height})",
            abs(center - map.height / 2f) <= 2.5f)
    }

    @Test
    fun lineChartFlatPositiveLeavesAirAboveTheLine() {
        var accent = Color.Unspecified
        setIn(light, reduceMotion = true) {
            accent = Weave.colors.accent
            Box(Modifier.padding(Weave.space.space4).testTag("frame")) {
                WeaveLineChart(
                    listOf(WeaveSeries("Flat", List(6) { 5f })),
                    Modifier.width(Weave.space.space18 * 3),
                    height = Weave.space.space18 * 2,
                    legend = false,
                )
            }
        }
        val map = capture("frame")
        var minY = Int.MAX_VALUE
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (map[x, y].dist(accent) < 0.15f && y < minY) minY = y
        }
        assertTrue("a flat positive line has air above it (top ink y=$minY)", minY > 6)
    }

    @Test
    fun reduceMotionHasNoDrawIn() {
        var bg = Color.Unspecified
        setIn(light, reduceMotion = true) {
            bg = Weave.colors.background
            Box(Modifier.testTag("motionframe").width(Weave.space.space18 * 3)) {
                WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 8f, 4f, 7f))), height = Weave.space.space18 * 2, legend = false)
            }
        }
        val immediate = inkCount(capture("motionframe"), bg)
        assertTrue("under reduce motion the chart is already drawn on the first frame ($immediate)", immediate > 30)
    }

    @Test
    fun stackedAndSparklineDrawInOverFrames() {
        var bg = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    Column(Modifier.width(Weave.space.space18 * 3)) {
                        Box(Modifier.testTag("stacked")) {
                            WeaveStackedBar(listOf(WeaveSegment("A", 2f), WeaveSegment("B", 1f)))
                        }
                        Box(Modifier.testTag("spark")) {
                            WeaveSparkline(listOf(1f, 5f, 2f, 6f, 3f), Modifier.height(Weave.space.space6))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(60)
        val stackedMid = inkCount(capture("stacked"), bg, 0.05f)
        val sparkMid = inkCount(capture("spark"), bg, 0.05f)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val stackedEnd = inkCount(capture("stacked"), bg, 0.05f)
        val sparkEnd = inkCount(capture("spark"), bg, 0.05f)
        assertTrue("the stacked bar still draws in ($stackedMid of $stackedEnd)", stackedMid < stackedEnd && stackedMid > 0)
        assertTrue("the sparkline still draws in ($sparkMid of $sparkEnd)", sparkMid < sparkEnd && sparkMid > 0)
    }

    @Test
    fun stackedBarMorphStartsFromTheValuesOnScreen() {
        var values by mutableStateOf(listOf(2f, 1f))
        var color0 = Color.Unspecified
        var color1 = Color.Unspecified
        var barHeight = 0f
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    color0 = Weave.colors.palette[0]
                    color1 = Weave.colors.palette[1]
                    barHeight = Weave.space.space3.value
                    Box(Modifier.padding(Weave.space.space4)) {
                        Box(Modifier.width(Weave.space.space18 * 4).testTag("stacked")) {
                            WeaveStackedBar(
                                listOf(WeaveSegment("A", values[0], color0), WeaveSegment("B", values[1], color1)),
                            )
                        }
                    }
                }
            }
        }
        fun boundary(map: PixelMap): Int {
            val row = barHeight.toInt().coerceAtLeast(1) / 2
            var last = -1
            for (x in 0 until map.width) if (map[x, row].dist(color0) < 0.15f) last = x
            return last
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val before = boundary(capture("stacked"))
        compose.runOnUiThread { values = listOf(1f, 2f) }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val early = boundary(capture("stacked"))
        assertTrue("the stacked boundary starts near its on-screen position ($early vs $before)", early > before * 0.8f)
        compose.mainClock.advanceTimeBy(1_500)
        compose.mainClock.advanceTimeByFrame()
        val after = boundary(capture("stacked"))
        assertTrue("the stacked boundary moves to its new share ($after vs $before)", after < before * 0.65f && after > 0)
        assertTrue("the start boundary was found", before > 0)
    }

    @Test
    fun interruptedMorphContinuesFromTheOnScreenValue() {
        var values by mutableStateOf(listOf(2f, 1f))
        var bg = Color.Unspecified
        var bar = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    bar = Weave.colors.accent
                    Box(Modifier.testTag("bars").width(Weave.space.space18 * 3)) {
                        WeaveBarChart(values, listOf("A", "B"), height = Weave.space.space18 * 2, color = bar)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val full = barHeight(capture("bars"), true, bg, bar)
        compose.runOnUiThread { values = listOf(1f, 2f) }
        val heights = mutableListOf<Int>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            heights += barHeight(capture("bars"), true, bg, bar)
        }
        val mid = heights[10]
        assertTrue("the morph is under way (full=$full heights=$heights)", mid > full * 0.55f && mid < full * 0.95f)
        compose.runOnUiThread { values = listOf(2f, 1f) }
        val resumed = mutableListOf<Int>()
        repeat(24) {
            compose.mainClock.advanceTimeByFrame()
            resumed += barHeight(capture("bars"), true, bg, bar)
        }
        assertTrue("an interrupted morph resumes from the height on screen (mid=$mid resumed=$resumed)",
            abs(resumed.first() - mid) < full * 0.15f && resumed.max() > mid + 10 && resumed.min() > mid - 20)
    }

    @Test
    fun longChartSummariesSayRangeHighestAndLast() {
        val bars = List(30) { if (it == 12) 99f else (it % 7 + 1).toFloat() }
        val barLabels = List(30) { "Day " + (it + 1) }
        assertEquals(
            "Bar chart of 30 bars: range 1 to 99, highest 99 at Day 13, last 2.",
            barChartSummary(bars, barLabels),
        )
        assertEquals(
            "Bar chart of 30 bars: range 1 to 99, highest 99 at bar 13, last 2.",
            barChartSummary(bars, emptyList()),
        )
        val segments = List(12) { i ->
            WeaveSegment(
                if (i == 5) "Rent" else "Part " + (i + 1),
                when (i) {
                    0 -> 1f
                    5 -> 50f
                    11 -> 7f
                    else -> 2f
                },
            )
        }
        assertEquals(
            "Stacked bar of 12 parts: range 1 to 50, highest 50 at Rent, last 7.",
            stackedBarSummary(segments) { "%.0f".format(it) },
        )
        val line = listOf(WeaveSeries("Done", List(12) { if (it == 4) 50f else if (it == 11) 12f else 1f }))
        assertEquals(
            "Line chart, 1 series over 12 points: Done range 1 to 50, highest 50 at point 5, last 12.",
            lineChartSummary(line),
        )
        val cells = List(12) { if (it == 4) 1f else if (it == 11) 0.5f else 0f }
        assertEquals(
            "Heatmap of 12 cells: range 0 to 1, highest 1 at cell 5, last 0.5.",
            heatmapSummary(cells, 4),
        )
    }

    @Test
    fun tabularFiguresKeepExistingFeatures() {
        val styled = TextStyle(fontFeatureSettings = "'ss01' 1")
        assertEquals("'ss01' 1, tnum", styled.withTabularFigures().fontFeatureSettings)
        assertEquals("tnum", TextStyle.Default.withTabularFigures().fontFeatureSettings)
        assertEquals("tnum", TextStyle(fontFeatureSettings = "tnum").withTabularFigures().fontFeatureSettings)
    }

    @Test
    fun stackedLegendValuesAreEndAligned() {
        setIn(light, reduceMotion = true) {
            Box(Modifier.width(Weave.space.space18 * 4)) {
                WeaveStackedBar(
                    listOf(
                        WeaveSegment("Rent", 1200f),
                        WeaveSegment("Food", 400f),
                        WeaveSegment("Fun", 3f),
                    ),
                )
            }
        }
        compose.waitForIdle()
        fun valueNode(text: String) = compose.onAllNodes(
            SemanticsMatcher("value $text") { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes().first()
        val a = valueNode("1200")
        val b = valueNode("400")
        val c = valueNode("3")
        assertTrue("legend values end at the same edge (${a.boundsInRoot.right}, ${b.boundsInRoot.right}, ${c.boundsInRoot.right})",
            abs(a.boundsInRoot.right - b.boundsInRoot.right) < 0.6f && abs(b.boundsInRoot.right - c.boundsInRoot.right) < 0.6f)
    }

    @Test
    fun heatmapMorphsSameGridValues() {
        var values by mutableStateOf(listOf(0f, 1f))
        var bg = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = light, reduceMotion = false) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    bg = Weave.colors.background
                    Box(Modifier.padding(Weave.space.space4).width(Weave.space.space18 * 3).testTag("heat")) {
                        WeaveHeatmap(values, columns = 2)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        fun cell(index: Int): Color {
            val map = capture("heat")
            val cellW = map.width / 2
            return map[index * cellW + cellW / 2, map.height / 2]
        }
        val emptyBefore = cell(0)
        val fullBefore = cell(1)
        assertTrue("initial cells differ", emptyBefore.dist(fullBefore) > 0.2f)
        compose.runOnUiThread { values = listOf(1f, 0f) }
        val sequence0 = mutableListOf<Float>()
        val sequence1 = mutableListOf<Float>()
        repeat(14) {
            compose.mainClock.advanceTimeByFrame()
            sequence0 += cell(0).dist(emptyBefore)
            sequence1 += cell(1).dist(emptyBefore)
        }
        assertTrue("the first cell grows gradually in shade ($sequence0)", sequence0.distinct().size > 3)
        assertTrue("the second cell fades gradually ($sequence1)", sequence1.distinct().size > 3)
        compose.mainClock.advanceTimeBy(1_500)
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the cells settle swapped", cell(0).dist(fullBefore) < 0.08f && cell(1).dist(emptyBefore) < 0.08f)
    }
}
