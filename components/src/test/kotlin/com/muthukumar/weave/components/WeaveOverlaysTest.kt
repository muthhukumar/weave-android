package com.muthukumar.weave.components

import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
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

/**
 * Sheets, dialogs and menus open in their own windows: their behaviour is tested here and each window is
 * screenshotted with weaveWindowSnapshot in every theme and mode.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveOverlaysTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuRowsAndPages() = compose.weaveSnapshot("WeaveMenuItem", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, subtitle = "Newest first", selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
            WeaveSheetPages(listOf("Settings", "Theme")) { WeaveText("Page: $it") }
        }
    }

    @Test
    fun dialogWindow() = compose.weaveWindowSnapshot("WeaveDialog", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", onConfirm = {}, danger = true)
    }

    @Test
    fun sheetWindow() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }

    @Test
    fun menuWindow() = compose.weaveWindowSnapshot("WeaveMenu", weaveVariants(TestThemes.all, fontScales = listOf(1f)), window = isPopup()) {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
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

    @Test
    fun fullScreenSheetWindow() = compose.weaveWindowSnapshot("WeaveFullScreenSheet", weaveVariants(TestThemes.all)) {
        WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
            WeaveTextField("Water the plants", {}, label = "Title")
            WeaveTextField("", {}, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
            WeaveSegmented(listOf("Low", "Normal", "High"), 1, {})
        }
    }

    /** It closes with an X, never with a back arrow, and its action is reported (and greyed out when disabled). */
    @Test
    fun fullScreenSheetClosesWithAnXAndReportsItsAction() {
        var closed = 0
        var created = 0
        var enabled by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, { closed++ }, "New task", "Create", { created++ }, actionEnabled = enabled) { WeaveText("Form") }
            }
        }
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        compose.onNodeWithText("Create").performClick()
        assertEquals(0, created)
        enabled = true
        compose.onNodeWithText("Create").performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        assertEquals(1 to 1, created to closed)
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

    /** The choices of a field read as part of it: the card starts and ends where the field does. */
    @Test
    fun aMenuCanBeExactlyAsWideAsItsAnchor() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.width(300.dp).height(48.dp)) {
                    WeaveMenu(expanded = true, onDismiss = {}, Modifier.testTag("menu"), matchAnchorWidth = true) { WeaveMenuItem("Home", {}) }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(300, compose.onNodeWithTag("menu").fetchSemanticsNode().size.width)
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

    /** Pickers and menus open over it, in windows of their own, and it stays mounted underneath. */
    @Test
    fun dialogsAndMenusOpenOverAFullScreenSheet() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
                    WeaveText("Form")
                    WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Home", {}) }
                    WeaveDialog(true, {}, "Discard?")
                }
            }
        }
        for (text in listOf("Form", "Home", "Discard?")) compose.onNodeWithText(text).assertIsDisplayed()
    }

    /** Every modal window leaves the system's window animation and dim off: the scrim and the motion are Weave's. */
    @Test
    fun overlayWindowsTurnOffSystemAnimationAndDim() {
        var which by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(which == 0, {}, "Dialog")
                WeaveSheet(which == 1, {}, title = "Sheet") {}
                WeaveFullScreenSheet(which == 2, {}, "Full", null, {}) {}
            }
        }
        for (i in 0..2) {
            which = i
            compose.waitForIdle()
            val attributes = ShadowDialog.getLatestDialog().window!!.attributes
            assertEquals("window animation of overlay $i", 0, attributes.windowAnimations)
            assertEquals("dim of overlay $i", 0f, attributes.dimAmount, 0f)
        }
    }

    /**
     * A closing dialog plays its exit: its window stays up while the card fades and shrinks a little, frame by
     * frame, and only goes once it is invisible. It never slides.
     */
    @Test
    fun dialogStaysMountedThroughItsExit() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveDialog(visible, { visible = false }, "Delete project?", Modifier.testTag("card")) }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val rest = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        visible = false
        Snapshot.sendApplyNotifications()
        val exit = mutableListOf<Rect>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodesWithTag("card").fetchSemanticsNodes().singleOrNull()?.let { exit += it.boundsInRoot }
        }
        assertTrue("only ${exit.size} exit frames", exit.size >= 8)
        compose.onNodeWithTag("card").assertDoesNotExist()
        for (frame in exit) {
            assertEquals("stays centred", rest.center.y, frame.center.y, 1f)
            assertTrue("scales to ${frame.width / rest.width}", frame.width / rest.width in 0.965f..1.001f)
        }
        assertTrue("shrinks as it leaves", exit.last().width < rest.width)
    }

    @Test
    fun dialogConfirms() {
        var confirmed = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = { confirmed = true }, danger = true)
            }
        }
        compose.onNodeWithText("Its tasks go too.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun menuShowsItsItems() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", {}) }
            }
        }
        compose.onNodeWithText("Rename").assertExists()
    }
}
