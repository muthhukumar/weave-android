package com.muthukumar.weave

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0's bare text field: what a screen reader hears, its states, its cursor and its selection colours. */
@RunWith(RobolectricTestRunner::class)
class WeaveBasicFieldTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition
    private val light = theme.defaultLight
    private var view: View? = null

    @Composable
    private fun Themed(content: @Composable () -> Unit) {
        WeaveTheme(theme, mode = light, reduceMotion = true) {
            view = LocalView.current
            content()
        }
    }

    /** What the platform's own accessibility node says: the thing TalkBack reads, not the semantics Compose stores. */
    private fun nodeInfo(tag: String = "f"): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
    }

    private fun textStyle(tag: String = "f"): TextStyle {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action!!(layouts)
        return layouts.last().layoutInput.style
    }

    @Test
    fun labelValueHelperAndErrorAreAllOnTheOneNodeAndInThatOrder() {
        var ink = Color.Unspecified
        var text by mutableStateOf("ada@example.com")
        compose.setContent {
            Themed {
                ink = Weave.colors.text
                WeaveBasicField(
                    text,
                    { text = it },
                    Modifier.testTag("f"),
                    semanticLabel = "Email",
                    semanticHelper = "We use it to sign you in",
                    semanticError = "Enter a valid address",
                )
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("f", useUnmergedTree = true).fetchSemanticsNode()
        val info = nodeInfo()
        assertEquals("the typed text is still the node's text", "ada@example.com", info.text.toString())
        assertNull("a description would replace the value", info.contentDescription)
        assertEquals("Email", info.hintText.toString())
        // Compose 1.13's bridge leaves a text field's state description off the platform node under Robolectric (a
        // bare BasicTextField loses it too), so the helper is checked on the node's own semantics.
        assertEquals("the helper stays beside an error", "We use it to sign you in", node.config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals("the error is the node's error", "Enter a valid address", info.error.toString())
        val all = listOf(
            info.text,
            info.hintText,
            info.stateDescription ?: node.config.getOrNull(SemanticsProperties.StateDescription),
            info.error,
        ).joinToString("|")
        assertEquals("one of each", 1, count(all, "Email"))
        assertEquals(1, count(all, "ada@example.com"))
        assertEquals(1, count(all, "We use it to sign you in"))
        assertEquals(1, count(all, "Enter a valid address"))
        assertEquals(ink, textStyle().color)
    }

    /** The placeholder the caller draws is never the field's label: an empty field with one still has no hint. */
    @Test
    fun aPlaceholderIsNeverTheLabel() {
        compose.setContent {
            Themed {
                WeaveBasicField(
                    "",
                    {},
                    Modifier.testTag("f"),
                    decoration = { inner ->
                        Box {
                            BasicText("What needs doing?")
                            inner()
                        }
                    },
                )
            }
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertNull("nothing is the field's hint", info.hintText)
        assertNull(info.contentDescription)
        assertEquals("", info.text.toString())
    }

    @Test
    fun aPasswordIsNeverTheNodesText() {
        var text by mutableStateOf("hunter2")
        compose.setContent {
            Themed {
                WeaveBasicField(
                    text,
                    { text = it },
                    Modifier.testTag("f"),
                    visualTransformation = PasswordVisualTransformation(),
                    semanticLabel = "Password",
                )
            }
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertFalse("the plain password is nowhere on the node", info.text.toString().contains("hunter2"))
        assertFalse(info.text.toString().contains("hunter2"))
        assertTrue("it is still the typed text, masked", info.text.isNotEmpty())
        assertEquals("Password", info.hintText.toString())
    }

    @Test
    fun aDisabledFieldTakesNoFocusIsAnnouncedDisabledAndUsesTheDisabledInk() {
        var disabled = Color.Unspecified
        compose.setContent {
            Themed {
                disabled = Weave.colors.textDisabled
                WeaveBasicField("Water", {}, Modifier.testTag("f"), enabled = false)
            }
        }
        compose.onNodeWithTag("f").performClick()
        val node = compose.onNodeWithTag("f", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("it takes no focus", node.config.getOrNull(SemanticsProperties.Focused) != true)
        assertFalse("announced disabled", nodeInfo().isEnabled)
        assertEquals(disabled, textStyle().color)
    }

    @Test
    fun aReadOnlyFieldKeepsItsInkTakesFocusAndOffersNoSetText() {
        var ink = Color.Unspecified
        var text by mutableStateOf("Water")
        compose.setContent {
            Themed {
                ink = Weave.colors.text
                WeaveBasicField(text, { text = it }, Modifier.testTag("f"), readOnly = true)
            }
        }
        compose.onNodeWithTag("f").performClick().assertIsFocused()
        assertEquals("its own ink", ink, textStyle().color)
        val node = compose.onNodeWithTag("f", useUnmergedTree = true).fetchSemanticsNode()
        assertFalse("nothing can set its text", node.config.contains(SemanticsActions.SetText))
        assertTrue("but it can be selected", node.config.contains(SemanticsActions.SetSelection))
    }

    @Test
    fun aSingleLineFieldWithMoreMinLinesThanOneStaysOneLineAndDoesNotCrash() {
        var text by mutableStateOf("Water")
        compose.setContent {
            Themed {
                Column {
                    WeaveBasicField(text, { text = it }, Modifier.testTag("f"), singleLine = true, minLines = 3, maxLines = 3)
                    WeaveBasicField("Water", {}, Modifier.testTag("plain"))
                }
            }
        }
        compose.onNodeWithTag("f").performClick()
        compose.onNodeWithTag("f").performTextInput("!")
        compose.waitForIdle()
        assertEquals(
            "one line high, like a plain single-line field",
            compose.onNodeWithTag("plain").fetchSemanticsNode().size.height,
            compose.onNodeWithTag("f").fetchSemanticsNode().size.height,
        )
    }

    @Test
    fun aTextFieldStartsWithTheCursorAfterTheTextEvenWhenTheValueArrivesLater() {
        val requester = FocusRequester()
        var text by mutableStateOf("")
        compose.setContent {
            Themed { WeaveBasicField(text, { text = it }, Modifier.testTag("f").focusRequester(requester)) }
        }
        // The caller's text arrives while the field is composed but not yet focused: the cursor is after it.
        compose.runOnIdle { text = "Water" }
        compose.waitForIdle()
        compose.runOnIdle { requester.requestFocus() }
        compose.onNodeWithTag("f").performTextInput(" plants")
        assertEquals("Water plants", text)
    }

    @Test
    fun textSetFromOutsideKeepsACursorAtTheEndAtTheEnd() {
        var text by mutableStateOf("")
        compose.setContent { Themed { WeaveBasicField(text, { text = it }, Modifier.testTag("f")) } }
        compose.onNodeWithTag("f").performClick()
        compose.onNodeWithTag("f").performTextInput("Water")
        var outside = "Draft"
        compose.runOnIdle { text = outside }
        compose.waitForIdle()
        compose.onNodeWithTag("f").performTextInput(" it")
        assertEquals("Draft it", text)
    }

    @Test
    fun aMovedCursorDoesNotCallTheCallerAgain() {
        var changes = 0
        var text by mutableStateOf("Water")
        compose.setContent {
            Themed { WeaveBasicField(text, { text = it; changes++ }, Modifier.testTag("f")) }
        }
        compose.onNodeWithTag("f").performClick()
        compose.onNodeWithTag("f").performTextInput("!")
        assertEquals(1, changes)
        val node = compose.onNodeWithTag("f", useUnmergedTree = true).fetchSemanticsNode()
        compose.runOnIdle { node.config[SemanticsActions.SetSelection].action!!(0, 2, false) }
        compose.waitForIdle()
        assertEquals("a cursor move is not a text change", 1, changes)
    }

    @Test
    fun twoChangesInOneFrameBothReachTheCaller() {
        val heard = mutableListOf<String>()
        var text by mutableStateOf("")
        compose.setContent {
            Themed {
                WeaveBasicField(text, { text = it; heard += it }, Modifier.testTag("f"))
            }
        }
        compose.onNodeWithTag("f").performClick()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("f").performTextInput("a")
        compose.onNodeWithTag("f").performTextInput("b")
        compose.mainClock.advanceTimeBy(100)
        assertEquals(listOf("a", "ab"), heard)
    }

    @Test
    fun theFieldsSelectionColoursStayOutOfWhatTheCallerDraws() {
        val caller = TextSelectionColors(handleColor = Color.Magenta, backgroundColor = Color.Cyan)
        var seen: TextSelectionColors? = null
        compose.setContent {
            Themed {
                CompositionLocalProvider(LocalTextSelectionColors provides caller) {
                    WeaveBasicField(
                        "Water",
                        {},
                        Modifier.testTag("f"),
                        decoration = { inner ->
                            seen = LocalTextSelectionColors.current
                            inner()
                        },
                    )
                }
            }
        }
        compose.waitForIdle()
        assertEquals("the caller's own colours, untouched", caller, seen)
    }

    /** The autofill hint is the caller's, on the field's own node, beside the label the field sets itself. */
    @Test
    fun anAutofillHintOnTheCallersModifierLandsOnTheFieldBesideItsLabel() {
        compose.setContent {
            Themed {
                WeaveBasicField(
                    "ada@example.com",
                    {},
                    Modifier.testTag("f").contentType(ContentType.EmailAddress),
                    semanticLabel = "Email",
                )
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("f", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(ContentType.EmailAddress, node.config.getOrNull(SemanticsProperties.ContentType))
        assertEquals("Email", node.config.getOrNull(SemanticsProperties.HintText))
    }

    private fun count(text: String, part: String): Int {
        var found = 0
        var at = text.indexOf(part)
        while (at >= 0) {
            found++
            at = text.indexOf(part, at + part.length)
        }
        return found
    }
}
