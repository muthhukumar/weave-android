package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Text edited where it is read: it takes the room of the text it looks like. */
@RunWith(RobolectricTestRunner::class)
class WeaveInlineTextFieldTest {
    @get:Rule val compose = createComposeRule()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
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
    @Test
    fun inlineFields() = compose.weaveSnapshot("WeaveInlineTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveInlineTextField("Water the plants before the weekend", {}, style = Weave.type.headline, singleLine = false)
            WeaveInlineTextField("", {}, placeholder = "Notes", singleLine = false, minLines = 3)
            WeaveInlineTextField("Balcony first", {})
        }
    }
}
