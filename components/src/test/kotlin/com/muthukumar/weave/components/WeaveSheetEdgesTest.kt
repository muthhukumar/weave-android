package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** What sheets do at the edges of a gesture, a window and a rotation (mdpi: 1 px = 1 dp). */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetEdgesTest {
    @get:Rule val compose = createComposeRule()

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun sheetHeight() = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height - bounds("panel").top

    private fun insets(type: Int, insets: Insets) {
        compose.runOnUiThread {
            val all = WindowInsetsCompat.Builder().setInsets(type, insets).setVisible(type, insets != Insets.NONE).build()
            val decor: View = ShadowDialog.getLatestDialog().window!!.decorView
            ViewCompat.dispatchApplyWindowInsets(decor, all)
        }
    }

    /** Rotating rebuilds the screen: the sheet is still at the stop the person raised it to, and opens low again later. */
    @Test
    fun rotationKeepsTheStop() {
        val restoration = StateRestorationTester(compose)
        var open by mutableStateOf(true)
        restoration.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(open, {}, Modifier.testTag("panel"), title = "Sheet", detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full)) {
                    WeaveText("Body")
                }
            }
        }
        compose.waitForIdle()
        val half = sheetHeight()
        compose.onNodeWithTag(SHEET_HANDLE_TAG).performSemanticsAction(SemanticsActions.Expand) { it() }
        compose.waitForIdle()
        val full = sheetHeight()
        assertTrue(full > half + 100f)
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals("the stop is forgotten", full, sheetHeight(), 1f)
        compose.runOnIdle { open = false }
        compose.waitForIdle()
        compose.runOnIdle { open = true }
        compose.waitForIdle()
        assertEquals("opened again it starts at the smallest", half, sheetHeight(), 1f)
    }

    /** One gesture raises the sheet and goes on into the list; let go at speed, the list runs on as any list does. */
    @Test
    fun aFlingAfterRaisingTheSheetRunsOnInTheList() {
        lateinit var list: LazyListState
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                list = rememberLazyListState()
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Sheet", detents = setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full)) {
                    LazyColumn(Modifier.fillMaxWidth().testTag("list"), list) {
                        items(200) { WeaveText("Row $it", Modifier.fillMaxWidth().height(48.dp)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        fun position() = list.firstVisibleItemIndex * 48 + list.firstVisibleItemScrollOffset
        // The list moves with the sheet, so this finger is followed in the window: on the dialog's root.
        val root = compose.onNode(isDialog())
        root.performTouchInput {
            down(Offset(180f, 620f))
            repeat(20) { moveBy(Offset(0f, -28f), 10) }
        }
        val released = position()
        root.performTouchInput { up() }
        compose.waitForIdle()
        assertTrue("the gesture reached the list ($released)", released > 0)
        assertTrue("the list stops dead at $released", position() > released + 100)
    }

    /** A page that puts the cursor in its field keeps it there: the step's focus move does not take it away. */
    @Test
    fun aPageThatFocusesItsFieldKeepsTheKeyboard() {
        var stack by mutableStateOf(listOf("List"))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheetPages(stack) { page ->
                    if (page == "Name") {
                        val focus = remember { FocusRequester() }
                        WeaveTextField("", {}, Modifier.focusRequester(focus), label = "Name")
                        LaunchedEffect(Unit) { focus.requestFocus() }
                    } else {
                        WeaveText(page)
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { stack = listOf("List", "Name") }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
    }

    /** The panel of a wide window floats clear of the bars, so it keeps no empty band for them inside. */
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun theWidePanelKeepsNoRoomForBarsItDoesNotTouch() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}, Modifier.testTag("panel")) { WeaveText("Form") }
            }
        }
        compose.waitForIdle()
        fun gap() = compose.onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot.top - bounds("panel").top
        val before = gap()
        insets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, 32, 0, 48))
        compose.waitForIdle()
        assertEquals("an empty band over the title", before, gap(), 1f)
        assertTrue("the panel is under the status bar", bounds("panel").top >= 32f)
        assertTrue("the panel is under the navigation bar", bounds("panel").bottom <= 800f - 48f)
    }

    /** A centred sheet beside a navigation bar at the side: the bar is not under the sheet, so its content stays centred. */
    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun aCentredSheetIsNotIndentedForABarBesideIt() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(true, {}, Modifier.testTag("panel"), title = "Filters") { WeaveText("Body", Modifier.fillMaxWidth().testTag("body")) }
            }
        }
        compose.waitForIdle()
        val before = bounds("body").left - bounds("panel").left
        insets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 48, 0))
        compose.waitForIdle()
        assertEquals(before, bounds("body").left - bounds("panel").left, 1f)
        assertEquals("the right side is indented", before, bounds("panel").right - bounds("body").right, 1f)
    }

    /** Opened over the keyboard of a field underneath, the task is not squeezed by a keyboard that is not its own. */
    @Test
    fun aFullScreenSheetIgnoresTheKeyboardOfTheFieldUnderneath() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}, Modifier.testTag("panel"), bottomBar = { WeaveText("Bar", Modifier.testTag("bar")) }) {
                    WeaveText("Form")
                }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val from = 300
        val gaps = List(30) { frame ->
            val height = (from - frame * from / 20).coerceAtLeast(0)
            insets(WindowInsetsCompat.Type.ime(), if (height == 0) Insets.NONE else Insets.of(0, 0, 0, height))
            compose.mainClock.advanceTimeByFrame()
            bounds("panel").bottom - bounds("bar").bottom
        }
        assertEquals("the bar moves with the other keyboard: $gaps", gaps.last(), gaps.max(), 1f)
    }

    /** The header is 56dp with its row in the middle, as it always was: 4dp over the close button's 48. */
    @Test
    fun theHeaderRowIsInTheMiddleOfItsBar() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}, Modifier.testTag("panel")) { WeaveText("Form") }
            }
        }
        compose.waitForIdle()
        val close = compose.onNodeWithContentDescription("Close").fetchSemanticsNode().boundsInRoot
        assertEquals(28f, close.center.y - bounds("panel").top, 0.5f)
    }

    /** A real double tap (the second one 100 ms later) on the action of a task that stays open acts once. */
    @Test
    fun aDoubleTapOnTheActionActsOnceAndALaterTapActsAgain() {
        var acted = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", { acted++ }) { WeaveText("Form") }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Create").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Create").performClick()
        assertEquals("a double tap creates twice", 1, acted)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Create").performClick()
        assertEquals("a refused save can be tried again", 2, acted)
    }
}
