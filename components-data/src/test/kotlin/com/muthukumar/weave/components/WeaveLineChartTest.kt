package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The charts: line, bar, stacked bar and sparkline. */
@RunWith(RobolectricTestRunner::class)
class WeaveLineChartTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun charts() = compose.weaveSnapshot("WeaveCharts", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f))), height = Weave.space.space18)
            WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F"), height = Weave.space.space14)
            WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f)))
            WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f))
        }
    }

    /** A sparkline given no size still takes its default inline size and draws its whole line across it. */
    @Test
    fun sparklineDrawsItsLineAtItsDefaultSize() {
        var minWidth = 0f
        var minHeight = 0f
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                minWidth = Weave.space.space18.value
                minHeight = Weave.space.space6.value
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f), Modifier.testTag("spark"))
                }
            }
        }
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
        val bounds = compose.onNodeWithTag("spark").getBoundsInRoot()
        assertTrue("default width is at least " + minWidth + "dp: " + bounds.width, bounds.width.value >= minWidth - 0.5f)
        assertTrue("default height is at least " + minHeight + "dp: " + bounds.height, bounds.height.value >= minHeight - 0.5f)
        val map = compose.onNodeWithTag("spark").captureToImage().toPixelMap()
        val ground = map[0, 0]
        var minX = map.width
        var maxX = -1
        var count = 0
        for (y in 0 until map.height) for (x in 0 until map.width) {
            val p = map[x, y]
            val changed = kotlin.math.abs(p.red - ground.red) + kotlin.math.abs(p.green - ground.green) + kotlin.math.abs(p.blue - ground.blue) + kotlin.math.abs(p.alpha - ground.alpha)
            if (changed > 0.1f) {
                count++
                if (x < minX) minX = x
                if (x > maxX) maxX = x
            }
        }
        assertTrue("the line is drawn (" + count + " pixels)", count > 20)
        assertTrue("the line spans the default width (" + (maxX - minX + 1) + " of " + map.width + ")", maxX - minX + 1 > map.width / 2)
    }
}
