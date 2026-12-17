package com.muthukumar.weave.components

import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveHeightClass
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.WeaveWindow
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/** The full-screen sheet: its window, its X, its Expanded layout and what it holds while a form is worked on. */
@RunWith(RobolectricTestRunner::class)
class WeaveFullScreenSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fullScreenSheetWindow() = compose.weaveWindowSnapshot("WeaveFullScreenSheet", weaveVariants(TestThemes.all)) {
        WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
            WeaveTextField("Water the plants", {}, label = "Title")
            WeaveTextField("", {}, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
            WeaveSegmented(listOf("Low", "Normal", "High"), "Normal", {}, label = { it })
        }
    }

    /** On an Expanded window the same form is a centred dialog panel, at the default font scale. */
    @Test
    fun fullScreenSheetTabletWindow() = compose.weaveWindowSnapshot(
        "WeaveFullScreenSheet_tablet",
        weaveVariants(TestThemes.all, fontScales = listOf(1f), widths = listOf(WeaveTestWidth.PhoneLandscape, WeaveTestWidth.Tablet)),
    ) {
        WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
            WeaveTextField("Water the plants", {}, label = "Title")
            WeaveTextField("", {}, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
            WeaveSegmented(listOf("Low", "Normal", "High"), "Normal", {}, label = { it })
        }
    }

    /** The frame a closing sheet leaves on with the 0.3 motion tokens (27; 22 on the old v2 springs): it may not grow. */
    @Test
    fun aClosingFullScreenSheetLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(visible, { visible = false }, "New task", null, {}) { WeaveText("Form") }
            }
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
        assertEquals(27, frames)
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

    // ---- Expanded layout, scrim, keyboard, unfolding -----------------------------------------------

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun expandedPanelIsCentredAndTheScrimNeverDismisses() {
        var closed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, { closed++ }, "New task", "Create", {}, Modifier.testTag("panel")) {
                    WeaveText("Form")
                }
            }
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        assertEquals(640f, panel.width, 1f)
        assertEquals(640f, panel.center.x, 1f)
        assertEquals(736f, panel.height, 1f)
        assertEquals(400f, panel.center.y, 1f)
        compose.onNode(isDialog()).performTouchInput { click(Offset(50f, 50f)) }
        compose.waitForIdle()
        assertEquals("a tap on the scrim is inert", 0, closed)
        compose.onNodeWithText("Form").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closed)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun expandedStatusBarIconsFollowTheScrim() {
        var expectedLight = false
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val behind = Weave.colors.scrim.compositeOver(Weave.colors.background)
                expectedLight = behind.luminance() > 0.18f
                WeaveFullScreenSheet(true, {}, "New task", null, {}) { view = LocalView.current }
            }
        }
        compose.waitForIdle()
        val dialog = ShadowDialog.getLatestDialog()
        val controller = WindowCompat.getInsetsController(dialog.window!!, view!!)
        assertEquals(expectedLight, controller.isAppearanceLightStatusBars)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun keyboardShrinksTheExpandedPanelAndKeepsTheFocusedFieldInView() {
        val last = FocusRequester()
        var text by mutableStateOf("")
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}, Modifier.testTag("panel")) {
                    repeat(14) { i ->
                        WeaveTextField(
                            text, { text = it },
                            Modifier.fillMaxWidth().testTag("field" + i).then(if (i == 13) Modifier.focusRequester(last) else Modifier),
                            label = "Field " + (i + 1),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val restHeight = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.height
        assertEquals(736f, restHeight, 1f)
        compose.runOnIdle { last.requestFocus() }
        compose.waitForIdle()
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 300))
                .setVisible(WindowInsetsCompat.Type.ime(), true)
                .build()
            ViewCompat.dispatchApplyWindowInsets(ShadowDialog.getLatestDialog().window!!.decorView, insets)
        }
        compose.waitForIdle()
        val panel = compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot
        val field = compose.onNodeWithTag("field13").fetchSemanticsNode().boundsInRoot
        assertTrue("the panel shrinks above the keyboard: " + panel.height, panel.height <= 462f)
        assertTrue("the field is inside the panel", field.top >= panel.top - 1f && field.bottom <= panel.bottom + 1f)
        assertTrue("the field is above the keyboard", field.bottom <= 501f)
    }

    @Test
    fun unfoldingKeepsTypedTextAndScroll() {
        var wide by mutableStateOf(false)
        var text by mutableStateOf("")
        var expanded = false
        compose.setContent {
            val window = if (wide) {
                WeaveWindow(WeaveWidthClass.Expanded, WeaveHeightClass.Medium, 1280.dp, 800.dp, pointer = false, keyboard = false)
            } else {
                WeaveWindow(WeaveWidthClass.Compact, WeaveHeightClass.Medium, 411.dp, 891.dp, pointer = false, keyboard = false)
            }
            WeavePreview(window = window) {
                expanded = Weave.window.width == WeaveWidthClass.Expanded
                WeaveFullScreenSheet(true, {}, "Edit task", "Save", {}, Modifier.testTag("panel")) {
                    WeaveTextField(text, { text = it }, Modifier.fillMaxWidth().testTag("field"))
                    repeat(30) { WeaveText("Line " + it) }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("starts compact: expanded=" + expanded, !expanded)
        val editable = compose.onNode(hasSetTextAction())
        editable.performClick()
        editable.performTextInput("Water the plants")
        val scroller = compose.onNode(hasScrollAction())
        scroller.performTouchInput { swipeUp() }
        compose.waitForIdle()
        val scrolled = compose.onNode(hasScrollAction()).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke() ?: -1f
        assertTrue("the form scrolled: " + scrolled, scrolled > 0f)
        wide = true
        compose.waitForIdle()
        assertTrue("the window is now Expanded", expanded)
        val after = compose.onNode(hasScrollAction()).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke() ?: -1f
        assertEquals("the scroll position is kept", scrolled, after, 1f)
        assertEquals("the typed text is kept", "Water the plants", text)
        compose.onNode(hasSetTextAction()).assertTextContains("Water the plants")
    }

    // ---- double taps and closing ----------------------------------------------------------------

    @Test
    fun closeAndActionActOnceAndTapsDuringTheExitDoNothing() {
        var closed = 0
        var acted = 0
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(
                    visible,
                    { closed++; visible = false },
                    "New task", "Create",
                    { acted++; visible = false },
                ) { WeaveText("Form") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val close = compose.onNodeWithContentDescription("Close")
        close.performClick()
        close.performClick()
        assertEquals("a double tap closes once", 1, closed)
        assertEquals(0, acted)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Create").performClick()
        assertEquals("a tap during the exit does nothing", 0, acted)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onAllNodes(isDialog()).fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun refusedCloseCanBeTappedAgainAfterAFrame() {
        var closed = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(true, { closed++ }, "New task", "Create", {}) { WeaveText("Form") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val close = compose.onNodeWithContentDescription("Close")
        close.performClick()
        assertEquals(1, closed)
        compose.mainClock.advanceTimeByFrame()
        close.performClick()
        assertEquals("a refused close does not lock the sheet", 2, closed)
    }

    @Test
    fun titleIsTheHeadingAndPaneTitleAndPassesAccessibilityRules() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
                WeaveTextField("", {}, Modifier.fillMaxWidth(), label = "Title")
                WeaveText("Notes")
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("New task").assert(SemanticsMatcher.expectValue(SemanticsProperties.Heading, Unit))
        val titles = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("New task", titles.single().config[SemanticsProperties.PaneTitle])
        compose.assertWeaveA11y()
    }

    @Test
    fun longTitleAndActionFitAtLargeTextAndPassAccessibility() {
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveFullScreenSheet(true, {}, "Create a task for the project", "Create task", {}) {
                    WeaveTextField("", {}, Modifier.fillMaxWidth(), label = "Title")
                    WeaveText("A longer note that fills the wide body without clipping at the largest text size.")
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Create task").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun expandedSheetPassesAccessibilityRulesWithLongText() {
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveFullScreenSheet(
                    true, {}, "Create a task for the project", "Create task", {},
                    bottomBar = { WeaveButton("Save and add another", {}, fullWidth = true) },
                ) {
                    WeaveTextField("", {}, Modifier.fillMaxWidth(), label = "Title")
                    WeaveTextField("", {}, Modifier.fillMaxWidth(), label = "Notes", singleLine = false, minLines = 3)
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }
}
