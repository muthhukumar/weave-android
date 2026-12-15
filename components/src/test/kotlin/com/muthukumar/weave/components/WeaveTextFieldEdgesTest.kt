package com.muthukumar.weave.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fields with a huge paste, in unusual parents, and used from a hardware keyboard. */
@RunWith(RobolectricTestRunner::class)
class WeaveTextFieldEdgesTest {
    @get:Rule val compose = createComposeRule()

    /** A whole document pasted into a short field is cut at once; cut letter by letter from its end it would freeze the app. */
    @Test(timeout = 60_000)
    fun aHugePasteIntoALimitedFieldIsQuick() {
        var text by mutableStateOf("")
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveTextField(text, { text = it }, label = "Name", maxLength = 80) } }
        compose.onNode(hasSetTextAction()).performTextInput("warm-up".repeat(20))
        compose.runOnIdle { text = "" }
        compose.waitForIdle()
        val start = System.nanoTime()
        compose.onNode(hasSetTextAction()).performTextInput("தமிழ் ".repeat(4_000))
        compose.waitForIdle()
        val millis = (System.nanoTime() - start) / 1_000_000
        assertEquals("தமிழ் ".repeat(20), text)
        assertTrue("it took $millis ms", millis < 2_000)
    }

    /** A row as tall as its tallest child asks each child how tall it wants to be; the field can answer. */
    @Test
    fun aFieldWorksInARowThatMeasuresItsChildren() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    WeaveTextField("5", {}, Modifier.weight(1f).testTag("field"), prefix = "₹", suffix = "kg")
                    WeaveText("per month", Modifier.weight(1f))
                }
            }
        }
        assertTrue(compose.onNodeWithTag("field").fetchSemanticsNode().size.height >= 48)
    }

    /** In a row that scrolls sideways there is no width to fill; the field still has room for its text. */
    @Test
    fun aFieldInASidewaysScrollingRowIsNotNothingWide() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { WeaveTextField("Amount", {}, Modifier.testTag("field")) }
            }
        }
        val width = compose.onNodeWithTag("field").fetchSemanticsNode().size.width
        assertTrue("$width px wide", width >= 48)
    }

    /** Tab goes from the field to its button and Enter presses it. */
    @Test
    fun theButtonsInsideAFieldAreReachableWithAKeyboard() {
        var text by mutableStateOf("secret")
        var modes: InputModeManager? = null
        var password by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val manager = LocalInputModeManager.current
                SideEffect { modes = manager }
                if (password) WeavePasswordField(text, { text = it }) else WeaveTextField(text, { text = it }, label = "Name", clearable = true)
            }
        }
        compose.runOnIdle { modes!!.requestInputMode(InputMode.Keyboard) }
        fun pressButton(name: String) {
            compose.onNode(hasSetTextAction()).requestFocus()
            compose.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Tab) }
            compose.waitForIdle()
            compose.onNodeWithContentDescription(name).assertIsFocused()
            compose.onNodeWithContentDescription(name).performKeyInput { pressKey(Key.Enter) }
            compose.waitForIdle()
        }
        pressButton("Show password")
        compose.onNodeWithContentDescription("Hide password").assertExists()
        compose.runOnIdle { password = false }
        compose.waitForIdle()
        pressButton("Clear Name")
        assertEquals("", text)
        // The button is gone with the text; the focus goes back to the field, not to nowhere.
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }
}
