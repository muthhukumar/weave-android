package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.onFirst
import org.junit.Assert.assertEquals
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import android.content.Context
import android.view.KeyEvent
import android.view.WindowManager
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowWindowManagerImpl

/** Submenus: the row, the swap with a Back row, two levels, reopening, and the pointer's cascading popup. */
@RunWith(RobolectricTestRunner::class)
class WeaveSubmenuItemTest {
    @get:Rule val compose = createComposeRule()

    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    private fun openMenu(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides Device(InputMode.Keyboard)) {
                NorthstarTheme(reduceMotion = true) { WeaveMenu(true, {}, content = content) }
            }
        }
        compose.waitForIdle()
    }

    /** System Back is a key event on the popup's window view, which is what the platform sends. */
    private fun pressSystemBack() {
        val windowManager = RuntimeEnvironment.getApplication().getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val popup = (shadowOf(windowManager) as ShadowWindowManagerImpl).views.first { it.javaClass.simpleName == "PopupLayout" }
        popup.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
        popup.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
        compose.waitForIdle()
    }

    @Test
    fun submenuRow() = compose.weaveSnapshot("WeaveSubmenuItem", weaveVariants(TestThemes.all)) {
        WeaveSubmenuItem("Sort by", icon = Weave.icons.sort) { WeaveMenuItem("Newest first", {}) }
    }

    /** A tap swaps the card for the submenu: a Back row first, then the rows; Back returns. */
    @Test
    fun aTapOpensTheSubmenuWithABackRowAndBackReturns() {
        openMenu {
            WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", {}) }
            WeaveMenuItem("Rename", {})
        }
        compose.onNodeWithText("Sort by").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Back").assertExists()
        compose.onNodeWithText("Newest first").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Rename").assertExists()
    }

    /** The Back row is first in the key order of the submenu: Down leaves it, Up comes back to it. */
    @Test
    fun arrowsReachTheBackRowInASubmenu() {
        openMenu { WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", {}) } }
        compose.onNodeWithText("Sort by").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Back").assertIsFocused()
        compose.onNode(isPopup()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithText("Newest first").assertIsFocused()
        compose.onNode(isPopup()).performKeyInput { pressKey(Key.DirectionUp) }
        compose.onNodeWithText("Back").assertIsFocused()
    }

    /** Two levels deep, and each Back goes up one. */
    @Test
    fun twoLevelsDeepGoBackOneAtATime() {
        openMenu {
            WeaveSubmenuItem("Share") {
                WeaveSubmenuItem("Send to") { WeaveMenuItem("Maya", {}) }
            }
        }
        compose.onNodeWithText("Share").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Send to").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Maya").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Send to").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Share").assertExists()
    }

    /** The system Back goes one level up, not out of the menu. */
    @Test
    fun systemBackGoesOneLevelUp() {
        var dismissed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(true, { dismissed++ }) { WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", {}) } }
            }
        }
        compose.onNodeWithText("Sort by").performClick()
        compose.waitForIdle()
        pressSystemBack()
        compose.onNodeWithText("Sort by").assertExists()
        compose.onNodeWithText("Newest first").assertDoesNotExist()
        assertTrue("the menu itself was dismissed", dismissed == 0)
    }

    /** Closing the whole menu and opening it again starts at the top level. */
    @Test
    fun reopeningStartsAtTheTopLevel() {
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(open, { open = false }) { WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", {}) } }
            }
        }
        compose.onNodeWithText("Sort by").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Newest first").assertExists()
        compose.onNodeWithText("Back").performClick()
        compose.waitForIdle()
        open = false
        compose.waitForIdle()
        open = true
        compose.waitForIdle()
        compose.onNodeWithText("Sort by").assertExists()
        compose.onNodeWithText("Newest first").assertDoesNotExist()
    }

    /** The card moves between the two contents: its size takes many values, never one jump. */
    @Test
    fun theSubmenuSizeMovesInsteadOfJumping() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveMenu(true, {}) {
                    WeaveSubmenuItem("Sort by") {
                        WeaveMenuItem("Newest first", {})
                        WeaveMenuItem("Oldest first", {})
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Sort by").performClick()
        val sizes = mutableSetOf<Int>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            sizes += compose.onNode(isPopup()).fetchSemanticsNode().size.height
        }
        assertTrue("the card took only " + sizes.size + " sizes", sizes.size > 4)
        compose.mainClock.autoAdvance = true
    }

    /** A pointer that stays on the row opens the submenu beside it, as a second window. */
    @Test
    fun hoveringOpensTheCascadingPopup() {
        openMenu { WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", {}) } }
        compose.onAllNodes(isPopup()).assertCountEquals(1)
        compose.onNodeWithText("Sort by").performMouseInput { moveTo(center) }
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        compose.onAllNodes(isPopup()).assertCountEquals(2)
    }

    /** A row chosen inside a submenu closes everything, like any other row. */
    @Test
    fun choosingInsideASubmenuClosesTheWholeMenu() {
        var open by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(open, { open = false }) {
                    WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", { open = false }) }
                }
            }
        }
        compose.onNodeWithText("Sort by").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Newest first").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isPopup()).assertCountEquals(0)
    }

    /** With keys alone: Right goes in, the rows inside can be chosen, Left comes out, and the menu still listens. */
    @Test
    fun theKeyboardGoesInWithRightChoosesAndComesOutWithLeft() {
        var chosen = 0
        openMenu {
            WeaveSubmenuItem("Sort by") { WeaveMenuItem("Newest first", { chosen++ }) }
            WeaveMenuItem("Rename", {})
        }
        val keys = { key: Key -> compose.onAllNodes(isPopup()).onFirst().performKeyInput { pressKey(key) }; compose.waitForIdle() }
        compose.onNodeWithText("Sort by").requestFocus()
        compose.waitForIdle()
        keys(Key.DirectionRight)
        keys(Key.DirectionDown)
        keys(Key.Enter)
        assertEquals("the row inside was chosen", 1, chosen)
        keys(Key.DirectionLeft)
        compose.onNodeWithText("Newest first").assertDoesNotExist()
        compose.onNodeWithText("Sort by").assertIsFocused()
        keys(Key.DirectionDown)
        compose.onNodeWithText("Rename").assertIsFocused()
    }
}
