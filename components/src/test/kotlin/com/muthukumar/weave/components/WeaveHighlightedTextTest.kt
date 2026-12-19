package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Search hits in text: every word of the query, accents and case folded away, and the first hit kept in view. */
@RunWith(RobolectricTestRunner::class)
class WeaveHighlightedTextTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun highlightedText() = compose.weaveSnapshot("WeaveHighlightedText", weaveVariants(TestThemes.all)) {
        Column {
            WeaveHighlightedText("Café on the corner, open until late", query = "cafe")
            WeaveHighlightedText("Flat to rent in Chennai, near the metro", query = "chennai flat")
            WeaveHighlightedText("Search terms can be anywhere: the rent is due on the first", query = "rent")
            WeaveHighlightedText("Nothing matches this one", query = "zebra")
        }
    }

    /** Accents are folded away and the range comes back in the original string, never off by the marks removed. */
    @Test
    fun accentsAndScriptsKeepTheirOriginalIndexes() {
        assertEquals("precomposed", listOf(4..7), weaveHighlightRanges("The café is open", "cafe"))
        assertEquals("capitalised query", listOf(4..7), weaveHighlightRanges("The café is open", "CAFE"))
        assertEquals("a decomposed accent is one cluster", listOf(4..8), weaveHighlightRanges("The cafe\u0301 is open", "cafe"))
        assertEquals("a ligature", listOf(4..6), weaveHighlightRanges("the ﬁle is here", "file"))
        assertEquals("a dotted capital I", listOf(0..7), weaveHighlightRanges("İstanbul", "istanbul"))
        assertEquals("a Tamil cluster", "தமி", match("தமிழ் மொழி", "தமி"))
        // The query was "हिं" (hin) once, which matched only because every vowel sign was thrown away.
        assertEquals("a Hindi cluster", "हि", match("हिन्दी", "हि"))
        assertEquals("an emoji before the match stays outside it", "cat", match("😀 cat", "cat"))
        assertEquals("an accent inside the query", listOf(0..3), weaveHighlightRanges("café", "café"))
    }

    /** A vowel sign is a letter, not an accent: another vowel is another word, and is not a match. */
    @Test
    fun vowelSignsAreNotAccents() {
        assertEquals("tooth is not milk", emptyList<IntRange>(), weaveHighlightRanges("பல்", "பால்"))
        assertEquals("milk is not tooth", emptyList<IntRange>(), weaveHighlightRanges("பால்", "பல்"))
        assertEquals("day is not Dina", emptyList<IntRange>(), weaveHighlightRanges("दिन", "दीना"))
        assertEquals("milk is milk", listOf(0..3), weaveHighlightRanges("பால்", "பால்"))
    }

    /** Several words at once, and a word inside another: every word is its own hit, and one may sit inside another. */
    @Test
    fun everyWordOfTheQueryIsFound() {
        assertEquals(listOf(0..2, 4..6), weaveHighlightRanges("app apple", "app"))
        assertEquals(listOf(0..2, 4..8), weaveHighlightRanges("app apple", "app apple"))
        assertEquals("only the words given", listOf(0..2, 4..6, 10..12), weaveHighlightRanges("app apple pie", "app pie"))
    }

    /** A query is text, never a pattern; whitespace alone highlights nothing. */
    @Test
    fun theQueryIsPlainText() {
        assertEquals("a dot is a dot", listOf(4..6), weaveHighlightRanges("abc a.c", "a.c"))
        assertEquals("no match where the dot would be a wildcard", emptyList<IntRange>(), weaveHighlightRanges("abc abc", "a.c"))
        assertEquals("brackets are not a class", emptyList<IntRange>(), weaveHighlightRanges("abc", "[a-c]+"))
        assertEquals("only spaces", emptyList<IntRange>(), weaveHighlightRanges("anything", "   "))
        assertEquals("empty query", emptyList<IntRange>(), weaveHighlightRanges("anything", ""))
        assertEquals("empty text", emptyList<IntRange>(), weaveHighlightRanges("", "cat"))
    }

    /** Each fold can be turned off on its own, and then it matches what is written. */
    @Test
    fun foldingCanBeTurnedOff() {
        assertEquals("capitals are not the same", emptyList<IntRange>(), weaveHighlightRanges("Café", "café", ignoreCase = false))
        assertEquals(listOf(0..3), weaveHighlightRanges("café", "café", ignoreCase = false))
        assertEquals("an accent is not the same", emptyList<IntRange>(), weaveHighlightRanges("Café", "cafe", ignoreAccents = false))
        assertEquals(listOf(0..3), weaveHighlightRanges("Café", "Café", ignoreAccents = false))
    }

    /**
     * The first hit is always in view: the text starts a few words before it, at a word, with a leading "…" — and a
     * reader still hears the whole text, without it.
     */
    @Test
    fun aCutStartsAtAWordBeforeTheFirstMatchAndSaysSo() {
        val text = "The flat is on the third floor of the building at the end of the street, with a balcony, " +
            "a lift, covered parking and a view of the park"
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveHighlightedText(text, query = "parking", Modifier.width(160.dp).testTag("cut"), maxLines = 2)
            }
        }
        val shown = shownLayout()
        val shownText = shown.layoutInput.text.text
        assertTrue(
            "the cut says it does not start at the beginning: \"$shownText\" lines=${shown.lineCount} " +
                "width=${shown.layoutInput.constraints.maxWidth} hit=${shown.getLineForOffset(shownText.indexOf("parking"))} " +
                "maxLines=${shown.layoutInput.maxLines}",
            shownText.startsWith("\u2026 "),
        )
        val hit = shownText.indexOf("parking")
        assertTrue("the hit is shown", hit > 0)
        assertTrue("the hit is inside the lines given", shown.getLineForOffset(hit) < 2)
        assertTrue("the cut starts at a word", shownText.removePrefix("\u2026 ").first().isLetter())
        assertEquals("a reader hears the whole text", text, shownA11yText("cut"))
    }

    /** A hit that already fits is not cut: no "…" appears when the text is shown from its start. */
    @Test
    fun aHitThatFitsChangesNothing() {
        val text = "The parking is covered"
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveHighlightedText(text, query = "parking", Modifier.width(300.dp).testTag("whole"), maxLines = 2)
            }
        }
        assertEquals(text, shownLayout().layoutInput.text.text)
        assertEquals(text, shownA11yText("whole"))
    }

    /** The hit is painted on the theme's highlight ground with the readable ink, not left to the platform's selection. */
    @Test
    fun theHitIsPaintedWithTheHighlightGround() {
        var ground: Color? = null
        var ink: Color? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                ground = Weave.colors.highlight
                ink = Weave.colors.text
                WeaveHighlightedText("Water the plants", query = "plants", Modifier.testTag("hit"))
            }
        }
        val span = shownLayout().layoutInput.text.spanStyles.single()
        assertEquals(10, span.start)
        assertEquals(16, span.end)
        assertEquals(ground, span.item.background)
        assertEquals(ink, span.item.color)
    }

    /** The other look marks matches with heavier primary ink instead of the highlight ground. */
    @Test
    fun weightAndInkLookUsesWeightAndInkWithoutAGround() {
        var ink = Color.Unspecified
        var strong = androidx.compose.ui.text.font.FontWeight.Normal
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                ink = Weave.colors.text
                strong = Weave.type.bodyStrong.fontWeight ?: strong
                WeaveHighlightedText("Water the plants", query = "plants", look = WeaveHighlightLook.WeightAndInk)
            }
        }
        val span = shownLayout().layoutInput.text.spanStyles.single()
        assertEquals(10, span.start)
        assertEquals(16, span.end)
        assertEquals(ink, span.item.color)
        assertEquals(strong, span.item.fontWeight)
        assertEquals("no highlight ground is painted", Color.Unspecified, span.item.background)
    }

    /** Twice the text, in a narrow column: the whole thing still reads, nothing overlaps and nothing is clipped. */
    @Test
    fun nothingIsClippedAtTwiceTheText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.width(280.dp)) {
                        WeaveHighlightedText("A long result that wraps over several lines in a narrow column", query = "result narrow")
                        WeaveHighlightedText("A long result cut after two lines", query = "cut", maxLines = 2)
                    }
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** The text on screen, as laid out: its own AnnotatedString, spans and all. */
    private fun shownLayout(): TextLayoutResult {
        val nodes = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        nodes[0].fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)!!.action?.invoke(layouts)
        return layouts.last()
    }

    /** What a screen reader is given for the node tagged [tag]. */
    private fun shownA11yText(tag: String): String =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("") { it.text }

    private fun match(text: String, query: String): String {
        val range = weaveHighlightRanges(text, query).single()
        return text.substring(range.first, range.last + 1)
    }
}
