package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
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

    /** Text edited in place takes the room of the text it looks like, and tapping it moves nothing: not it, not what is under it. */
    @Test
    fun inlineFieldsNeverMoveWhenTapped() {
        val title = "Water the plants on the balcony before the weekend"
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.padding(Weave.space.space4)) {
                    WeaveText(title, Modifier.testTag("read"), style = Weave.type.headline)
                    WeaveInlineTextField(title, {}, Modifier.testTag("title"), style = Weave.type.headline, singleLine = false)
                    WeaveInlineTextField("", {}, Modifier.testTag("notes"), placeholder = "Notes", singleLine = false, minLines = 3)
                    WeaveInlineTextField("Balcony", {}, Modifier.testTag("item"))
                    WeaveInlineTextField("Tall", {}, Modifier.testTag("tall").heightIn(min = Weave.size.touchMin))
                    Box(Modifier.testTag("below").size(Weave.space.space4))
                }
            }
        }
        val tags = listOf("title", "notes", "item", "tall", "below")
        val rest = tags.associateWith { bounds(it) }
        assertEquals("as tall as the text it looks like", bounds("read").height, rest.getValue("title").height, 0f)
        assertEquals(48f, rest.getValue("tall").height, 0f)
        for (tag in tags - "below") {
            compose.onNodeWithTag(tag).performClick()
            compose.onNodeWithTag(tag).assertIsFocused()
            for (t in tags) assertEquals("$t while $tag is edited", rest.getValue(t), bounds(t))
        }
    }

    /** Notes are read as styled text and edited as a plain field: same lines, same height, so swapping them moves nothing. */
    @Test
    fun styledTextTakesTheRoomOfTheFieldItStandsInFor() {
        val notes = "Ask about the keys\n\nhttps://example.com/flat\nThen book the van for Saturday morning, early if they have it"
        val styled = buildAnnotatedString {
            append(notes)
            addLink(LinkAnnotation.Url("https://example.com/flat"), notes.indexOf("https"), notes.indexOf("\nThen"))
        }
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.padding(Weave.space.space4)) {
                    WeaveText(styled, Modifier.testTag("read"), style = Weave.type.body)
                    WeaveInlineTextField(notes, {}, Modifier.testTag("edit"), singleLine = false)
                }
            }
        }
        assertEquals(bounds("read").height, bounds("edit").height, 0f)
    }

    /** The first character lands where the placeholder was: an empty field is as tall as one line of text, read or edited. */
    @Test
    fun anEmptyInlineFieldIsOneLineTall() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveText("Notes", Modifier.testTag("read"))
                    for (single in listOf(true, false)) {
                        WeaveInlineTextField("", {}, Modifier.testTag("empty$single"), singleLine = single)
                        WeaveInlineTextField("", {}, Modifier.testTag("placeholder$single"), placeholder = "Notes", singleLine = single)
                        WeaveInlineTextField("Notes", {}, Modifier.testTag("filled$single"), singleLine = single)
                    }
                }
            }
        }
        val heights = listOf("empty", "placeholder", "filled").flatMap { listOf("${it}true", "${it}false") }.associateWith { bounds(it).height }
        assertEquals(heights.mapValues { bounds("read").height }, heights)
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
