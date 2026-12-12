package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** What the keyboard does to sheets and fields (the test screen is mdpi: 1 px = 1 dp). */
@RunWith(RobolectricTestRunner::class)
class WeaveKeyboardTest {
    @get:Rule val compose = createComposeRule()

    private fun top(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow.top

    /** Tells the newest window how tall the keyboard is, as the system does on every frame of its animation. */
    private fun keyboard(height: Int) {
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
                .setVisible(WindowInsetsCompat.Type.ime(), height > 0)
                .build()
            ViewCompat.dispatchApplyWindowInsets(ShadowDialog.getLatestDialog().window!!.decorView, insets)
        }
    }

    /** The sheet's top line on every frame while it opens, with the keyboard of the field underneath closing from [from]. */
    private fun openingTops(from: Int): List<Float> {
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        return List(60) { frame ->
            keyboard((from - frame * from / 20).coerceAtLeast(0))
            compose.mainClock.advanceTimeByFrame()
            top("body")
        }
    }

    /**
     * Opened while the keyboard is up for a field underneath, a sheet takes the very same path as with no keyboard: it
     * is not lifted by a keyboard that is not its own, and does not fall as that one closes.
     */
    @Test
    fun aSheetIgnoresTheKeyboardOfTheFieldUnderneath() {
        var open by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveSheet(open, { open = false }, title = "Due") { WeaveText("Today", Modifier.testTag("body")) } }
        }
        fun show(visible: Boolean) {
            open = visible
            Snapshot.sendApplyNotifications()
        }
        show(true)
        val quiet = openingTops(from = 0)
        show(false)
        compose.mainClock.advanceTimeBy(3_000)
        show(true)
        assertEquals(quiet, openingTops(from = 300))
    }

    /** Its own keyboard still lifts it: for a field inside, also after the other keyboard has gone. */
    @Test
    fun aSheetFollowsItsOwnKeyboard() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, title = "Rename") { WeaveTextField("", {}, Modifier.testTag("field")) }
            }
        }
        compose.waitForIdle()
        val rest = top("field")
        compose.onNodeWithTag("field").performClick()
        keyboard(300)
        compose.waitForIdle()
        assertEquals(rest - 300, top("field"), 1f)
        keyboard(0)
        compose.waitForIdle()
        assertEquals(rest, top("field"), 1f)
    }

    /** Opening a sheet ends the typing underneath, also when the field is in a window that the sheet is called beside. */
    @Test
    fun openingASheetTakesTheFocusFromTheFieldUnderneath() {
        var form by mutableStateOf(false)
        var sheet by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveInlineTextField("", {}, Modifier.testTag("page"))
                WeaveFullScreenSheet(form, {}, "New task", null, {}) { WeaveInlineTextField("", {}, Modifier.testTag("title")) }
                WeaveSheet(sheet, {}, title = "Due") { WeaveText("Today") }
            }
        }
        compose.onNodeWithTag("page").performClick().assertIsFocused()
        form = true
        compose.waitForIdle()
        compose.onNodeWithTag("page").assertIsNotFocused()
        compose.onNodeWithTag("title").performClick().assertIsFocused()
        sheet = true
        compose.waitForIdle()
        compose.onNodeWithTag("title").assertIsNotFocused()
    }

    /** Focus from code (a sheet that opens ready to type) leaves the cursor after the text; typing goes on from there. */
    @Test
    fun focusFromCodePutsTheCursorAfterTheText() {
        val inline = FocusRequester()
        val boxed = FocusRequester()
        var a by mutableStateOf("Water")
        var b by mutableStateOf("")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveInlineTextField(a, { a = it }, Modifier.testTag("a").focusRequester(inline))
                    WeaveTextField(b, { b = it.replace("!", "") }, Modifier.testTag("b").focusRequester(boxed))
                }
            }
        }
        compose.runOnIdle { inline.requestFocus() }
        compose.onNodeWithTag("a").performTextInput(" plants")
        assertEquals("Water plants", a)
        // A draft that arrives after the field was made: the cursor still goes after it.
        compose.runOnIdle { b = "Draft" }
        compose.runOnIdle { boxed.requestFocus() }
        val field = compose.onNode(isFocused())
        field.performTextInput("ed!")
        field.performTextInput(" it")
        assertEquals("Drafted it", b)
    }

    @Test
    fun theCallerCanPlaceTheCursor() {
        var v by mutableStateOf(TextFieldValue("Water plants", TextRange(5)))
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveInlineTextField(v, { v = it }, Modifier.testTag("f")) } }
        compose.onNodeWithTag("f").performTextInput(" the")
        compose.onNodeWithTag("f").assertTextContains("Water the plants")
        assertEquals(TextRange(9), compose.onNodeWithTag("f").fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    /** The bar under a full-screen sheet stays put and rides on the keyboard. */
    @Test
    fun theBottomBarSitsOnTheKeyboard() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "Move to", null, {}, bottomBar = { WeaveButton("New project", {}, Modifier.testTag("bar")) }) {
                    WeaveSearchField("", {}, Modifier.testTag("search"))
                    repeat(30) { WeaveText("Project $it") }
                }
            }
        }
        compose.waitForIdle()
        val rest = top("bar")
        compose.onNodeWithTag("search").performClick()
        keyboard(300)
        compose.waitForIdle()
        assertEquals(rest - 300, top("bar"), 1f)
    }
}
