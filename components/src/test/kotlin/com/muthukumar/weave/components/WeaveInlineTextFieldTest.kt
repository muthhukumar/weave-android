package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Text edited where it is read: it takes the room of the text it looks like. */
@RunWith(RobolectricTestRunner::class)
class WeaveInlineTextFieldTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null
    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun fieldNode(tag: String? = null) = if (tag == null) {
        compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()
    } else {
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
    }
    private fun fieldConfig(tag: String? = null) = fieldNode(tag).config

    private fun info(tag: String? = null): AccessibilityNodeInfo {
        val node = fieldNode(tag)
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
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

    /** The placeholder is the label, filled or empty, and is read once: filled says the text and the label, empty only the label. */
    @Test
    fun placeholderIsTheLabelFilledOrEmpty() {
        var value by mutableStateOf("")
        compose.setContent {
            view = LocalView.current
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveInlineTextField(value, { value = it }, Modifier.testTag("field"), placeholder = "Title")
                }
            }
        }
        compose.waitForIdle()
        var node = info("field")
        assertEquals("Title", node.hintText.toString())
        assertEquals("", node.text?.toString().orEmpty())
        assertNull("no description replaces the text", node.contentDescription)
        val placeholder = compose.onNodeWithText("Title", useUnmergedTree = true).fetchSemanticsNode()
        val placeholderInfo = view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(placeholder.id)
        assertFalse("the drawn placeholder is hidden from TalkBack", placeholderInfo?.isVisibleToUser == true)
        assertTrue(
            "Android is told the drawn placeholder is not offered",
            compose.weaveProbe().lines().any { "\"Title\"" in it && "NOT OFFERED" in it },
        )
        compose.runOnIdle { value = "Water the plants" }
        compose.waitForIdle()
        node = info("field")
        assertEquals("Water the plants", node.text.toString())
        assertEquals("Title", node.hintText.toString())
        assertNull(node.contentDescription)
    }

    /** Without a placeholder the field has no label of its own. */
    @Test
    fun withoutPlaceholderThereIsNoLabel() {
        compose.setContent {
            view = LocalView.current
            NorthstarTheme(reduceMotion = true) {
                WeaveInlineTextField("Water the plants", {}, Modifier.testTag("field"))
            }
        }
        compose.waitForIdle()
        val node = info("field")
        assertEquals("Water the plants", node.text.toString())
        assertNull("no hint", node.hintText)
        assertNull(node.contentDescription)
    }

    /** Disabled greys the text and placeholder and blocks input. */
    @Test
    fun disabledGreysTheTextAndBlocksInput() {
        var value by mutableStateOf("Locked title")
        compose.setContent {
            view = LocalView.current
            NorthstarTheme(reduceMotion = true) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveInlineTextField(value, { value = it }, Modifier.testTag("disabled"), enabled = false)
                    WeaveInlineTextField("", {}, Modifier.testTag("emptyDisabled"), placeholder = "Notes", enabled = false)
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("disabled", useUnmergedTree = true)
        node.assertIsNotEnabled()
        assertTrue(fieldConfig("disabled").contains(SemanticsProperties.Disabled))
        assertFalse("no text-input action reaches a disabled field", fieldConfig("disabled").contains(SemanticsActions.SetText))
        assertFalse("TalkBack is told it is disabled", info("disabled").isEnabled)
        // The disabled text keeps its value; the empty field keeps its label while blocking input.
        assertEquals("Locked title", fieldConfig("disabled")[SemanticsProperties.EditableText].text)
        assertEquals("Notes", info("emptyDisabled").hintText.toString())
        assertFalse(fieldConfig("emptyDisabled").contains(SemanticsActions.SetText))
        val placeholder = compose.onNodeWithText("Notes", useUnmergedTree = true).fetchSemanticsNode()
        val placeholderInfo = view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(placeholder.id)
        assertFalse("the disabled placeholder is hidden from TalkBack", placeholderInfo?.isVisibleToUser == true)
        assertEquals("Locked title", value)
    }

    /** In a parent as tall as its tallest child, an inline field is exactly as tall as anywhere else. */
    @Test
    fun sameHeightInAnIntrinsicRow() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp)) {
                    WeaveInlineTextField("Water the plants on the balcony", {}, Modifier.testTag("plain"), style = Weave.type.headline, singleLine = false)
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                        WeaveInlineTextField("Water the plants on the balcony", {}, Modifier.fillMaxWidth(), style = Weave.type.headline, singleLine = false)
                    }
                }
            }
        }
        assertEquals(
            compose.onNodeWithTag("plain").fetchSemanticsNode().size.height,
            compose.onNodeWithTag("row").fetchSemanticsNode().size.height,
        )
    }

    /** Right to left: the placeholder and text lead from the right edge, and nothing is cut. */
    @Test
    fun rightToLeftLeadsFromTheRightEdge() {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(reduceMotion = true) {
                    Column {
                        WeaveInlineTextField("", {}, Modifier.testTag("field"), placeholder = "Notes")
                        WeaveText("வாடிக்கையாளர் சேவை\n" + "ग्राहक सेवा", Modifier.testTag("tall"), style = Weave.type.headline)
                        WeaveInlineTextField("வாடிக்கையாளர் சேவை\n" + "ग्राहक सेवा", {}, Modifier.testTag("tallField"), style = Weave.type.headline, singleLine = false)
                    }
                }
            }
        }
        compose.waitForIdle()
        val field = bounds("field")
        val hint = textBounds("Notes")
        assertEquals("the hint starts at the right edge", field.right, hint.right, 1f)
        val tall = bounds("tall")
        val tallField = bounds("tallField")
        assertEquals(tall.height, tallField.height)
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        fieldConfig("tallField")[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertFalse("the tall scripts are not clipped", layouts.any { it.didOverflowHeight || (0 until it.lineCount).any { line -> it.isLineEllipsized(line) } })
    }

    /** A Tamil text with tall letters is not cut at 200% text. */
    @Test
    fun tamilTallLettersAtTwiceTextSizeAreNotCut() {
        val text = "வாடிக்கையாளர் சேவை"
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.width(320.dp)) {
                        WeaveInlineTextField(text, {}, Modifier.testTag("field"), style = Weave.type.headline, singleLine = false)
                    }
                }
            }
        }
        compose.waitForIdle()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        fieldConfig("field")[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertFalse("no ellipsis and no lost lines", layouts.any { it.didOverflowHeight || (0 until it.lineCount).any { line -> it.isLineEllipsized(line) } })
        val field = bounds("field")
        val node = fieldNode("field").boundsInRoot
        assertTrue("text inside the field", node.top >= field.top - 1f && node.bottom <= field.bottom + 1f)
    }

    /** A text set from outside lands later, with the cursor after it so typing continues from the end. */
    @Test
    fun externalValueSetLaterLandsWithCursorAtTheEnd() {
        var value by mutableStateOf("Balcony")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveInlineTextField(value, { value = it }, Modifier.testTag("field"))
            }
        }
        compose.onNodeWithTag("field").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("field").performTextInput(" first")
        compose.waitForIdle()
        assertEquals("Balcony first", value)
        compose.runOnIdle { value = "வணக்கம்" }
        compose.waitForIdle()
        assertEquals("வணக்கம்", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.onNodeWithTag("field").performTextInput("!")
        compose.waitForIdle()
        assertEquals("வணக்கம்!", value)
    }

    @Test
    fun inlineFields() = compose.weaveSnapshot("WeaveInlineTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveInlineTextField("Water the plants before the weekend", {}, style = Weave.type.headline, singleLine = false)
            WeaveInlineTextField("", {}, placeholder = "Notes", singleLine = false, minLines = 3)
            WeaveInlineTextField("Balcony first", {})
        }
    }

    @Test
    fun disabledState() = compose.weaveSnapshot("WeaveInlineTextField_disabled", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveInlineTextField("Locked title", {}, style = Weave.type.headline, singleLine = false, enabled = false)
            WeaveInlineTextField("", {}, placeholder = "Notes", singleLine = false, minLines = 3, enabled = false)
            WeaveInlineTextField("Locked note", {}, enabled = false)
        }
    }
}
