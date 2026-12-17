package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the review of the code field, keypad and PIN dots looked for. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeFieldReviewTest {
    @get:Rule val compose = createComposeRule()

    private val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }

    private fun show(reduceMotion: Boolean = true, content: @Composable () -> Unit) = compose.setContent {
        WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = reduceMotion) {
            Box(Modifier.background(Weave.colors.background)) { content() }
        }
    }

    private fun field() = compose.onNode(editable, useUnmergedTree = true)
    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    /** Autofill puts the right code over a wrong one that is still standing there. */
    @Test
    fun aFullCodeReplacedByAnotherFullCodeIsComplete() {
        var code by mutableStateOf("111111")
        val done = mutableListOf<String>()
        show { WeaveCodeField(code, { code = it }, onComplete = { done += it }) }
        field().performTextReplacement("654321")
        compose.waitForIdle()
        assertEquals("654321", code)
        assertEquals(listOf("654321"), done)
        field().performTextReplacement("654321")
        compose.waitForIdle()
        assertEquals("the same code again is no new code", listOf("654321"), done)
    }

    /** A digit too many leaves nothing behind that would come out with the next deletion. */
    @Test
    fun aDigitTooManyIsForgotten() {
        var code by mutableStateOf("123456")
        show { WeaveCodeField(code, { code = it }) }
        field().requestFocus()
        field().performTextInput("7")
        compose.waitForIdle()
        field().performTextReplacement("12345")
        compose.waitForIdle()
        field().performTextInput("8")
        compose.waitForIdle()
        assertEquals("123458", code)
    }

    /** The message is announced when it arrives: a hidden node is never offered, so its live region would be silent. */
    @Test
    fun theErrorMessageIsOfferedSoItsLiveRegionSpeaks() {
        show { WeaveCodeField("123", {}, error = "Wrong code") }
        compose.waitForIdle()
        val line = compose.weaveProbe().lines().single { it.contains("\"Wrong code\"") && !it.contains("tag=$CODE_FIELD_TAG") }
        assertFalse(line, line.contains("NOT OFFERED"))
    }

    /** The shake is a short "no": over within eight tenths of a second, at its own place and without a pause to one side. */
    @Test
    fun theShakeIsShortAndEndsWhereItBegan() {
        var error by mutableStateOf(false)
        show(reduceMotion = false) {
            Box(Modifier.testTag("wrap").background(Weave.colors.background).padding(Weave.space.space3)) {
                WeavePinDots(length = 6, filled = 2, error = error)
            }
        }
        compose.waitForIdle()
        fun left() = leftMostContent(compose.onNodeWithTag("wrap").captureToImage())
        val rest = left()
        compose.mainClock.autoAdvance = false
        error = true
        val edges = compose.weaveFrames(60) { left() }
        compose.mainClock.autoAdvance = true
        assertTrue("it goes to both sides of $rest: $edges", edges.any { it < rest - 2 } && edges.any { it > rest + 2 })
        assertTrue("it turns at least three times: $edges", edges.zipWithNext().filter { (a, b) -> (a - rest) * (b - rest) <= 0 && a != b }.size >= 3)
        assertTrue("at rest after 800 ms: $edges", edges.drop(48).all { it == rest })
    }

    /** A pad as wide as the window stands in its middle. */
    @Test
    fun aWidePadIsCentred() {
        show { Column(Modifier.width(360.dp).testTag("pad")) { WeaveKeypad({}, {}, Modifier.fillMaxWidth()) } }
        val pad = bounds("pad")
        assertEquals(pad.center.x, bounds(keypadDigitTag('2')).center.x, 1f)
    }

    /** Reached with a hardware keyboard the field has its ring too. */
    @Test
    fun theRingIsThereInKeyboardMode() {
        var ring = Color.Unspecified
        show {
            val input = LocalInputModeManager.current
            LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
            ring = Weave.colors.focusRing
            WeaveCodeField("12", {})
        }
        compose.waitForIdle()
        compose.onNodeWithTag(CODE_FIELD_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertTrue(compose.weaveProbe(), field().fetchSemanticsNode().config[SemanticsProperties.Focused])
        val cell = compose.onNodeWithTag("$CODE_CELL_TAG-2", useUnmergedTree = true).captureToImage().toPixelMap()
        assertEquals(ring, cell[0, cell.height / 2])
    }
}
