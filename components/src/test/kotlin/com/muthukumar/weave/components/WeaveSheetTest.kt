package com.muthukumar.weave.components

import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** The bottom sheet: its window, its drag, its pages, and the scrim around it. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sheetWindow() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }
    @Test
    fun sheetShowsAndLeavesWithMotion() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(visible, { visible = false }, title = "Sort by") { WeaveText("Due date") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertExists()
        compose.onNodeWithText("Sort by").assertExists()
        visible = false
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Due date").assertExists() // still sliding away
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertDoesNotExist()
    }
    /** Only the scrim dismisses: a tap on an overlay's own empty area (its padding, the space under a form) does nothing. */
    @Test
    fun tapsOnAPanelNeverReachTheScrim() {
        var dismissed = 0
        var which by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(which == 0, { dismissed++ }, "Dialog", Modifier.testTag("panel0"))
                WeaveSheet(which == 1, { dismissed++ }, Modifier.testTag("panel1"), title = "Sheet") { WeaveText("Body") }
                WeaveFullScreenSheet(which == 2, { dismissed++ }, "Full", null, {}, Modifier.testTag("panel2")) { WeaveText("Body") }
            }
        }
        for (i in 0..2) {
            which = i
            compose.waitForIdle()
            compose.onNodeWithTag("panel$i").performTouchInput { click(Offset(width / 2f, height - if (i == 0) 24f else 4f)) }
            compose.waitForIdle()
            assertEquals("overlay $i", 0, dismissed)
        }
        which = 0
        compose.waitForIdle()
        compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        assertEquals("the scrim still dismisses", 1, dismissed)
    }
    /** The frame a closing sheet leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingSheetLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveSheet(visible, { visible = false }, title = "Sort by") { WeaveText("Due date") } }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        visible = false
        Snapshot.sendApplyNotifications()
        var frames = 0
        val window: SemanticsMatcher = isDialog()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(17, frames)
    }

    /** System Back does what the header's button does: one page back while there is one, then the sheet away. */
    @Test
    fun systemBackPopsOneSheetPageBeforeClosing() {
        var open by mutableStateOf(true)
        var pages by mutableStateOf(listOf("Filter", "Project", "Inbox"))
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSheet(open, { open = false }, title = pages.last(), onBack = { pages = pages.dropLast(1) }.takeIf { pages.size > 1 }) {
                    WeaveSheetPages(pages) { WeaveText("Page $it") }
                }
            }
        }
        val seen = List(3) {
            compose.waitForIdle()
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
            compose.waitForIdle()
            pages.size to open
        }
        assertEquals(listOf(2 to true, 1 to true, 1 to false), seen)
    }
    /** Drilling in, the sheet's title leaves and arrives with the page under it, instead of swapping at once. */
    @Test
    fun theSheetTitleChangesOnThePagesBeat() {
        var pages by mutableStateOf(listOf("Filter"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(true, {}, title = pages.last()) { WeaveSheetPages(pages) { WeaveText("Page $it") } }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        pages = listOf("Filter", "Project")
        Snapshot.sendApplyNotifications()
        fun shown(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        var frames = 0
        while (!shown("Page Project")) { compose.mainClock.advanceTimeByFrame(); assertTrue("no new page", frames++ < 10) }
        assertTrue("the old title is cut as the new page starts to arrive", shown("Filter"))
        assertTrue("the new title is not on its way", shown("Project"))
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("the old title stays", !shown("Filter"))
        compose.onNodeWithText("Project").assertExists()
    }
}
