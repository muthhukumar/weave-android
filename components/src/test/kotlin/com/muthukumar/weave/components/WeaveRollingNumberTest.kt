package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The rolling number in every theme, and its roll's extent. */
@RunWith(RobolectricTestRunner::class)
class WeaveRollingNumberTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rollingNumber() = compose.weaveSnapshot("WeaveRollingNumber", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRollingNumber("1,204")
    }

    /** The roll goes up for more and down for less, also below zero. */
    @Test
    fun theDirectionKnowsTheSign() {
        assertEquals(1204.0, numberOf("1,204"), 0.0)
        assertTrue("a bigger loss is less", numberOf("\u2212\u20b91,400") < numberOf("\u2212\u20b91,200"))
        assertTrue("from a loss to a gain is more", numberOf("\u20b95") > numberOf("-\u20b95"))
        assertEquals("a dash between numbers is no minus", 1014.0, numberOf("10-14"), 0.0)
        assertEquals(0.0, numberOf("\u2013"), 0.0)
    }

    @Test
    fun aRollingDigitPaintsOutsideItsOwnLineBox() {
        var value by mutableStateOf("1")
        var bg = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                bg = Weave.colors.background
                Box(Modifier.size(160.dp).background(bg).testTag("frame"), contentAlignment = Alignment.Center) {
                    WeaveRollingNumber(value, Modifier.testTag("roll"), style = Weave.type.numeral, color = Weave.colors.danger)
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val frameBounds = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        val rollBounds = compose.onNodeWithTag("roll").fetchSemanticsNode().boundsInRoot
        val local = Rect(rollBounds.left - frameBounds.left, rollBounds.top - frameBounds.top, rollBounds.right - frameBounds.left, rollBounds.bottom - frameBounds.top)
        fun outsideInk(image: PixelMap): Int {
            var count = 0
            for (x in 0 until image.width) for (y in 0 until image.height) {
                if (x >= local.left && x < local.right && y >= local.top && y < local.bottom) continue
                val c = image[x, y]
                if (abs(c.red - bg.red) > 0.02f || abs(c.green - bg.green) > 0.02f || abs(c.blue - bg.blue) > 0.02f) count++
            }
            return count
        }
        value = "2"
        Snapshot.sendApplyNotifications()
        var seen = 0
        repeat(14) {
            compose.mainClock.advanceTimeBy(16)
            val image = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
            if (outsideInk(image) > 2) seen++
        }
        compose.mainClock.autoAdvance = true
        assertTrue("a rolling digit never painted outside its line box", seen > 0)
    }

    @Test
    fun atTwiceTheFontSizeADigitDoesNotPaintIntoTheRowsAboveOrBelow() {
        var value by mutableStateOf("1")
        var red = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                red = Weave.colors.danger
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Column(Modifier.width(240.dp).testTag("frame")) {
                        WeaveListRow("Above", Modifier.testTag("above"))
                        WeaveListRow(
                            "Middle",
                            Modifier.testTag("middle"),
                            trailing = { WeaveRollingNumber(value, Modifier.testTag("roll"), style = Weave.type.numeral, color = red) },
                        )
                        WeaveListRow("Below", Modifier.testTag("below"))
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val frameBounds = compose.onNodeWithTag("frame").fetchSemanticsNode().boundsInRoot
        val above = compose.onNodeWithTag("above").fetchSemanticsNode().boundsInRoot
        val below = compose.onNodeWithTag("below").fetchSemanticsNode().boundsInRoot
        fun local(r: Rect) = Rect(r.left - frameBounds.left, r.top - frameBounds.top, r.right - frameBounds.left, r.bottom - frameBounds.top)
        val aboveLocal = local(above)
        val belowLocal = local(below)
        fun redIn(image: PixelMap, area: Rect): Int {
            var count = 0
            for (x in area.left.toInt() until area.right.toInt()) for (y in area.top.toInt() until area.bottom.toInt()) {
                val c = image[x, y]
                if (c.red > c.green + 0.12f && c.red > c.blue + 0.12f) count++
            }
            return count
        }
        value = "2"
        Snapshot.sendApplyNotifications()
        var peak = 0
        repeat(16) {
            compose.mainClock.advanceTimeBy(16)
            val image = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
            peak = maxOf(peak, redIn(image, aboveLocal), redIn(image, belowLocal))
        }
        compose.mainClock.autoAdvance = true
        assertEquals("at 200% text the rolling digit painted into a neighbouring row", 0, peak)
    }
}
