package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.foundation.background
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.launch
import org.robolectric.RobolectricTestRunner

/** WeaveTextField: its semantics, grapheme limit, clear button, states, motion and right-to-left layout. */
@RunWith(RobolectricTestRunner::class)
class WeaveTextFieldTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null
    private var clipboard: ClipboardManager? = null

    private fun setField(reduceMotion: Boolean = true, content: @Composable () -> Unit) {
        compose.setWeaveContent(reduceMotion = reduceMotion) {
            view = LocalView.current
            clipboard = LocalClipboardManager.current
            content()
        }
    }

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun fieldNode() = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()

    private fun fieldConfig() = fieldNode().config

    private fun assertHiddenFromA11y(text: String) {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("\"$text\" is hidden from a screen reader", node.config.contains(SemanticsProperties.HideFromAccessibility))
    }

    private fun nodeInfo(view: View? = this.view): AccessibilityNodeInfo {
        val node = fieldNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
    }

    private fun clickField() {
        compose.onNode(editable, useUnmergedTree = true).performClick()
    }

    private fun connection(): InputConnection {
        val connection = compose.runOnUiThread {
            requireNotNull(view?.onCreateInputConnection(EditorInfo())) { "the focused field made no input connection" }
        }
        return connection
    }

    private fun commit(text: String) {
        val c = connection()
        compose.runOnUiThread { c.commitText(text, 1) }
        compose.waitForIdle()
    }

    private fun selection(range: TextRange) {
        val node = fieldNode()
        compose.runOnUiThread { node.config[SemanticsActions.SetSelection].action!!(range.start, range.end, false) }
        compose.waitForIdle()
    }

    @Test
    fun labelValueHelperCounterAndErrorAreOnTheOneAccessibilityNode() {
        setField {
            WeaveTextField(
                "98765 43210",
                {},
                label = "Mobile number",
                helper = "We use it for delivery",
                error = "Enter a valid number",
                maxLength = 20,
            )
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertEquals("98765 43210", info.text.toString())
        assertNull("the value is the node's text, not a description", info.contentDescription)
        assertEquals("Mobile number, We use it for delivery, 11/20", info.hintText.toString())
        assertEquals("Enter a valid number", info.error.toString())
        val all = listOf(info.text, info.hintText, info.stateDescription, info.error).joinToString("|")
        fun count(part: String): Int {
            var found = 0
            var at = all.indexOf(part)
            while (at >= 0) {
                found++
                at = all.indexOf(part, at + part.length)
            }
            return found
        }
        assertEquals("the label is said once", 1, count("Mobile number"))
        assertEquals("the value is said once", 1, count("98765 43210"))
        assertEquals("the helper is said once", 1, count("We use it for delivery"))
        assertEquals("the counter is said once", 1, count("11/20"))
        assertEquals("the error is said once on the field", 1, count("Enter a valid number"))
        // The visible label, helper and counter are hidden from the screen reader; their words live on the field.
        assertHiddenFromA11y("Mobile number")
        assertHiddenFromA11y("11/20")
        val error = compose.onNodeWithText("Enter a valid number", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals("the error line is a polite live region", LiveRegionMode.Polite, error.config.getOrNull(SemanticsProperties.LiveRegion))
        compose.assertWeaveA11y()
    }

    /** The check is silent, so the field says it: "Valid", the app's own words, or nothing — and never beside an error. */
    @Test
    fun aSuccessIsSaidAfterTheLabel() {
        var error by mutableStateOf<String?>(null)
        var words by mutableStateOf<String?>(null)
        setField {
            val said = words
            if (said == null) {
                WeaveTextField("asha", {}, label = "Username", helper = "Others see it", error = error, success = true)
            } else {
                WeaveTextField("asha", {}, label = "Username", helper = "Others see it", success = true, successMessage = said)
            }
        }
        fun hint(): String {
            compose.waitForIdle()
            return nodeInfo().hintText.toString()
        }
        assertEquals("Username, Valid, Others see it", hint())
        error = "Taken"
        assertEquals("Username, Others see it", hint())
        words = "Username is free"
        assertEquals("Username, Username is free, Others see it", hint())
        words = ""
        assertEquals("Username, Others see it", hint())
    }

    @Test
    fun placeholderLeavesTheMomentTextArrives() {
        var text by mutableStateOf("")
        setField { WeaveTextField(text, { text = it }, placeholder = "What needs doing?") }
        compose.onNodeWithText("What needs doing?").assertExists()
        compose.mainClock.autoAdvance = false
        text = "a"
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("What needs doing?").assertDoesNotExist()
    }

    @Test
    fun prefixAndSuffixStayVisibleAndPlaceholderStartsAfterPrefix() {
        setField { WeaveTextField("", {}, label = "Amount", prefix = "₹", suffix = "kg", placeholder = "0") }
        compose.waitForIdle()
        val prefix = compose.onNodeWithText("₹", useUnmergedTree = true).getBoundsInRoot()
        val suffix = compose.onNodeWithText("kg", useUnmergedTree = true).getBoundsInRoot()
        val placeholder = compose.onNodeWithText("0", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the prefix is visible in an empty field", prefix.width.value > 0f)
        assertTrue("the suffix is visible in an empty field", suffix.width.value > 0f)
        assertTrue("the placeholder starts after the prefix: prefix $prefix placeholder $placeholder", placeholder.left.value >= prefix.right.value - 0.5f)
    }

    @Test
    fun maxLengthCountsGraphemesAndNeverCutsOneInHalf() {
        var text by mutableStateOf("")
        setField { WeaveTextField(text, { text = it }, label = "Name", maxLength = 2) }
        clickField()
        val c = connection()
        compose.runOnUiThread { c.commitText("👍🏽", 1) }
        compose.waitForIdle()
        assertEquals("a skin-toned emoji is one letter", "👍🏽", text)
        assertHiddenFromA11y("1/2")
        compose.runOnUiThread { c.commitText("கா", 1) }
        compose.waitForIdle()
        assertEquals("a Tamil vowel sign stays with its letter", "👍🏽கா", text)
        compose.runOnUiThread { c.commitText("x", 1) }
        compose.waitForIdle()
        assertEquals("typing at the limit does nothing", "👍🏽கா", text)
        // A pasted cluster that would overflow is dropped whole, never cut.
        text = ""
        compose.waitForIdle()
        compose.runOnUiThread { c.commitText("किकाx", 1) }
        compose.waitForIdle()
        assertEquals("Hindi syllables count as one letter each", "किका", text)
    }

    @Test
    fun maxLengthPasteKeepsWhatFitsAtTheCursorAndLeavesTheTextAfterAlone() {
        var text by mutableStateOf("abcd")
        setField { WeaveTextField(text, { text = it }, label = "Code", maxLength = 5) }
        clickField()
        selection(TextRange(2))
        val c = connection()
        compose.runOnUiThread { c.commitText("XYZ", 1) }
        compose.waitForIdle()
        assertEquals("only the part that fits lands at the cursor", "abXcd", text)
        val after = fieldConfig()[SemanticsProperties.TextSelectionRange]
        assertEquals("the cursor sits after the kept part", TextRange(3), after)
        // At the limit nothing more can be typed.
        compose.runOnUiThread { c.commitText("Z", 1) }
        compose.waitForIdle()
        assertEquals("abXcd", text)
    }

    @Test
    fun maxLengthComposingWordOverLimitDoesNotDuplicateOrLoseLetters() {
        var text by mutableStateOf("")
        setField { WeaveTextField(text, { text = it }, label = "Name", maxLength = 2) }
        clickField()
        val c = connection()
        compose.runOnUiThread { c.setComposingText("कि", 1) }
        compose.waitForIdle()
        compose.runOnUiThread { c.setComposingText("किकिका", 1) }
        compose.waitForIdle()
        // The over-limit composing update is cut at a cluster boundary; committing it keeps those letters once.
        assertEquals("किकि", text)
        compose.runOnUiThread { c.commitText("किकिका", 1) }
        compose.waitForIdle()
        assertEquals("किकि", text)
        val config = fieldConfig()
        assertEquals("किकि", config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun valueLongerThanLimitIsShownWholeCanShortenAndCannotGrow() {
        var text by mutableStateOf("abcdef")
        setField { WeaveTextField(text, { text = it }, label = "Code", maxLength = 3) }
        compose.waitForIdle()
        assertEquals("abcdef", fieldConfig()[SemanticsProperties.EditableText].text)
        assertHiddenFromA11y("6/3")
        clickField()
        val c = connection()
        compose.runOnUiThread { c.commitText("g", 1) }
        compose.waitForIdle()
        assertEquals("an over-limit field cannot grow", "abcdef", text)
        compose.runOnUiThread { c.deleteSurroundingText(1, 0) }
        compose.waitForIdle()
        assertEquals("it can be shortened", "abcde", text)
        compose.runOnUiThread { c.deleteSurroundingText(2, 0) }
        compose.waitForIdle()
        assertEquals("abc", text)
    }

    @Test
    fun aCallerThatRefusesAChangeKeepsItsTextAndCursor() {
        var text by mutableStateOf("abcd")
        var changes = 0
        setField {
            WeaveTextField(text, { if (it.length <= 4) { text = it } else changes++ }, label = "Code")
        }
        clickField()
        selection(TextRange(2))
        val c = connection()
        compose.runOnUiThread { c.commitText("X", 1) }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertEquals("the refused text is not kept", "abcd", text)
        assertEquals("the field shows the caller's text", "abcd", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals("the cursor stays where it was", TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        assertTrue(changes > 0)
        compose.assertWeaveA11y()
    }

    @Test
    fun aCallerThatUppercasesOrTrimsKeepsTheCursorRight() {
        var text by mutableStateOf("abc")
        var uppercase by mutableStateOf(true)
        setField {
            WeaveTextField(text, { next -> text = if (uppercase) next.uppercase() else next.trim() }, label = "Code")
        }
        clickField()
        selection(TextRange(1))
        commit("x")
        assertEquals("AXBC", text)
        assertEquals("the cursor moves one letter in after the inserted one", TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        // Trimming trailing spaces keeps the cursor at the end.
        uppercase = false
        text = "abc"
        compose.waitForIdle()
        selection(TextRange(3))
        commit(" ")
        assertEquals("abc", text)
        assertEquals("the cursor stays at the end", TextRange(3), fieldConfig()[SemanticsProperties.TextSelectionRange])
        commit("d")
        assertEquals("abcd", text)
        assertEquals(TextRange(4), fieldConfig()[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun aCallerThatAnswersAFrameLaterKeepsQuickTypingAndStaleAnswers() {
        var text by mutableStateOf("")
        var pending by mutableStateOf<String?>(null)
        setField(reduceMotion = true) {
            LaunchedEffect(pending) {
                val answer = pending ?: return@LaunchedEffect
                androidx.compose.runtime.withFrameNanos { }
                pending = null
                text = answer.uppercase()
            }
            WeaveTextField(text, { pending = it }, label = "Code")
        }
        clickField()
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performTextInput("a")
        compose.onNode(editable, useUnmergedTree = true).performTextInput("b")
        // The caller's answer arrives a frame later: both quickly typed letters survive.
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("AB", text)
        assertEquals("AB", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aCallerThatAnswersStaleEditsLateLosesNoQuickLetters() {
        var text by mutableStateOf("")
        var launches = 0
        setField {
            val scope = rememberCoroutineScope()
            WeaveTextField(
                text,
                { next ->
                    val wait = if (launches++ == 0) 2 else 6
                    scope.launch {
                        repeat(wait) { withFrameNanos { } }
                        text = next.uppercase()
                    }
                },
                label = "Code",
            )
        }
        clickField()
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performTextInput("a")
        compose.onNode(editable, useUnmergedTree = true).performTextInput("b")
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        // The caller's first, stale answer ("A") arrives while "ab" is already pending; the field keeps "ab".
        assertEquals("A", text)
        assertEquals("ab", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("AB", text)
        assertEquals("AB", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aCallerThatRefusesClearKeepsTheTextAndClearButton() {
        var text by mutableStateOf("abc")
        var changes = 0
        setField { WeaveTextField(text, { changes++ }, label = "Name", clearable = true) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Clear Name", useUnmergedTree = true).performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        assertEquals("the refused clear is not kept", "abc", text)
        assertEquals("the field shows the caller's text", "abc", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.onNodeWithContentDescription("Clear Name", useUnmergedTree = true).assertExists()
        assertTrue(changes > 0)
    }

    @Test
    fun clearButtonOpensWithWidthAndFadeKeepsFocusActsOnceAndTakes48() {
        var text by mutableStateOf("")
        var changes = 0
        setField(reduceMotion = false) {
            WeaveTextField(text, { text = it; changes++ }, Modifier.testTag("field"), label = "Name", clearable = true)
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height
        compose.onNode(editable, useUnmergedTree = true).performClick()
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performTextInput("x")
        val widths = mutableListOf<Float>()
        val inputWidths = mutableListOf<Float>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            widths += compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot().width.value
            inputWidths += compose.onNodeWithTag(FIELD_INPUT_TAG, useUnmergedTree = true).getBoundsInRoot().width.value
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the clear button opens through more than four sizes: $widths", widths.distinct().size > 4)
        assertTrue("the typed text area follows the opening button: $inputWidths", inputWidths.distinct().size > 4)
        val clear = compose.onNodeWithContentDescription("Clear Name", useUnmergedTree = true)
        val bounds = compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("48dp tall", 48f, bounds.height.value, 1f)
        assertEquals("48dp wide", 48f, bounds.width.value, 1f)
        assertEquals("the field is no taller with a clear button", plain.value, compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height.value, 1f)
        // Two quick taps act once, and the button closes with width rather than popping.
        val beforeChanges = changes
        compose.mainClock.autoAdvance = false
        clear.performClick()
        clear.performClick()
        val closing = mutableListOf<Float>()
        repeat(16) {
            compose.mainClock.advanceTimeByFrame()
            closing += compose.onAllNodesWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).fetchSemanticsNodes()
                .maxOfOrNull { it.boundsInRoot.width } ?: 0f
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("clear acts once", beforeChanges + 1, changes)
        assertEquals("", text)
        val openFrames = closing.filter { it > 0f }
        assertTrue("the clear button closes through more than four sizes: $closing", openFrames.distinct().size > 4)
        compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).assertDoesNotExist()
        assertTrue("the field keeps focus after clearing", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        // And the keyboard still types into the field.
        commit("z")
        assertEquals("z", text)
        compose.assertWeaveA11y()
    }

    @Test
    fun clearWithoutALabelIsCalledClearText() {
        var text by mutableStateOf("abc")
        setField { WeaveTextField(text, { text = it }, clearable = true) }
        compose.onNodeWithContentDescription("Clear text", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals("", text)
    }

    @Test
    fun readOnlyCanBeFocusedSelectedAndCopiedButNeverEdited() {
        var text by mutableStateOf("INV-2048")
        var edited = 0
        setField {
            WeaveTextField(text, { text = it; edited++ }, label = "Invoice", readOnly = true, contentType = androidx.compose.ui.autofill.ContentType.EmailAddress)
        }
        clickField()
        compose.waitForIdle()
        assertTrue("read-only takes focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertFalse("nothing can set its text", fieldConfig().contains(SemanticsActions.SetText))
        assertTrue("but it can be selected", fieldConfig().contains(SemanticsActions.SetSelection))
        assertNull("autofill is not offered on a read-only field", fieldConfig().getOrNull(SemanticsProperties.ContentType))
        selection(TextRange(0, 8))
        assertEquals(TextRange(0, 8), fieldConfig()[SemanticsProperties.TextSelectionRange])
        val clip = requireNotNull(clipboard)
        compose.runOnUiThread { clip.setText(AnnotatedString("before")) }
        val copy = requireNotNull(fieldConfig().getOrNull(SemanticsActions.CopyText)) { "no copy action" }
        compose.runOnUiThread { copy.action?.invoke() }
        compose.waitForIdle()
        assertEquals("read-only text can be copied", "INV-2048", clip.getText()?.text)
        // A read-only field opens no keyboard: the view hands out no input connection.
        val connection = compose.runOnUiThread { view?.onCreateInputConnection(EditorInfo()) }
        assertNull("a read-only field never opens the keyboard", connection)
        val paste = fieldConfig().getOrNull(SemanticsActions.PasteText)
        if (paste != null) {
            compose.runOnUiThread { paste.action?.invoke() }
            compose.waitForIdle()
        }
        assertEquals("read-only blocks pastes", "INV-2048", text)
        assertEquals(0, edited)
    }

    @Test
    fun disabledFieldTakesNoFocusIsAnnouncedDisabledAndHidesClear() {
        var text by mutableStateOf("abc")
        setField { WeaveTextField(text, { text = it }, label = "Name", enabled = false, clearable = true, error = "Bad name") }
        compose.onNode(editable, useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertFalse("a disabled field takes no focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertFalse("announced disabled", nodeInfo().isEnabled)
        compose.onNodeWithContentDescription("Clear Name", useUnmergedTree = true).assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun borderPrecedenceDisabledOverErrorOverFocusOverSuccess() {
        var enabled by mutableStateOf(true)
        var success by mutableStateOf(false)
        var error by mutableStateOf<String?>(null)
        val focus = FocusRequester()
        var restBorder = Color.Unspecified
        var successInk = Color.Unspecified
        var focusInk = Color.Unspecified
        var dangerInk = Color.Unspecified
        var groundInk = Color.Unspecified
        setField {
            val c = Weave.colors
            restBorder = c.border
            successInk = c.success
            focusInk = c.focusRing
            dangerInk = c.danger
            groundInk = c.surface
            WeaveTextField(
                "abc",
                {},
                Modifier.focusRequester(focus),
                label = "Name",
                enabled = enabled,
                success = success,
                error = error,
            )
        }
        compose.waitForIdle()
        val rest = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        fun edgeColor(): Color {
            val pixels = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
            val y = pixels.height / 2
            return pixels[0, y]
        }
        fun near(a: Color, b: Color): Boolean =
            kotlin.math.abs(a.red - b.red) < 0.03f && kotlin.math.abs(a.green - b.green) < 0.03f && kotlin.math.abs(a.blue - b.blue) < 0.03f
        fun borderCoverage(ink: Color): Float {
            val pixels = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
            val y = pixels.height / 2
            val r = ink.red - groundInk.red
            val g = ink.green - groundInk.green
            val b = ink.blue - groundInk.blue
            val length = r * r + g * g + b * b
            var total = 0f
            for (x in 0 until pixels.width) {
                val p = pixels[x, y]
                val alpha = ((p.red - groundInk.red) * r + (p.green - groundInk.green) * g + (p.blue - groundInk.blue) * b) / length
                if (alpha <= 0.005f) break
                total += alpha.coerceIn(0f, 1f)
            }
            return total
        }
        assertTrue("rest is the border colour", near(edgeColor(), restBorder))
        val hairline = borderCoverage(restBorder)
        assertEquals("rest is the one-pixel hairline: $hairline", 1f, hairline, 0.15f)
        success = true
        compose.waitForIdle()
        assertTrue("success is the success colour", near(edgeColor(), successInk))
        val successWidth = borderCoverage(successInk)
        assertTrue("success border is 2dp, wider than the hairline: $successWidth vs $hairline", successWidth >= hairline + 0.3f)
        compose.runOnUiThread { focus.requestFocus() }
        compose.waitForIdle()
        assertTrue("focus wins over success", near(edgeColor(), focusInk))
        assertTrue("focus border is 2dp: ${borderCoverage(focusInk)}", borderCoverage(focusInk) >= hairline + 0.3f)
        assertTrue("focus snapshot is focused", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        error = "Bad"
        compose.waitForIdle()
        assertTrue("error wins over focus", near(edgeColor(), dangerInk))
        assertTrue("error border is 2dp: ${borderCoverage(dangerInk)}", borderCoverage(dangerInk) >= hairline + 0.3f)
        enabled = false
        compose.waitForIdle()
        assertTrue("disabled wins over error", near(edgeColor(), restBorder))
        assertTrue(rest.width.value > 0f)
    }

    @Test
    fun errorAppearsOnceAsAPoliteLiveRegion() {
        var text by mutableStateOf("")
        var touched by mutableStateOf(false)
        setField {
            WeaveTextField(
                text,
                { text = it; touched = true },
                label = "Name",
                error = if (touched && text.length < 3) "At least 3 letters" else null,
            )
        }
        compose.waitForIdle()
        assertTrue("no error before touching", compose.onAllNodesWithText("At least 3 letters", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        clickField()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("a")
        compose.waitForIdle()
        val errorNodes = compose.onAllNodesWithText("At least 3 letters", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("one error node", 1, errorNodes.size)
        assertEquals("the error is a polite live region", LiveRegionMode.Polite, errorNodes.single().config.getOrNull(SemanticsProperties.LiveRegion))
        assertEquals("the error is on the field", "At least 3 letters", nodeInfo().error.toString())
        compose.onNode(editable, useUnmergedTree = true).performTextInput("b")
        compose.waitForIdle()
        assertEquals("typing more does not add another error node", 1, compose.onAllNodesWithText("At least 3 letters", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("the error stays on the field", "At least 3 letters", nodeInfo().error.toString())
        assertHiddenFromA11y("Name")
        compose.assertWeaveA11y()
    }

    @Test
    fun contentTypeIsOfferedToAutofillUnlessReadOnly() {
        var readOnly by mutableStateOf(false)
        setField {
            WeaveTextField("me@example.com", {}, label = "Email", contentType = ContentType.EmailAddress, readOnly = readOnly)
        }
        compose.waitForIdle()
        assertEquals(ContentType.EmailAddress, fieldConfig().getOrNull(SemanticsProperties.ContentType))
        readOnly = true
        compose.waitForIdle()
        assertNull("read-only fields do not offer autofill", fieldConfig().getOrNull(SemanticsProperties.ContentType))
    }

    @Test
    fun successCheckIsSilentAndYieldsToErrorOrDisabled() {
        var success by mutableStateOf(true)
        var enabled by mutableStateOf(true)
        var error by mutableStateOf<String?>(null)
        setField {
            WeaveTextField("₹1,250", {}, label = "Amount", success = success, enabled = enabled, error = error)
        }
        compose.waitForIdle()
        val successIcon = compose.onNodeWithTag(SUCCESS_ICON_TAG, useUnmergedTree = true)
        successIcon.assertExists()
        val iconConfig = successIcon.fetchSemanticsNode().config
        assertNull("the success check says no words of its own", iconConfig.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("₹1,250", nodeInfo().text.toString())
        assertNull(nodeInfo().error)
        error = "Bad amount"
        compose.waitForIdle()
        successIcon.assertDoesNotExist()
        error = null
        compose.waitForIdle()
        successIcon.assertExists()
        enabled = false
        compose.waitForIdle()
        successIcon.assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun rightEndSlotsSitInTheRequiredOrder() {
        setField {
            WeaveTextField(
                "1250",
                {},
                Modifier.width(360.dp),
                label = "Amount",
                suffix = "kg",
                clearable = true,
                success = true,
                trailing = { WeaveText("INR") },
            )
        }
        compose.waitForIdle()
        val suffix = compose.onNodeWithText("kg", useUnmergedTree = true).getBoundsInRoot()
        val clear = compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot()
        val success = compose.onNodeWithTag(SUCCESS_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        val trailing = compose.onNodeWithText("INR", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("suffix is before clear: $suffix $clear", suffix.right.value <= clear.left.value + 1f)
        assertTrue("clear is before success: $clear $success", clear.right.value <= success.left.value + 1f)
        assertTrue("success is before trailing: $success $trailing", success.right.value <= trailing.left.value + 1f)
    }

    @Test
    fun narrowFieldAt200PercentKeepsRoomForTheTypedText() {
        var text by mutableStateOf("₹1,250")
        setField {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveTextField(
                    text,
                    { text = it },
                    Modifier.width(160.dp),
                    label = "Amount",
                    leadingIcon = Weave.icons.wallet,
                    prefix = "₹",
                    suffix = "kg",
                    clearable = true,
                    success = true,
                    trailing = { WeaveIconButton(Weave.icons.more, "More", {}, ground = false) },
                )
            }
        }
        compose.waitForIdle()
        val box = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        val input = compose.onNodeWithTag(FIELD_INPUT_TAG, useUnmergedTree = true).getBoundsInRoot()
        val clear = compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot()
        val trailing = compose.onNodeWithTag(TRAILING_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the field is 160 dp wide", 160f, box.width.value, 1f)
        assertTrue("the typed text keeps space8: $input", input.width.value >= 32f)
        assertEquals("clear keeps 48 dp", 48f, clear.width.value, 1f)
        assertEquals("clear keeps 48 dp", 48f, clear.height.value, 1f)
        assertEquals("trailing keeps 48 dp", 48f, trailing.width.value, 1f)
        assertTrue("the typed text never runs under a control: $input $clear", input.right.value <= clear.left.value + 0.5f)
        val prefixNodes = compose.onAllNodesWithText("₹", useUnmergedTree = true).fetchSemanticsNodes().filter { it.boundsInRoot.width > 0f }
        val suffixNodes = compose.onAllNodesWithText("kg", useUnmergedTree = true).fetchSemanticsNodes().filter { it.boundsInRoot.width > 0f }
        assertTrue("both fixed affixes cannot fit at 160dp with 200% text: $prefixNodes $suffixNodes", prefixNodes.size + suffixNodes.size <= 1)
        compose.onNodeWithTag(FIELD_INPUT_TAG, useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertTrue("the narrow field takes focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        selection(TextRange(6))
        compose.onNode(editable, useUnmergedTree = true).performTextInput("0")
        compose.waitForIdle()
        assertEquals("₹1,2500", text)
    }

    @Test
    fun readOnlyKeepsItsErrorBorderAndRaisedGround() {
        var error by mutableStateOf<String?>("Required")
        var raised = Color.Unspecified
        var danger = Color.Unspecified
        setField {
            val c = Weave.colors
            raised = c.surfaceRaised
            danger = c.danger
            WeaveTextField("INV-2048", {}, label = "Invoice", readOnly = true, error = error)
        }
        compose.waitForIdle()
        fun edgeColor(): Color {
            val pixels = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
            return pixels[0, pixels.height / 2]
        }
        fun near(a: Color, b: Color): Boolean =
            kotlin.math.abs(a.red - b.red) < 0.03f && kotlin.math.abs(a.green - b.green) < 0.03f && kotlin.math.abs(a.blue - b.blue) < 0.03f
        assertTrue("read-only keeps its error border", near(edgeColor(), danger))
        assertTrue("read-only shows its error line", compose.onAllNodesWithText("Required", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        error = null
        compose.waitForIdle()
        assertTrue("read-only at rest has the raised ground and no border", near(edgeColor(), raised))
        compose.assertWeaveA11y()
    }

    @Test
    fun multilinePutsControlsOnTheFirstLineAndScrollsPastMaxLines() {
        var text by mutableStateOf("one\ntwo\nthree\nfour")
        setField {
            WeaveTextField(
                text,
                { text = it },
                label = "Notes",
                singleLine = false,
                minLines = 2,
                maxLines = 4,
                leadingIcon = Weave.icons.edit,
                suffix = "kg",
                clearable = true,
                trailing = {
                    WeaveIconButton(Weave.icons.more, "More", {}, ground = false)
                },
            )
        }
        compose.waitForIdle()
        val box = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        val clear = compose.onNodeWithContentDescription("Clear Notes", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("clear sits on the first line near the top", clear.top.value - box.top.value < 24f)
        val height4 = box.height.value
        text = (1..12).joinToString("\n") { "Line $it" }
        compose.waitForIdle()
        val height12 = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot().height.value
        assertEquals("past maxLines the field scrolls instead of growing", height4, height12, 1f)
    }

    @Test
    fun rightToLeftMirrorsPrefixIconAndClear() {
        var text by mutableStateOf("abc")
        setField {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveTextField(
                    text,
                    { text = it },
                    label = "Name",
                    leadingIcon = Weave.icons.edit,
                    prefix = "₹",
                    suffix = "kg",
                    clearable = true,
                )
            }
        }
        compose.waitForIdle()
        val box = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        val icon = compose.onNodeWithTag(LEADING_ICON_TAG, useUnmergedTree = true).getBoundsInRoot()
        val prefix = compose.onNodeWithText("₹", useUnmergedTree = true).getBoundsInRoot()
        val suffix = compose.onNodeWithText("kg", useUnmergedTree = true).getBoundsInRoot()
        val clear = compose.onNodeWithContentDescription("Clear Name", useUnmergedTree = true).getBoundsInRoot()
        val middle = (box.left.value + box.right.value) / 2f
        val input = compose.onNodeWithTag(FIELD_INPUT_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the leading icon is on the right", icon.left.value > middle)
        assertTrue("the prefix is right of the input and left of the icon", prefix.left.value >= input.right.value - 1f && prefix.right.value <= icon.left.value + 1f)
        assertTrue("the suffix is left of the input", suffix.right.value <= input.left.value + 1f)
        assertTrue("the clear button is left of the suffix", clear.right.value <= suffix.left.value + 1f && clear.left.value < middle)
    }

    @Test
    fun aVeryLongValueStaysOnOneScrollableLine() {
        setField {
            WeaveTextField(
                "98765 43210 ".repeat(20),
                {},
                Modifier.width(240.dp),
                label = "Notes",
            )
        }
        compose.waitForIdle()
        val box = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the field does not grow sideways", 240f, box.width.value, 1f)
        assertTrue("the field stays one line tall: ${box.height}", box.height.value < 60f)
        compose.onNodeWithTag(FIELD_INPUT_TAG, useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertTrue("the long value can still be focused", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
    }

    @Test
    fun reversingHelperAndErrorMidFadeSettlesCleanly() {
        var error by mutableStateOf<String?>(null)
        setField(reduceMotion = false) {
            Column {
                WeaveTextField("abc", {}, helper = "Same length", error = error)
                WeaveText("Form below", Modifier.testTag("below"))
            }
        }
        compose.waitForIdle()
        val before = compose.onNodeWithTag("below").getBoundsInRoot().top.value
        compose.mainClock.autoAdvance = false
        error = "Also same length"
        var errorAppeared = false
        repeat(12) {
            if (!errorAppeared) {
                compose.mainClock.advanceTimeByFrame()
                errorAppeared = compose.onAllNodesWithText("Also same length", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
        }
        assertTrue("the error appears before the reversal", errorAppeared)
        error = null
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        val after = compose.onNodeWithTag("below").getBoundsInRoot().top.value
        assertEquals("the form returns to its place after an interrupted swap", before, after, 1f)
        assertTrue("the helper is back", compose.onAllNodesWithText("Same length", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        assertTrue("the error is gone", compose.onAllNodesWithText("Also same length", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun helperAndErrorSwapWithoutMovingTheFormBelow() {
        var error by mutableStateOf<String?>(null)
        setField(reduceMotion = false) {
            Column {
                WeaveTextField("abc", {}, helper = "Same length", error = error)
                WeaveText("Form below", Modifier.testTag("below"))
            }
        }
        compose.waitForIdle()
        val before = compose.onNodeWithTag("below").getBoundsInRoot().top.value
        error = "Also same length"
        compose.mainClock.autoAdvance = false
        var minTop = before
        var maxTop = before
        var sawBoth = false
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val oldHelper = compose.onAllNodesWithText("Same length", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            val newError = compose.onAllNodesWithText("Also same length", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            if (oldHelper && newError) sawBoth = true
            val top = compose.onNodeWithTag("below").getBoundsInRoot().top.value
            minTop = minOf(minTop, top)
            maxTop = maxOf(maxTop, top)
        }
        assertTrue("helper and error overlap in the fade-through", sawBoth)
        assertEquals("the form below does not jump when both lines are one line", before, minTop, 1f)
        assertEquals(before, maxTop, 1f)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun noEmptyLineWithoutHelperErrorOrCounter() {
        setField { WeaveTextField("abc", {}, Modifier.testTag("field")) }
        compose.waitForIdle()
        val outer = compose.onNodeWithTag("field").getBoundsInRoot()
        val box = compose.onNodeWithTag(FIELD_BOX_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("nothing extra below the field", box.bottom.value, outer.bottom.value, 1f)
        assertEquals("nothing extra above the field either", box.top.value, outer.top.value, 1f)
    }

    @Test
    fun longHelperWrapsAndNeverRunsUnderTheCounter() {
        setField {
            WeaveTextField(
                "98765 43210",
                {},
                Modifier.width(240.dp),
                label = "Mobile number",
                helper = "We send delivery updates and the receipt to this number. It stays private.",
                maxLength = 80,
            )
        }
        compose.waitForIdle()
        val helper = compose.onNodeWithText("We send delivery updates", substring = true, useUnmergedTree = true).getBoundsInRoot()
        val counter = compose.onNodeWithText("11/80", substring = true, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the helper wraps", helper.height.value > 20f)
        assertTrue("the helper stops before the counter", helper.right.value <= counter.left.value + 1f)
    }

    @Test
    fun withReduceMotionTheClearButtonSnapsToItsFullWidth() {
        var text by mutableStateOf("")
        setField(reduceMotion = true) {
            WeaveTextField(text, { text = it }, label = "Name", clearable = true, maxLength = 3, helper = "Hint")
        }
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performClick()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("a")
        Snapshot.sendApplyNotifications()
        val widths = mutableListOf<Float>()
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            widths += compose.onNodeWithTag(CLEAR_SLOT_TAG, useUnmergedTree = true).getBoundsInRoot().width.value
        }
        // One frame applies the typed state; from then on the width is already the end state with no in-between.
        val settled = widths.drop(1)
        assertEquals("the end state is the full width: $widths", 48f, settled.last(), 1f)
        assertTrue("every frame after the state change is at full width: $widths", settled.all { kotlin.math.abs(it - settled.last()) < 0.01f })
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun fields() = compose.weaveSnapshot("WeaveTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short")
            WeaveTextField("1250", {}, label = "Amount", prefix = "₹", helper = "In rupees")
            WeaveTextField("72", {}, label = "Weight", trailing = { WeaveText("kg") })
        }
    }

    @Test
    fun states() = compose.weaveStateSnapshot("WeaveTextField", "states") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters")
            WeaveTextField("Locked value", {}, label = "Disabled", enabled = false)
            WeaveTextField("INV-2048", {}, label = "Invoice number", readOnly = true)
        }
    }

    @Test
    fun affordances() = compose.weaveStateSnapshot("WeaveTextField", "affordances") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("₹1,250", {}, label = "Amount paid", success = true)
            WeaveTextField(
                "milk",
                {},
                label = "Search terms",
                leadingIcon = Weave.icons.search,
                prefix = "#",
                suffix = "kg",
                clearable = true,
            )
            WeaveTextField("98765 43210", {}, label = "Mobile number", mono = true, leadingIcon = Weave.icons.phone)
        }
    }

    @Test
    fun counter() = compose.weaveStateSnapshot("WeaveTextField", "counter") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField(
                "Water the plants",
                {},
                label = "Notes",
                helper = "Shown on the task card",
                maxLength = 80,
            )
            WeaveTextField("98765 43210", {}, label = "Mobile number", maxLength = 11)
            WeaveTextField("abcdefgh", {}, label = "Short code", maxLength = 5)
        }
    }

    @Test
    fun multiline() = compose.weaveStateSnapshot("WeaveTextField", "multiline") {
        WeaveTextField(
            "Bring the blue folder and the signed form to the office on Monday.",
            {},
            label = "Notes",
            placeholder = "Add delivery instructions",
            singleLine = false,
            minLines = 3,
            maxLines = 4,
            maxLength = 80,
            helper = "Scrolls after four lines",
        )
    }

    @Test
    fun longLabelAndHelper() = compose.weaveStateSnapshot("WeaveTextField", "long") {
        WeaveTextField(
            "98765 43210",
            {},
            label = "Recipient mobile number for delivery updates",
            placeholder = "10-digit mobile number",
            helper = "We send delivery updates and the receipt to this number. It stays private.",
            maxLength = 80,
            suffix = "kg",
        )
    }

    /** The keyboard's focus on the field, in keyboard mode, in every theme and mode. */
    @Test
    fun focus() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        var seen by mutableStateOf(InputMode.Touch)
        val requester = FocusRequester()
        compose.setContent {
            val inputMode = LocalInputModeManager.current
            val now = inputMode.inputMode
            LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
            androidx.compose.runtime.SideEffect { seen = now }
            // Without this the cursor shows or not by how many themes came before.
            CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
                WeaveTheme(theme, mode = mode, reduceMotion = true) {
                    Box(Modifier.testTag(FIELD_SNAPSHOT_TAG).background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveTextField("Water the plants", {}, Modifier.focusRequester(requester), label = "Title")
                    }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            compose.runOnIdle { requester.requestFocus() }
            compose.waitForIdle()
            assertEquals("keyboard input mode", InputMode.Keyboard, seen)
            assertTrue("the field is focused", compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true)
            compose.onNodeWithTag(FIELD_SNAPSHOT_TAG).captureRoboImage(
                "src/test/snapshots/WeaveTextField/focus_${t.name}_${m.key}_keyboard.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

}

/** The tag of the box whose focus picture is captured. */
private const val FIELD_SNAPSHOT_TAG = "weave-field-snapshot"
