package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Trends: the words, the arrow that is not read, the rounding and the contrast of their ink. */
@RunWith(RobolectricTestRunner::class)
class WeaveTrendTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveTrend", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTrend(0.12, label = "vs last month")
            WeaveTrend(0.04, goodWhenUp = false, label = "cost")
            WeaveTrend(-0.08, label = "vs last week")
            WeaveTrend(-0.03, goodWhenUp = false, label = "errors")
            WeaveTrend(0.0004)
            WeaveTrend(Double.NaN)
        }
    }

    /** The number format, one decimal at most, and a long label at the largest font scale. */
    @Test
    fun formats() = compose.weaveSnapshot("WeaveTrend_formats", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTrend(3.0, format = WeaveTrendFormat.Number)
            WeaveTrend(12.54, format = WeaveTrendFormat.Number)
            WeaveTrend(0.125, label = "vs the same week last month")
        }
    }

    @Test
    fun talkBackSaysDirectionValueLabelAndWhetherItIsGood() {
        compose.setWeaveContent {
            WeaveTrend(0.12, Modifier.testTag("trend"), label = "vs last month")
        }
        assertEquals("Up 12% vs last month, good", spoken("trend"))
    }

    @Test
    fun aRiseIsBadWhenDownIsGood() {
        compose.setWeaveContent {
            WeaveTrend(0.12, Modifier.testTag("trend"), goodWhenUp = false)
        }
        assertEquals("Up 12%, bad", spoken("trend"))
    }

    @Test
    fun aFallIsGoodWhenDownIsGood() {
        compose.setWeaveContent {
            WeaveTrend(-0.08, Modifier.testTag("trend"), goodWhenUp = false, label = "vs last week")
        }
        assertEquals("Down 8% vs last week, good", spoken("trend"))
    }

    @Test
    fun oneDecimalAtMostAndNeverAEndingZero() {
        compose.setWeaveContent {
            Column {
                WeaveTrend(0.12, Modifier.testTag("whole"))
                WeaveTrend(0.125, Modifier.testTag("fraction"))
            }
        }
        assertEquals("Up 12%, good", spoken("whole"))
        assertEquals("Up 12.5%, good", spoken("fraction"))
    }

    /** A value that rounds to zero at the shown precision is no change: no arrow, in `textSecondary`. */
    @Test
    fun aValueThatRoundsToZeroIsNoChange() {
        compose.setWeaveContent {
            Column {
                WeaveTrend(0.0004, Modifier.testTag("zero"))
                WeaveText(
                    "No change",
                    Modifier.testTag("plain"),
                    style = Weave.type.caption.withTabularFigures(),
                    color = Weave.colors.textSecondary,
                )
            }
        }
        assertEquals("no direction is said", "No change", spoken("zero"))
        assertTrue("it draws no arrow: the same pixels as the two words alone", samePixels("zero", "plain"))
    }

    /** Two colours can't tell a direction apart either: the arrow goes, but the words and "No data" stay. */
    @Test
    fun noDataShowsADashAndSaysNoData() {
        var change by mutableStateOf(Double.NaN)
        compose.setWeaveContent {
            Column {
                WeaveTrend(change, Modifier.testTag("data"))
                WeaveText("–", Modifier.testTag("plain"), style = Weave.type.caption.withTabularFigures(), color = Weave.colors.textSecondary)
            }
        }
        assertEquals("No data", spoken("data"))
        assertTrue("a dash, in the secondary ink, with no arrow", samePixels("data", "plain"))
        change = Double.POSITIVE_INFINITY
        compose.waitForIdle()
        assertEquals("No data", spoken("data"))
    }

    @Test
    fun theArrowIsNotReadOnItsOwn() {
        compose.setWeaveContent {
            WeaveTrend(0.12, Modifier.testTag("trend"), label = "vs last month")
        }
        assertTrue(
            "the whole trend is one node, and the arrow adds no words",
            compose.onAllNodesWithContentDescription("Up").fetchSemanticsNodes().isEmpty(),
        )
        assertEquals("Up 12% vs last month, good", spoken("trend"))
    }

    @Test
    fun theInkSaysWhetherTheDirectionIsGood() {
        var up = Color.Unspecified
        var down = Color.Unspecified
        compose.setWeaveContent {
            up = Weave.colors.trendUp
            down = Weave.colors.trendDown
            Column {
                WeaveTrend(0.12, Modifier.testTag("good"))
                WeaveTrend(0.12, Modifier.testTag("bad"), goodWhenUp = false)
                WeaveTrend(-0.12, Modifier.testTag("fall"), goodWhenUp = false)
            }
        }
        assertTrue("a good rise is trendUp", hasInk("good", up))
        assertTrue("a bad rise is trendDown", hasInk("bad", down))
        assertTrue("a fall that is good news is also trendUp", hasInk("fall", up))
    }

    /** The trend's ink is text, so it must reach 4.5:1 on the page in every theme and mode. */
    @Test
    fun trendInkReaches4Point5OnBackground() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(theme.defaultLight)
        var up = Color.Unspecified
        var down = Color.Unspecified
        var background = Color.Unspecified
        var raised = Color.Unspecified
        compose.setContent {
            WeaveTheme(theme, mode = mode, reduceMotion = true) {
                up = Weave.colors.trendUp
                down = Weave.colors.trendDown
                background = Weave.colors.background
                raised = Weave.colors.surfaceRaised
                Box(Modifier.testTag("ground"))
            }
        }
        for (t in TestThemes.all) {
            for (m in t.modes) {
                theme = t
                mode = m
                compose.waitForIdle()
                for ((name, ink) in listOf("trendUp" to up, "trendDown" to down)) {
                    val ratio = contrast(ink, background)
                    assertTrue("${t.name} ${m.key}: $name on background is ${ratio}:1, needs 4.5:1", ratio >= 4.5)
                }
            }
        }
    }

    /**
     * On a raised surface, every trend ink but one reaches 4.5:1. Quill light's `dangerText` (which `trendDown`
     * is derived from) reaches 4.43:1 on its `surfaceRaised`, because the derivation in F-COL mixes toward
     * `text` until 4.5 against `background`, `surface` and `surfaceOverlay` only. The token needs an explicit
     * value; this test keeps naming the exact gap until P0-04 gives it one, and then fails so the exception is
     * removed.
     */
    @Test
    fun trendInkOnSurfaceRaisedIsMeasuredAndNamesItsGap() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(theme.defaultLight)
        var up = Color.Unspecified
        var down = Color.Unspecified
        var raisable = Color.Unspecified
        compose.setContent {
            WeaveTheme(theme, mode = mode, reduceMotion = true) {
                up = Weave.colors.trendUp
                down = Weave.colors.trendDown
                raisable = Weave.colors.surfaceRaised
                Box(Modifier.testTag("ground"))
            }
        }
        val gaps = mutableListOf<String>()
        for (t in TestThemes.all) {
            for (m in t.modes) {
                theme = t
                mode = m
                compose.waitForIdle()
                for ((name, ink) in listOf("trendUp" to up, "trendDown" to down)) {
                    if (contrast(ink, raisable) < 4.5) gaps += "${t.name} ${m.key} $name"
                }
            }
        }
        assertEquals("only the F-COL derivation gap reported for P0-04", listOf("quill light trendDown"), gaps)
    }

    private fun spoken(tag: String): String =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString(" ")

    private fun samePixels(first: String, second: String): Boolean {
        val a = compose.onNodeWithTag(first).captureToImage().asAndroidBitmap()
        val b = compose.onNodeWithTag(second).captureToImage().asAndroidBitmap()
        if (a.width != b.width || a.height != b.height) return false
        for (y in 0 until a.height) {
            for (x in 0 until a.width) if (a.getPixel(x, y) != b.getPixel(x, y)) return false
        }
        return true
    }

    private fun hasInk(tag: String, expected: Color): Boolean {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val ink = expected.toArgb()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) if (bitmap.getPixel(x, y) == ink) return true
        }
        return false
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
