package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The search field's pill, measured as it opens and next to its trigger. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchFieldTest {
    @get:Rule val compose = createComposeRule()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    /** The collapsed search is the field's own pill: it widens from the same start edge and the icon never moves. */
    @Test
    fun searchFieldGrowsAroundItsIcon() {
        var query by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("row").fillMaxWidth()) { WeaveSearchField(query, { query = it }, Modifier.testTag("pill"), collapsible = true) }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val icon = bounds(SEARCH_ICON_TAG)
        val closed = bounds("pill")
        val height = bounds("row").height
        assertEquals("a round button", 44f, closed.width, 0f)
        assertEquals("the icon is centred in it", closed.center.x, icon.center.x, 1f)
        compose.onNodeWithContentDescription("Search").performClick()
        val widths = List(60) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("the icon stays put", icon.center.x, bounds(SEARCH_ICON_TAG).center.x, 0.5f)
            assertEquals("nothing below it moves", height, bounds("row").height, 0f)
            assertEquals("the start edge stays put", closed.left, bounds("pill").left, 0f)
            bounds("pill").width
        }
        assertTrue("grows over several frames: $widths", widths.zipWithNext().all { (a, b) -> b >= a } && widths.distinct().size > 6)
        assertEquals(360f, widths.last(), 0f)
        compose.onNode(hasSetTextAction()).assertExists()
        assertTrue("typing can start at once", compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.Focused, true)).fetchSemanticsNode().size.width > 0)
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(44f, bounds("pill").width, 0f)
        compose.onNode(hasSetTextAction()).assertDoesNotExist()
    }
    /** The control that only opens a search looks exactly like the search field: same shape, border, ground and text. */
    @Test
    fun theSearchTriggerLooksLikeTheSearchField() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveSearchField("", {}, Modifier.testTag("field"), placeholder = "Search tasks")
                    WeaveSearchField(onClick = {}, Modifier.testTag("trigger"), placeholder = "Search tasks")
                }
            }
        }
        val field = compose.onNodeWithTag("field").captureToImage().toPixelMap()
        val trigger = compose.onNodeWithTag("trigger").captureToImage().toPixelMap()
        assertEquals(field.width to field.height, trigger.width to trigger.height)
        // The pill itself, left of the icon and right of the words: shape, border and ground.
        val pill = (0 until field.width).filter { it < 12 || it > 200 }
        val off = (0 until field.height).sumOf { y -> pill.count { x -> abs(field[x, y].red - trigger[x, y].red) > 0.02f } }
        assertEquals("pixels of the pill that differ", 0, off)
        val (inField, inTrigger) = compose.onAllNodesWithText("Search tasks", useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        assertEquals(inField.left, inTrigger.left, 0f)
        assertEquals(inField.top - bounds("field").top, inTrigger.top - bounds("trigger").top, 1f)
    }
}
