package com.muthukumar.weave.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Day headers: the day in words, the day's total beside it on the same line of writing, and a place in a list. */
@RunWith(RobolectricTestRunner::class)
class WeaveDateHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dateHeaders() = compose.weaveSnapshot("WeaveDateHeader", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveDateHeader(TODAY, today = TODAY, trailing = { WeaveText(total(120050)) })
            WeaveDateHeader(TODAY.minusDays(1), today = TODAY, trailing = { WeaveText(total(-4500)) })
            WeaveDateHeader(TODAY.minusDays(3), today = TODAY, trailing = { WeaveText("4 items") })
            WeaveDateHeader(TODAY.minusMonths(2), today = TODAY, trailing = { WeaveText(total(900000)) })
            // The text overload: a day in the app's own words, in the same shape.
            WeaveDateHeader("This morning", trailing = { WeaveText("12") })
        }
    }

    /** One line of writing at any text size: the date and the total share their baseline, not just their centre. */
    @Test
    fun theDateAndTheTotalShareOneBaselineAtTwiceTheText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.fillMaxWidth().padding(Weave.space.space4)) {
                        // A total in a bigger role than the date: only a real baseline puts the two on one line of writing.
                        WeaveDateHeader(TODAY, today = TODAY, trailing = { WeaveText(total(120050), style = Weave.type.title) })
                        WeaveDateHeader("Long day", trailing = { WeaveText("12", style = Weave.type.headline) })
                    }
                }
            }
        }
        assertOneBaseline("Today", total(120050))
        assertOneBaseline("Long day", "12")
    }

    /** In a board that scrolls sideways there is no width to fill: the header is as wide as its words. */
    @Test
    fun aHeaderInARowThatScrollsSidewaysIsAsWideAsItsWords() {
        compose.setWeaveContent {
            Row(Modifier.horizontalScroll(rememberScrollState())) { WeaveDateHeader("Long day", Modifier.testTag("header"), trailing = { WeaveText("12") }) }
        }
        val header = compose.onNodeWithTag("header").getBoundsInRoot()
        assertTrue("$header", (header.right - header.left).value in 40f..200f)
    }

    /** A total is a number: it is never cut. When the row is too narrow for both, the date gives way instead. */
    @Test
    fun aLongTotalIsNeverCutAndTheDateGivesWay() {
        val large = total(500000)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.width(Weave.space.space18 * 2)) {
                    WeaveDateHeader("Wednesday the fourteenth", trailing = { WeaveText(large) })
                }
            }
        }
        val date = layoutOf("Wednesday the fourteenth")
        val total = layoutOf(large)
        assertTrue("the date is cut at the end of its line", date.isLineEllipsized(0))
        // The total gets at least the width of its own line: nothing of it is given up for the date.
        assertTrue(
            "the total is cut: ${total.size.width} wide, its line needs ${total.multiParagraph.maxIntrinsicWidth}",
            total.size.width.toFloat() + 0.5f >= total.multiParagraph.maxIntrinsicWidth,
        )
    }

    /** A date header and a section header are the same line in one list: same start, same end for their trailing slots. */
    @Test
    fun aDateHeaderLinesUpWithASectionHeader() {
        compose.setWeaveContent {
            Column(Modifier.fillMaxWidth()) {
                WeaveSectionHeader("Recent", trailing = { WeaveText("12", Modifier.testTag("section-total")) })
                WeaveDateHeader(TODAY, today = TODAY, trailing = { WeaveText("12", Modifier.testTag("date-total")) })
            }
        }
        val sectionLeft = compose.onNodeWithText("Recent", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val dateLeft = compose.onNodeWithText("Today", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        assertEquals("both headings start where a row's text does", sectionLeft, dateLeft, 0f)
        assertEquals("both totals end where a row's value does", right("section-total"), right("date-total"), 0f)
    }

    /** The day is a heading, so a reader can jump from day to day; nothing is clipped at twice the text. */
    @Test
    fun theDayIsAHeadingAndNothingIsClippedAtTwiceTheText() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveDateHeader(TODAY, today = TODAY, trailing = { WeaveText(total(120050)) })
                        WeaveGroup { item { WeaveListRow("Water the plants", value = "Today") } }
                        WeaveDateHeader("A day whose name is long", trailing = { WeaveText("3") })
                    }
                }
            }
        }
        compose.assertWeaveA11y()
        compose.onNode(hasText("Today") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading), useUnmergedTree = true)
            .assertExists()
    }

    /** A trailing slot that is not text — an icon, a shape — is placed beside the date instead of throwing for a baseline. */
    @Test
    fun aTrailingSlotWithoutTextStaysInsideTheHeader() {
        compose.setWeaveContent {
            Column(Modifier.fillMaxWidth()) {
                WeaveDateHeader(TODAY, Modifier.testTag("header"), today = TODAY, trailing = {
                    WeaveIcon(Weave.icons.check, null, Modifier.testTag("mark"))
                })
            }
        }
        val header = compose.onNodeWithTag("header").fetchSemanticsNode().boundsInRoot
        val mark = compose.onNodeWithTag("mark").fetchSemanticsNode().boundsInRoot
        assertTrue("the mark is inside the header", mark.left >= header.left && mark.right <= header.right)
        assertTrue("the mark is as tall as the day's line", mark.height <= header.height)
    }

    /** Read from right to left, the day starts at the right and the total ends at the left. */
    @Test
    fun theHeaderIsMirroredRightToLeft() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveDateHeader("Today", trailing = { WeaveText("12") })
                }
            }
        }
        val day = compose.onNodeWithText("Today", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val count = compose.onNodeWithText("12", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("day at ${day.left}, total at ${count.right}", day.left > count.right)
    }

    /** A sentence-case theme leaves the day heading as written. */
    @Test
    fun sentenceCaseThemeLeavesTheDayHeadingAsWritten() {
        compose.setContent { FixtureTheme(reduceMotion = true) { WeaveDateHeader("This morning") } }
        compose.waitForIdle()
        compose.onNodeWithText("This morning").assertExists()
    }

    private fun total(minor: Long): String = WeaveFormat.amount(minor, "INR", locale = Locale.US)

    private fun layoutOf(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        requireNotNull(node.config.getOrNull(SemanticsActions.GetTextLayoutResult)) { "no text layout for \"$text\"" }.action?.invoke(layouts)
        return layouts.last()
    }

    /** The first line of writing, measured from the top of the screen: where the ink sits, not where the box starts. */
    private fun baselineOf(text: String): Float =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top + layoutOf(text).firstBaseline

    private fun assertOneBaseline(date: String, trailing: String) {
        assertEquals("\"$date\" and \"$trailing\" sit on one baseline", baselineOf(date), baselineOf(trailing), 0.01f)
    }

    private fun right(tag: String): Float = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.right

    private companion object {
        /** A fixed day, so the words in every screenshot never change with the calendar. */
        val TODAY: LocalDate = LocalDate.of(2026, 12, 14)
    }
}
