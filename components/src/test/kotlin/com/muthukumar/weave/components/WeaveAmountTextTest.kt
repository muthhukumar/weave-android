package com.muthukumar.weave.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSign
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** Amounts: the words a screen reader hears, one line, the locale, tabular figures and the roll. */
@RunWith(RobolectricTestRunner::class)
class WeaveAmountTextTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveAmountText", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveAmountText(1200_00, "INR")
            WeaveAmountText(-450_50, "INR")
            WeaveAmountText(0, "INR")
            WeaveAmountText(-1200_00, "INR", colored = true)
            WeaveAmountText(1200_00, "INR", sign = WeaveSign.Always)
            WeaveAmountText(150_00, "INR", compact = true)
            WeaveAmountText(1200_00, "INR", pending = true)
            // The same amount grouped as the composition locale asks: Indian and Western grouping.
            InLocale("en-IN") { WeaveAmountText(1200_000_00, "INR") }
            InLocale("en-US") { WeaveAmountText(1200_000_00, "INR") }
        }
    }

    @Test
    fun amountsUseTheCompositionLocaleAndFollowAChange() {
        var tag by mutableStateOf("en-US")
        compose.setWeaveContent {
            InLocale(tag) { WeaveAmountText(1200_000_00, "INR", Modifier.testTag("amount")) }
        }
        assertEquals("₹1,200,000", spoken("amount"))
        tag = "en-IN"
        compose.waitForIdle()
        assertEquals("₹12,00,000", spoken("amount"))
    }

    @Test
    fun talkBackSaysMinusInsteadOfTheMinusSign() {
        compose.setWeaveContent {
            InLocale("en-US") { WeaveAmountText(-1200_00, "USD", Modifier.testTag("amount")) }
        }
        assertEquals("minus $1,200", spoken("amount"))
    }

    @Test
    fun talkBackSaysPlusUnderAlways() {
        compose.setWeaveContent {
            InLocale("en-US") { WeaveAmountText(1200_00, "USD", Modifier.testTag("amount"), sign = WeaveSign.Always) }
        }
        assertEquals("plus $1,200", spoken("amount"))
    }

    /** "₹1.5L" is read badly, so the full amount is what a screen reader hears. */
    @Test
    fun compactAmountsAreSpokenInFull() {
        compose.setWeaveContent {
            InLocale("en-IN") { WeaveAmountText(150_000_00, "INR", Modifier.testTag("amount"), compact = true) }
        }
        assertEquals("₹1,50,000", spoken("amount"))
    }

    @Test
    fun pendingEndsTheSpokenAmount() {
        compose.setWeaveContent {
            InLocale("en-US") { WeaveAmountText(-1200_00, "USD", Modifier.testTag("amount"), pending = true) }
        }
        assertEquals("minus $1,200, pending", spoken("amount"))
    }

    /** Pending wins over the trend colours, and zero has no colour of its own. */
    @Test
    fun theInkFollowsTheState() {
        var up = Color.Unspecified
        var down = Color.Unspecified
        var plain = Color.Unspecified
        var quiet = Color.Unspecified
        compose.setWeaveContent {
            up = Weave.colors.trendUp
            down = Weave.colors.trendDown
            plain = Weave.colors.text
            quiet = Weave.colors.textSecondary
            Column {
                WeaveAmountText(1200_00, "USD", Modifier.testTag("in"), colored = true)
                WeaveAmountText(-1200_00, "USD", Modifier.testTag("out"), colored = true)
                WeaveAmountText(0, "USD", Modifier.testTag("zero"), colored = true)
                WeaveAmountText(-1200_00, "USD", Modifier.testTag("pending"), colored = true, pending = true)
            }
        }
        assertTrue("money in is trendUp", hasInk("in", up))
        assertTrue("money out is trendDown", hasInk("out", down))
        assertTrue("the other trend colour is absent", !hasInk("out", up))
        assertTrue("zero keeps the surrounding ink", hasInk("zero", plain))
        assertTrue("pending wins over the colour", hasInk("pending", quiet))
    }

    /** A cut amount is a wrong amount: it never wraps, so a narrow row gives way in its title instead. */
    @Test
    fun anAmountStaysOnOneLineInANarrowRow() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAmountText(-9999_999_99, "INR", Modifier.testTag("wide"))
                Box(Modifier.width(Weave.space.space18)) {
                    WeaveAmountText(-9999_999_99, "INR", Modifier.testTag("narrow"))
                }
            }
        }
        assertEquals(
            "the narrow amount is still one line high",
            bounds("wide").height,
            bounds("narrow").height,
        )
    }

    @Test
    fun tabularFiguresKeepTheStylesOwnFeatures() {
        val styled = TextStyle(fontFeatureSettings = "'ss01' 1")
        assertEquals("'ss01' 1, tnum", styled.withTabularFigures().fontFeatureSettings)
        assertEquals("tnum", TextStyle.Default.withTabularFigures().fontFeatureSettings)
        // A style that already asks for tnum is not given it twice.
        val already = TextStyle(fontFeatureSettings = "tnum")
        assertEquals("tnum", already.withTabularFigures().fontFeatureSettings)
    }

    @Test
    fun theDecimalOverloadSpeaksLikeTheMinorUnitsOne() {
        compose.setWeaveContent {
            InLocale("en-US") {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveAmountText(-1200_50, "USD", Modifier.testTag("minor"))
                    WeaveAmountText(BigDecimal("-1200.50"), "USD", Modifier.testTag("major"))
                }
            }
        }
        assertEquals(spoken("minor"), spoken("major"))
        assertEquals("minus $1,200.50", spoken("major"))
    }

    /** The roll passes a larger loss, across zero and a longer number, and settles whole on one line. */
    @Test
    fun theRollSettlesOnOneLineWithEveryGlyphWhole() {
        var minor by mutableStateOf(-1200_00L)
        compose.setWeaveContent {
            InLocale("en-US") {
                Column {
                    WeaveAmountText(minor, "USD", Modifier.testTag("rolled"), rolling = true)
                    WeaveAmountText(minor, "USD", Modifier.testTag("plain"))
                }
            }
        }
        assertEquals("minus $1,200", spoken("rolled"))
        for (next in listOf(-1400_00L, 400_00L, -99_999_00L, 100_000_00L)) {
            minor = next
            compose.waitForIdle()
        }
        assertEquals("$100,000", spoken("rolled"))
        assertTrue("the rolled digits settle on the same line with the same glyphs as the plain amount", sameGlyphs("rolled", "plain"))
    }

    /** A right-aligned amount's right edge is the edge it is read from: it must not move while the digits roll. */
    @Test
    fun aRightAlignedRollingAmountKeepsItsRightEdge() {
        var minor by mutableStateOf(99_000_00L)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                WeaveAmountText(minor, "INR", Modifier.testTag("amount"), compact = true, rolling = true)
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val right = bounds("amount").right
        minor = 100_000_00L
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("the right edge stays put on frame $it", right, bounds("amount").right)
        }
        assertEquals("the roll ends on the new amount", "₹100,000", spoken("amount"))
    }

    private fun spoken(tag: String): String =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].joinToString(" ")

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /**
     * The same line of writing after the roll has settled: the same ink rows (baseline and height) and no glyph left
     * displaced by the roll. Digits are separate text nodes, so their advances round to whole pixels separately from
     * a plain string's and the width may differ by up to one pixel per character.
     */
    private fun sameGlyphs(first: String, second: String): Boolean {
        data class Ink(val top: Int, val bottom: Int, val width: Int)
        fun ink(tag: String): Ink {
            val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
            val bg = bitmap.getPixel(0, 0)
            var top = bitmap.height
            var bottom = -1
            for (x in 0 until bitmap.width) for (y in 0 until bitmap.height) if (bitmap.getPixel(x, y) != bg) {
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
            return Ink(top, bottom, bitmap.width)
        }
        val a = ink(first)
        val b = ink(second)
        return a.top == b.top && a.bottom == b.bottom && abs(a.width - b.width) <= 8
    }

    /** The ink a reader sees: a glyph's inside keeps the colour exactly (its edges are blended into the ground). */
    private fun hasInk(tag: String, expected: Color): Boolean {
        val bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        val ink = expected.toArgb()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) if (bitmap.getPixel(x, y) == ink) return true
        }
        return false
    }
}

/** Runs [content] as if the phone were set to [languageTag]. */
@androidx.compose.runtime.Composable
internal fun InLocale(languageTag: String, content: @androidx.compose.runtime.Composable () -> Unit) {
    val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(languageTag)) }
    CompositionLocalProvider(LocalConfiguration provides configuration) { content() }
}
