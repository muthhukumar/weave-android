package com.muthukumar.weave.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

internal class RecordingHaptics : HapticFeedback {
    val played = mutableListOf<HapticFeedbackType>()

    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        played += hapticFeedbackType
    }

    fun clear() = played.clear()
}

internal fun imageDiff(a: ImageBitmap, b: ImageBitmap): Int {
    val pa = a.toPixelMap()
    val pb = b.toPixelMap()
    if (pa.width != pb.width || pa.height != pb.height) return Int.MAX_VALUE
    var changed = 0
    for (y in 0 until pa.height) for (x in 0 until pa.width) {
        val ca = pa[x, y]
        val cb = pb[x, y]
        if (kotlin.math.abs(ca.red - cb.red) > 0.02f ||
            kotlin.math.abs(ca.green - cb.green) > 0.02f ||
            kotlin.math.abs(ca.blue - cb.blue) > 0.02f
        ) changed++
    }
    return changed
}

internal fun leftMostContent(image: ImageBitmap): Int {
    val p = image.toPixelMap()
    val bg = p[0, 0]
    for (x in 0 until p.width) for (y in 0 until p.height) {
        val c = p[x, y]
        if (kotlin.math.abs(c.red - bg.red) > 0.015f ||
            kotlin.math.abs(c.green - bg.green) > 0.015f ||
            kotlin.math.abs(c.blue - bg.blue) > 0.015f
        ) return x
    }
    return -1
}

private fun near(a: Color, b: Color): Boolean =
    kotlin.math.abs(a.red - b.red) < 0.05f &&
        kotlin.math.abs(a.green - b.green) < 0.05f &&
        kotlin.math.abs(a.blue - b.blue) < 0.05f

/** The code field: its cells, input cleaning, completion, focus, error motion and screen-reader picture. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeFieldTest {
    @get:Rule val compose = createComposeRule()

    private val haptics = RecordingHaptics()
    private var view: View? = null

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun show(reduceMotion: Boolean = true, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = reduceMotion) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        view = LocalView.current
                        content()
                    }
                }
            }
        }
    }

    private fun fieldNode() = compose.onNode(editable, useUnmergedTree = true).fetchSemanticsNode()

    private fun fieldConfig() = fieldNode().config

    private fun nodeInfo(): AccessibilityNodeInfo {
        val node = fieldNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the field node is not in the tree" }
    }

    private fun focusedField() = compose.onNode(editable, useUnmergedTree = true).requestFocus()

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

    private fun type(text: String) {
        compose.onNode(editable, useUnmergedTree = true).performTextInput(text)
        compose.waitForIdle()
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun codeField() = compose.weaveSnapshot("WeaveCodeField", weaveVariants(TestThemes.all)) {
        WeaveCodeField("", {})
    }

    @Test
    fun codeFieldPartly() = compose.weaveSnapshot("WeaveCodeField_partly", weaveVariants(TestThemes.all)) {
        WeaveCodeField("12", {})
    }

    @Test
    fun codeFieldFull() = compose.weaveSnapshot("WeaveCodeField_full", weaveVariants(TestThemes.all)) {
        WeaveCodeField("123456", {})
    }

    @Test
    fun codeFieldSecure() = compose.weaveSnapshot("WeaveCodeField_secure", weaveVariants(TestThemes.all)) {
        WeaveCodeField("12", {}, secure = true, label = "Secure code")
    }

    @Test
    fun codeFieldError() = compose.weaveSnapshot("WeaveCodeField_error", weaveVariants(TestThemes.all)) {
        WeaveCodeField("123", {}, error = "That code is incorrect. Check the message and try again.")
    }

    @Test
    fun codeFieldDisabled() = compose.weaveSnapshot("WeaveCodeField_disabled", weaveVariants(TestThemes.all)) {
        WeaveCodeField("123", {}, enabled = false)
    }

    @Test
    fun codeFieldFocus() = compose.weaveKeyboardFocusSnapshot("WeaveCodeField_focus", CODE_FIELD_TAG, TestThemes.all) {
        WeaveCodeField("12", {})
    }

    @Test
    fun codeFieldNarrow() = compose.weaveSnapshot("WeaveCodeField_narrow", weaveVariants(TestThemes.all)) {
        Box(Modifier.width(320.dp)) {
            WeaveCodeField("12345678", {}, length = 8)
        }
    }

    @Test
    fun truthfullyOneFieldWithStateHiddenCellsAndHiddenMessage() {
        show {
            WeaveCodeField("12", {}, label = "Verification code", error = "Wrong code")
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertEquals("12", info.text.toString())
        assertEquals("Verification code, 2 of 6 entered", info.hintText.toString())
        assertEquals("Wrong code", info.error.toString())
        assertNull("the value is the node's text, not a description", info.contentDescription)
        assertEquals("2 of 6 entered", fieldConfig().getOrNull(SemanticsProperties.StateDescription))
        val probe = compose.weaveProbe()
        val rowLine = probe.lines().single { it.contains("tag=$CODE_ROW_TAG") }
        assertTrue("the cells are not offered to TalkBack: $rowLine", rowLine.contains("NOT OFFERED"))
        val messageLine = probe.lines().single { it.contains("\"Wrong code\"") }
        // As in WeaveTextField: a hidden node's live region is silent, so the message is offered.
        assertFalse("the arriving message can be announced: $messageLine", messageLine.contains("NOT OFFERED"))
        val message = compose.onNodeWithText("Wrong code", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(
            androidx.compose.ui.semantics.LiveRegionMode.Polite,
            message.config.getOrNull(SemanticsProperties.LiveRegion),
        )
        assertEquals("one editable field", 1, compose.onAllNodes(editable, useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun secureFieldIsAPasswordAndNoDigitIsInTheSemanticsText() {
        show {
            WeaveCodeField("123456", {}, secure = true, label = "Secure code")
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertTrue("Android is told the field is a password", info.isPassword)
        assertEquals("Android reads the masked text, not the digits", "\u2022\u2022\u2022\u2022\u2022\u2022", info.text.toString())
        assertEquals("the field's editable semantics are masked", "\u2022\u2022\u2022\u2022\u2022\u2022", fieldConfig()[SemanticsProperties.EditableText].text)
        val valueText = listOfNotNull(
            info.text?.toString(),
            info.contentDescription?.toString(),
            fieldConfig().getOrNull(SemanticsProperties.EditableText)?.text,
            fieldConfig().getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
            fieldConfig().getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
        ).joinToString("|")
        for (digit in '0'..'9') assertFalse("no digit '$digit' in the typed semantics: $valueText", valueText.contains(digit))
        val probe = compose.weaveProbe()
        assertFalse("the probe shows no code digit: $probe", probe.contains("123456"))
        assertTrue("the cells are dots in the picture", compose.onAllNodesWithText("\u2022", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
    }

    @Test
    fun numericInputKeepsDigitsAndFoldsIndianDigits() {
        var code by mutableStateOf("")
        val calls = mutableListOf<String>()
        show {
            WeaveCodeField(code, { calls += it; code = it }, length = 6)
        }
        focusedField()
        compose.waitForIdle()
        commit("98765 43210")
        assertEquals("a number field keeps only the digits and cuts at length", "987654", code)
        assertTrue("only clean digits reached the app: $calls", calls.all { it.all(Char::isDigit) && it.length <= 6 })
        code = ""
        compose.waitForIdle()
        commit("१२३ ௧௨௩")
        assertEquals("Indian digits become 0 to 9 and spaces drop", "123123", code)
        code = ""
        compose.waitForIdle()
        commit("12-34₹5x")
        assertEquals("dashes, rupees and letters drop on a number keyboard", "12345", code)
    }

    @Test
    fun textKeyboardKeepsLettersAsTyped() {
        var letters by mutableStateOf("")
        show {
            WeaveCodeField(letters, { letters = it }, length = 4, keyboardType = KeyboardType.Text)
        }
        focusedField()
        compose.waitForIdle()
        commit("AB 12")
        assertEquals("a text keyboard keeps letters and spaces, cut at length", "AB 1", letters)
    }

    @Test
    fun appValueIsCleanedAndClampedAndNeverCallsBack() {
        var calls = 0
        show {
            WeaveCodeField("12 34-56-78", { calls++ }, length = 6)
        }
        compose.waitForIdle()
        assertEquals("nothing was called back for the app's value", 0, calls)
        assertEquals("123456", fieldConfig()[SemanticsProperties.EditableText].text)
        for (i in 0 until 6) {
            val digit = compose.onNodeWithTag("$CODE_DIGIT_TAG-$i", useUnmergedTree = true).fetchSemanticsNode()
            assertTrue("cell $i shows a digit", digit.config.contains(SemanticsProperties.Text))
        }
        assertEquals("no seventh digit is drawn", 0, compose.onAllNodesWithText("7", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun textKeyboardAppValueLongerThanLengthIsCutWithoutCallingBack() {
        var calls = 0
        show {
            WeaveCodeField("ABCDEFGH", { calls++ }, length = 4, keyboardType = KeyboardType.Text)
        }
        compose.waitForIdle()
        assertEquals("ABCD", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(0, calls)
    }

    @Test
    fun onCompleteFiresOnlyWhenTheUserMakesTheCodeFullAgain() {
        var code by mutableStateOf("123456")
        var completed = mutableListOf<String>()
        var callbacks = 0
        var generation by mutableStateOf(0)
        show {
            key(generation) {
                WeaveCodeField(code, { code = it; callbacks++ }, length = 6, onComplete = { completed += it })
            }
        }
        compose.waitForIdle()
        assertTrue("a value full at the start never completes", completed.isEmpty())
        generation++
        compose.waitForIdle()
        assertTrue("a new composition never completes", completed.isEmpty())
        code = "12345"
        compose.waitForIdle()
        assertTrue("a value the app sets never completes", completed.isEmpty())
        focusedField()
        compose.waitForIdle()
        type("6")
        assertEquals("typing the missing digit completes once", listOf("123456"), completed)
        type("7")
        assertEquals("typing past full does nothing", listOf("123456"), completed)
        code = "12345"
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        code = "123456"
        compose.waitForIdle()
        assertEquals("the app setting a full value never completes", listOf("123456"), completed)
        code = ""
        compose.waitForIdle()
        type("123456")
        assertEquals("typing a full code again completes again", listOf("123456", "123456"), completed)
        callbacks = 0
        code = "1234"
        compose.waitForIdle()
        type("56")
        assertEquals("a paste filling the rest completes", listOf("123456", "123456", "123456"), completed)
        assertTrue(callbacks > 0)
    }

    @Test
    fun tappingAnywhereFocusesOpensTheKeyboardAndKeepsTheCursorAtTheEnd() {
        var code by mutableStateOf("12")
        show {
            WeaveCodeField(code, { code = it }, length = 6, modifier = Modifier.testTag("field"))
        }
        compose.waitForIdle()
        assertTrue("no keyboard before a tap", compose.runOnUiThread { view?.onCreateInputConnection(EditorInfo()) } == null)
        val node = compose.onNodeWithTag("field", useUnmergedTree = true)
        // A tap on the last cell, far from the hidden text field's own start.
        node.performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.9f, height / 2f)) }
        compose.waitForIdle()
        assertTrue("the field took focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertNotNull("the keyboard opened", compose.runOnUiThread { view?.onCreateInputConnection(EditorInfo()) })
        assertEquals("the cursor is at the end", TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("1", code)
        // Tap between the two cells while already focused: the cursor still stays at the end.
        node.performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.25f, height / 2f)) }
        compose.waitForIdle()
        assertTrue("still focused", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertNotNull("the keyboard is asked again", compose.runOnUiThread { view?.onCreateInputConnection(EditorInfo()) })
        assertEquals("the cursor still sits at the end", TextRange(1), fieldConfig()[SemanticsProperties.TextSelectionRange])
        type("3")
        assertEquals("13", code)
        assertEquals(TextRange(2), fieldConfig()[SemanticsProperties.TextSelectionRange])
        compose.runOnUiThread {
            val focus = view?.findFocus()
            focus?.clearFocus()
        }
        compose.waitForIdle()
    }

    @Test
    fun deletingWorksFromTheImeAndFromAHardwareKeyboard() {
        var code by mutableStateOf("123456")
        show { WeaveCodeField(code, { code = it }, length = 6) }
        focusedField()
        compose.waitForIdle()
        val c = connection()
        compose.runOnUiThread { c.deleteSurroundingText(1, 0) }
        compose.waitForIdle()
        assertEquals("the IME deletes the last digit", "12345", code)
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("hardware backspace deletes the last digit", "1234", code)
        assertEquals("the shown cells follow", "1234", fieldConfig()[SemanticsProperties.EditableText].text)
    }

    @Test
    fun errorShakesOnceWithRejectHapticsButNotAtStartRecomposeOrRecreate() {
        var error by mutableStateOf<String?>(null)
        var generation by mutableStateOf(0)
        var recompositions by mutableStateOf(0)
        show(reduceMotion = true) {
            val unused = recompositions
            key(generation) {
                WeaveCodeField("123", {}, length = 6, error = error, label = "Code $unused")
            }
        }
        compose.waitForIdle()
        assertEquals("no haptic at the start", emptyList<HapticFeedbackType>(), haptics.played)
        error = "That code is wrong"
        compose.waitForIdle()
        assertEquals("one reject when the error arrives", listOf(HapticFeedbackType.Reject), haptics.played)
        recompositions++
        compose.waitForIdle()
        assertEquals("recomposing does not repeat it", 1, haptics.played.size)
        haptics.clear()
        generation++
        compose.waitForIdle()
        assertEquals("a new composition with the same error does not repeat it", emptyList<HapticFeedbackType>(), haptics.played)
        error = "Still wrong"
        compose.waitForIdle()
        assertEquals("a different error text is a new arrival", listOf(HapticFeedbackType.Reject), haptics.played)
        error = null
        compose.waitForIdle()
        assertEquals("clearing is silent", 1, haptics.played.size)
        error = "Still wrong"
        compose.waitForIdle()
        assertEquals("the same wrong text after clearing arrives again", 2, haptics.played.size)
        compose.assertWeaveA11y()
    }

    @Test
    fun errorShakesTheDrawingOnlyAndNeverTheLayout() {
        var error by mutableStateOf<String?>(null)
        show(reduceMotion = false) {
            Box(
                Modifier
                    .testTag("wrap")
                    .background(Weave.colors.background)
                    .padding(Weave.space.space3),
            ) {
                WeaveCodeField("123", {}, length = 6, error = error, modifier = Modifier.testTag("field"))
            }
        }
        compose.waitForIdle()
        val restRow = compose.onNodeWithTag(CODE_ROW_TAG, useUnmergedTree = true).fetchSemanticsNode().size
        val restCell = compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true).fetchSemanticsNode().size
        val restWrapWidth = compose.onNodeWithTag("wrap", useUnmergedTree = true).fetchSemanticsNode().size.width
        compose.mainClock.autoAdvance = false
        error = "Wrong code"
        val edges = compose.weaveFrames(50) {
            leftMostContent(compose.onNodeWithTag("wrap").captureToImage())
        }
        assertTrue("the row moved through several places: $edges", edges.distinct().size > 4)
        assertEquals("it came to rest at its place: ${edges.takeLast(4)}", 1, edges.takeLast(4).distinct().size)
        assertEquals("the layout of the row never changed", restRow, compose.onNodeWithTag(CODE_ROW_TAG, useUnmergedTree = true).fetchSemanticsNode().size)
        assertEquals("a cell never changed shape", restCell, compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true).fetchSemanticsNode().size)
        assertEquals("the wrapper never changed width", restWrapWidth, compose.onNodeWithTag("wrap", useUnmergedTree = true).fetchSemanticsNode().size.width)
        assertEquals("one reject haptic", listOf(HapticFeedbackType.Reject), haptics.played)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun errorMessageOpensAndClosesWithMotionKeepingItsWordsWhileClosing() {
        var error by mutableStateOf<String?>(null)
        show(reduceMotion = false) {
            WeaveCodeField("123", {}, error = error, modifier = Modifier.width(240.dp).testTag("field"))
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        error = "That code is wrong"
        val opening = compose.weaveFrames(50) {
            compose.onNodeWithTag("field", useUnmergedTree = true).fetchSemanticsNode().size.height
        }
        assertTrue("the message opens through more than four heights: $opening", opening.distinct().size > 4)
        assertTrue("the message ends open", opening.last() > opening.first())
        error = null
        val closing = compose.weaveFrames(50) {
            val hasWords = compose.onAllNodesWithText("That code is wrong", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            val h = compose.onNodeWithTag("field", useUnmergedTree = true).fetchSemanticsNode().size.height
            if (hasWords) h else -h
        }
        val shrinking = closing.filter { it > 0 }
        assertTrue("the height shrinks through several values: $closing", shrinking.distinct().size > 4)
        assertTrue("the words stay while closing", closing.count { it > 0 } >= 3)
        assertTrue("the message is gone at the end", closing.last() < 0)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithText("That code is wrong", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun reduceMotionErrorReachesItsEndInOneFrameWithoutTravel() {
        var error by mutableStateOf<String?>(null)
        show(reduceMotion = true) {
            Box(
                Modifier
                    .testTag("wrap")
                    .background(Weave.colors.background)
                    .padding(Weave.space.space3),
            ) {
                WeaveCodeField("123", {}, error = error, modifier = Modifier.width(240.dp).testTag("field"))
            }
        }
        compose.waitForIdle()
        val baseHeight = bounds("field").height
        compose.mainClock.autoAdvance = false
        error = "Wrong code"
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val probe = compose.weaveProbe()
        assertTrue("the message is in place in the first frame", probe.contains("\"Wrong code\""))
        assertTrue("the field includes the message at once", bounds("field").height > baseHeight)
        val edges = compose.weaveFrames(6) { leftMostContent(compose.onNodeWithTag("wrap").captureToImage()) }
        assertEquals("the row never travels sideways under reduce motion: $edges", 1, edges.distinct().size)
        assertEquals("the haptic still plays", listOf(HapticFeedbackType.Reject), haptics.played)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun lateCallerAnswersAfter200MsWithoutBounceOrLosingQuickDigits() {
        var text by mutableStateOf("")
        val answers = mutableListOf<String>()
        show(reduceMotion = true) {
            val scope = rememberCoroutineScope()
            WeaveCodeField(
                text,
                { next ->
                    answers += next
                    scope.launch {
                        delay(200)
                        text = next.uppercase()
                    }
                },
                length = 6,
                keyboardType = KeyboardType.Text,
            )
        }
        focusedField()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performTextInput("a")
        compose.onNode(editable, useUnmergedTree = true).performTextInput("b")
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the typed letters show at once", "ab", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.mainClock.advanceTimeBy(120)
        assertEquals("within the caller's answer time the field keeps them", "ab", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.mainClock.advanceTimeBy(120)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the first late answer arrives: $answers", "AB", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals("AB", text)
        compose.mainClock.advanceTimeBy(120)
        assertEquals("a stale later answer does not bring a bounce", "AB", fieldConfig()[SemanticsProperties.EditableText].text)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun refusedCallerNeverAnsweringRevertsOnceAndDoesNotHang() {
        var calls = 0
        show(reduceMotion = true) {
            WeaveCodeField("", { calls++ }, length = 6)
        }
        focusedField()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNode(editable, useUnmergedTree = true).performTextInput("1")
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the typed digit shows at once", "1", fieldConfig()[SemanticsProperties.EditableText].text)
        assertEquals(1, calls)
        compose.mainClock.advanceTimeBy(Weave.timing.searchDebounce + 50)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a caller that never answers goes back to its value", "", fieldConfig()[SemanticsProperties.EditableText].text)
        val frames = compose.weaveFrames(10) { fieldConfig()[SemanticsProperties.EditableText].text }
        assertEquals("and stays settled", listOf(""), frames.distinct())
        assertEquals("called once for the attempt", 1, calls)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun cellsShrinkOnNarrowWidthsKeepingDigitsWhole() {
        var density = 1f
        show(reduceMotion = true) {
            val d = LocalDensity.current
            density = d.density
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                Box(Modifier.width(320.dp)) {
                    WeaveCodeField("12345678", {}, length = 8, modifier = Modifier.testTag("narrow"))
                }
            }
        }
        compose.waitForIdle()
        val narrowBounds = bounds("narrow")
        assertTrue("the narrow field fits 320dp: ${narrowBounds.width / density}", narrowBounds.width <= 320f * density + 1f)
        var previousRight = narrowBounds.left
        for (i in 0 until 8) {
            val cell = bounds("$CODE_CELL_TAG-$i")
            val digit = bounds("$CODE_DIGIT_TAG-$i")
            val cellWidthDp = cell.width / density
            assertTrue("cell $i shrinks below 48dp on 320dp: $cellWidthDp", cellWidthDp < 48f && cellWidthDp > 20f)
            assertEquals("cells are square", cell.width, cell.height, 1f)
            assertEquals("cells follow each other at the same top", narrowBounds.top, cell.top, 1f)
            assertTrue("cell $i starts after the previous one", cell.left >= previousRight - 1f)
            previousRight = cell.right
            assertTrue("digit $i is whole inside its cell", digit.left >= cell.left - 1f && digit.right <= cell.right + 1f && digit.top >= cell.top - 1f && digit.bottom <= cell.bottom + 1f)
        }
    }

    @Test
    fun wideWindowKeeps48dpCellsUnstretched() {
        var density = 1f
        show(reduceMotion = true) {
            val d = LocalDensity.current
            density = d.density
            CompositionLocalProvider(LocalDensity provides Density(d.density, 1f)) {
                WeaveCodeField("1234", {}, length = 4, modifier = Modifier.width(360.dp).testTag("wide"))
            }
        }
        compose.waitForIdle()
        val wideCell = bounds("$CODE_CELL_TAG-0")
        assertEquals("a wide window keeps a 48dp square cell", 48f * density, wideCell.width, 1f)
        assertEquals(48f * density, wideCell.height, 1f)
        val wideRight = bounds("$CODE_CELL_TAG-3").right
        assertTrue("four 48dp cells are not stretched across the container: ${(wideRight - bounds("$CODE_CELL_TAG-0").left) / density}dp", (wideRight - bounds("$CODE_CELL_TAG-0").left) / density < 210f)
    }

    @Test
    fun cellsStayLeftToRightInARightToLeftLayout() {
        show(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveCodeField("123456", {}, length = 6, modifier = Modifier.width(320.dp))
            }
        }
        compose.waitForIdle()
        var left = -1f
        for (i in 0 until 6) {
            val cell = bounds("$CODE_CELL_TAG-$i")
            assertTrue("cell $i is to the right of cell ${i - 1}: ${cell.left} <= $left", cell.left > left)
            left = cell.left
        }
        val one = compose.onNodeWithText("1", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val six = compose.onNodeWithText("6", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("digit 1 is left of digit 6 in RTL too", one.left < six.left)
    }

    @Test
    fun disabledBlocksFocusAndInputAndIsDisabledForAndroid() {
        var calls = 0
        var border = Color.Unspecified
        show {
            border = Weave.colors.border
            WeaveCodeField("123", { calls++ }, enabled = false, error = "Wrong code")
        }
        compose.waitForIdle()
        val info = nodeInfo()
        assertFalse("Android sees the field as disabled", info.isEnabled)
        assertTrue(fieldConfig().contains(SemanticsProperties.Disabled))
        assertFalse(fieldConfig().contains(SemanticsActions.SetText))
        assertFalse("not focusable", fieldConfig().contains(SemanticsActions.RequestFocus))
        compose.onNode(editable, useUnmergedTree = true).performTouchInput { click(center) }
        compose.waitForIdle()
        assertFalse("tap does not focus", fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        assertEquals(0, calls)
        val cell = bounds("$CODE_CELL_TAG-0")
        val pixels = compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true).captureToImage().toPixelMap()
        val edge = pixels[0, pixels.height / 2]
        assertTrue("disabled border wins over error: $edge vs $border", near(edge, border))
        assertTrue(cell.width > 0f)
        compose.assertWeaveA11y()
    }

    @Test
    fun focusedActiveCellShowsTheTwoDpFocusRingAndAFullFieldShowsItOnTheLastCell() {
        var code by mutableStateOf("123456")
        var focusRing = Color.Unspecified
        var border = Color.Unspecified
        show(reduceMotion = true) {
            focusRing = Weave.colors.focusRing
            border = Weave.colors.border
            WeaveCodeField(code, { code = it }, length = 6)
        }
        compose.waitForIdle()
        focusedField()
        compose.waitForIdle()
        assertTrue(fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
        fun edge(tag: String): Color {
            val p = compose.onNodeWithTag(tag, useUnmergedTree = true).captureToImage().toPixelMap()
            return p[0, p.height / 2]
        }
        assertTrue("the last cell has the focus ring on a full field: ${edge("$CODE_CELL_TAG-5")} vs $focusRing", near(edge("$CODE_CELL_TAG-5"), focusRing))
        assertTrue("the first cell rests at the border: ${edge("$CODE_CELL_TAG-0")} vs $border", near(edge("$CODE_CELL_TAG-0"), border))
        code = "12"
        compose.waitForIdle()
        assertTrue("the next empty cell takes the ring: ${edge("$CODE_CELL_TAG-2")} vs $focusRing", near(edge("$CODE_CELL_TAG-2"), focusRing))
        assertTrue("the filled first cell is at rest", near(edge("$CODE_CELL_TAG-0"), border))
    }

    @Test
    fun theNextDigitClearsTheErrorMessageUntilTheAppReportsItAgain() {
        var code by mutableStateOf("12")
        var error by mutableStateOf<String?>("Wrong code")
        var danger = Color.Unspecified
        show(reduceMotion = true) {
            danger = Weave.colors.danger
            WeaveCodeField(code, { code = it }, length = 6, error = error)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Wrong code").assertExists()
        assertNotNull(fieldConfig().getOrNull(SemanticsProperties.Error))
        focusedField()
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performTextInput("3")
        compose.waitForIdle()
        assertEquals("123", code)
        assertEquals("the prop still carries the old error", "Wrong code", error)
        assertTrue("the message is cleared by the next digit", compose.onAllNodesWithText("Wrong code").fetchSemanticsNodes().isEmpty())
        assertNull("and the field no longer reports it", fieldConfig().getOrNull(SemanticsProperties.Error))
        val edge = compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true).captureToImage().toPixelMap().let { it[0, it.height / 2] }
        assertFalse("the danger border is gone: " + edge, near(edge, danger))
        error = null
        compose.waitForIdle()
        error = "Wrong code"
        compose.waitForIdle()
        compose.onNodeWithText("Wrong code").assertExists()
        assertNotNull("a new report arrives again", fieldConfig().getOrNull(SemanticsProperties.Error))
    }

    @Test
    fun keepingTheSameErrorShowsItAgainWhenTheCodeIsFullAgain() {
        var code by mutableStateOf("123456")
        val error = "Wrong code"
        show(reduceMotion = true) {
            WeaveCodeField(code, { code = it }, length = 6, error = error)
        }
        compose.waitForIdle()
        compose.onNodeWithText(error).assertExists()
        haptics.clear()
        focusedField()
        compose.waitForIdle()
        compose.onNode(editable, useUnmergedTree = true).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("12345", code)
        assertTrue("editing an incomplete code dismisses the old message", compose.onAllNodesWithText(error).fetchSemanticsNodes().isEmpty())
        assertNull("and the field no longer reports the error", fieldConfig().getOrNull(SemanticsProperties.Error))
        type("6")
        assertEquals("123456", code)
        compose.onNodeWithText(error).assertExists()
        assertNotNull("the same message is back on the full code", fieldConfig().getOrNull(SemanticsProperties.Error))
        assertEquals("the message announces itself with one reject again", listOf(HapticFeedbackType.Reject), haptics.played)
        compose.assertWeaveA11y()
    }

    @Test
    fun theVeryFirstDrawnFrameOfANewDigitStartsSmallAndFaded() {
        var code by mutableStateOf("")
        var captureFirstFrame = false
        var firstFrame: Pair<Int, Float>? = null
        var cell = androidx.compose.ui.geometry.Rect.Zero
        fun drawnInk(): Pair<Int, Float> {
            val bmp = Bitmap.createBitmap(view!!.width, view!!.height, Bitmap.Config.ARGB_8888)
            view!!.draw(Canvas(bmp))
            val left = cell.left.toInt() + 8
            val right = cell.right.toInt() - 8
            val top = cell.top.toInt() + 8
            val bottom = cell.bottom.toInt() - 8
            var min = 1f
            var firstX = Int.MAX_VALUE
            var last = -1
            for (y in top until bottom) for (x in left until right) {
                val pixel = bmp.getPixel(x, y)
                val l = (android.graphics.Color.red(pixel) + android.graphics.Color.green(pixel) + android.graphics.Color.blue(pixel)) / (3f * 255f)
                if (l < min) min = l
                if (l < 0.55f) {
                    if (x < firstX) firstX = x
                    if (x > last) last = x
                }
            }
            return (if (firstX <= last) last - firstX + 1 else 0) to min
        }
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = false) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        view = LocalView.current
                        // Runs as soon as the state change has been composed, before the frame's effects animate it:
                        // the very first frame the new digit can be drawn in.
                        androidx.compose.runtime.SideEffect {
                            if (captureFirstFrame) {
                                captureFirstFrame = false
                                firstFrame = drawnInk()
                            }
                        }
                        WeaveCodeField(code, { code = it }, length = 6)
                    }
                }
            }
        }
        compose.waitForIdle()
        cell = compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        compose.mainClock.autoAdvance = false
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        code = "1"
        captureFirstFrame = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val first = requireNotNull(firstFrame) { "the first frame after the change was not drawn" }
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        val settled = drawnInk()
        assertTrue("the settled digit is drawn: " + settled, settled.first > 2)
        assertTrue("the very first drawn frame is not full ink: first=" + first + " settled=" + settled, first.second > settled.second + 0.05f)
        assertTrue("and it starts smaller than its settled width: first=" + first + " settled=" + settled, first.first < settled.first)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theActiveCellIsMarkedEvenWithoutTheKeyboardOpen() {
        var borderStrong = Color.Unspecified
        var border = Color.Unspecified
        show(reduceMotion = true) {
            borderStrong = Weave.colors.borderStrong
            border = Weave.colors.border
            WeaveCodeField("12", {})
        }
        compose.waitForIdle()
        fun edge(index: Int): Color {
            val p = compose.onNodeWithTag("$CODE_CELL_TAG-$index", useUnmergedTree = true).captureToImage().toPixelMap()
            return p[0, p.height / 2]
        }
        assertTrue("the third cell, where the next digit goes, has the strong outline: " + edge(2) + " vs " + borderStrong, near(edge(2), borderStrong))
        assertTrue("a resting cell keeps the hairline border", near(edge(0), border))
        assertEquals("no keyboard focus is needed for the outline", false, fieldConfig().getOrNull(SemanticsProperties.Focused) == true)
    }

    @Test
    fun aTypedDigitArrivesFromSixtyPercentWithAFadeOnSnappy() {
        var code by mutableStateOf("")
        show(reduceMotion = false) {
            WeaveCodeField(code, { code = it }, length = 6)
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val cell = compose.onNodeWithTag("$CODE_CELL_TAG-0", useUnmergedTree = true)
        fun ink(): Pair<Int, Float> {
            val p = cell.captureToImage().toPixelMap()
            var min = 1f
            var left = Int.MAX_VALUE
            var right = -1
            for (y in 2 until p.height - 2) for (x in 2 until p.width - 2) {
                val c = p[x, y]
                val l = (c.red + c.green + c.blue) / 3f
                if (l < min) min = l
                if (l < 0.55f) {
                    if (x < left) left = x
                    if (x > right) right = x
                }
            }
            return (if (left <= right) right - left + 1 else 0) to min
        }
        code = "1"
        val frames = compose.weaveFrames(50) { ink() }
        val finalWidth = frames.last().first
        val finalInk = frames.last().second
        assertTrue("the digit is drawn (" + finalWidth + " px)", finalWidth > 2)
        val visible = frames.filter { it.second < 0.8f }
        assertTrue("the digit fades in instead of appearing at once", frames.first().second > finalInk + 0.05f)
        assertTrue("the digit grows from a smaller scale: " + visible.map { it.first }.distinct().take(8), visible.map { it.first }.distinct().size >= 2)
        assertTrue("it starts smaller than its full width: " + visible.map { it.first }.take(12), visible.any { it.first in (finalWidth * 0.45f).toInt()..(finalWidth * 0.9f).toInt() })
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun intrinsicHeightMatchesAPlainField() {
        show(reduceMotion = true) {
            Column(Modifier.width(280.dp)) {
                WeaveCodeField("123", {}, modifier = Modifier.testTag("plain"))
                Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                    WeaveCodeField("123", {})
                }
            }
        }
        compose.waitForIdle()
        val plain = bounds("plain").height
        val row = bounds("row").height
        assertTrue("plain is taller than zero: $plain", plain > 0f)
        assertEquals("the field is the same height in an intrinsic row", plain, row, 0f)
    }
}
