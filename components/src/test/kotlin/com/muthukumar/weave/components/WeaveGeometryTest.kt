package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Alignment and press rules measured on the laid-out components (the test screen is mdpi: 1 px = 1 dp). */
@RunWith(RobolectricTestRunner::class)
class WeaveGeometryTest {
    @get:Rule val compose = createComposeRule()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    /** Leading, text and trailing share one centreline, and a row with a switch is as tall as one without. */
    @Test
    fun listRowsShareOneCentrelineAndOneHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveListRow("Plain", Modifier.testTag("plain"))
                    WeaveListRow(
                        "Switch",
                        Modifier.testTag("switch"),
                        leading = { Box(Modifier.testTag("leading").size(Weave.size.iconLg)) },
                        trailing = { WeaveSwitch(true, {}, Modifier.testTag("trailing")) },
                    )
                    WeaveListRow("Control", Modifier.testTag("control"), control = { Box(Modifier.testTag("slot").fillMaxWidth().size(Weave.size.touchMin)) })
                }
            }
        }
        val row = bounds("switch")
        for (part in listOf(bounds("leading"), textBounds("Switch"), bounds("trailing"))) assertEquals(row.center.y, part.center.y, 1f)
        assertEquals(bounds("plain").height, row.height, 0f)
        // Both ends of every row sit on the same inset, the control's line included.
        val inset = textBounds("Plain").left
        assertEquals(inset, bounds("leading").left, 0f)
        assertEquals(row.right - inset, bounds("trailing").right, 0f)
        assertEquals(inset, bounds("slot").left, 0f)
        // The row leaves room under its control: a segmented control never touches the next row.
        assertEquals(12f, bounds("control").bottom - bounds("slot").bottom, 0f)
        // A control under the title does not push the title out of place.
        assertEquals(textBounds("Plain").center.y - bounds("plain").top, textBounds("Control").center.y - bounds("control").top, 1f)
    }

    /** Checkbox: the box filling is the feedback. While a finger rests on it nothing around it lights up. */
    @Test
    fun checkboxNeverRipples() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) { WeaveCheckbox(false, {}, label = "Also delete backups") }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val page = compose.onNodeWithTag("page")
        fun pixels() = page.captureToImage().toPixelMap().buffer.copyOf()
        val rest = pixels()
        page.performTouchInput { down(center) }
        repeat(12) {
            compose.mainClock.advanceTimeBy(32)
            assertArrayEquals("a press draws nothing (${it * 32} ms)", rest, pixels())
        }
        page.performTouchInput { up() }
    }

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
}
