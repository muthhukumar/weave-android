package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The menu: its window, its width, its items, and what the keyboard does to them. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuWindow() = compose.weaveWindowSnapshot("WeaveMenu", weaveVariants(TestThemes.all, fontScales = listOf(1f)), window = isPopup()) {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
        }
    }
    /** The frame a closing menu leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingMenuLeavesOnTheFrameItAlwaysHas() {
        var expanded by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveMenu(expanded, { expanded = false }) { WeaveMenuItem("Rename", {}) } } }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        expanded = false
        Snapshot.sendApplyNotifications()
        var frames = 0
        val window: SemanticsMatcher = isPopup()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(13, frames)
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
    @Test
    fun menuShowsItsItems() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", {}) }
            }
        }
        compose.onNodeWithText("Rename").assertExists()
    }


    /** The input mode, so a test can be in keyboard mode as a real keyboard would put it. */
    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    private fun openMenu(
        device: Device = Device(InputMode.Keyboard),
        content: @Composable ColumnScope.() -> Unit,
    ): SemanticsNodeInteraction {
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                NorthstarTheme(reduceMotion = true) { WeaveMenu(expanded = true, onDismiss = {}, content = content) }
            }
        }
        compose.waitForIdle()
        return compose.onNode(isPopup())
    }

    private fun textLayout(text: String): androidx.compose.ui.text.TextLayoutResult {
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        val action = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult] ?: error("no layout for " + text)
        action.action?.invoke(layouts)
        return layouts.last()
    }

    /** Arrows reach the enabled rows only (not the disabled one, the divider or the section title) and stop at the ends. */
    @Test
    fun arrowsMoveThroughEnabledRowsAndStopAtTheEnds() {
        val menu = openMenu {
            WeaveMenuItem("First", {})
            WeaveMenuItem("Disabled", {}, enabled = false)
            WeaveMenuDivider()
            WeaveMenuSection("More") { WeaveMenuItem("Second", {}) }
        }
        fun key(key: Key) = menu.performKeyInput { pressKey(key) }
        key(Key.DirectionDown)
        compose.onNodeWithText("First").assertIsFocused()
        key(Key.DirectionDown)
        compose.onNodeWithText("Second").assertIsFocused()
        key(Key.DirectionDown)
        compose.onNodeWithText("Second").assertIsFocused()
        key(Key.DirectionUp)
        compose.onNodeWithText("First").assertIsFocused()
        key(Key.DirectionUp)
        compose.onNodeWithText("First").assertIsFocused()
        key(Key.MoveEnd)
        compose.onNodeWithText("Second").assertIsFocused()
        key(Key.MoveHome)
        compose.onNodeWithText("First").assertIsFocused()
    }

    /** Escape closes the menu and the focus goes back to the trigger that opened it. */
    @Test
    fun escapeClosesAndGivesFocusBackToTheTrigger() {
        var open by mutableStateOf(false)
        var dismissed = 0
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides Device(InputMode.Keyboard)) {
                NorthstarTheme(reduceMotion = true) {
                    Box {
                        WeaveButton("Open", { open = true }, Modifier.testTag("trigger"))
                        WeaveMenu(open, { dismissed++; open = false }) { WeaveMenuItem("Rename", {}) }
                    }
                }
            }
        }
        compose.onNodeWithTag("trigger").requestFocus()
        compose.runOnIdle { open = true }
        compose.waitForIdle()
        compose.onNode(isPopup()).performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        assertEquals(1, dismissed)
        compose.onNodeWithTag("trigger").assertIsFocused()
    }

    /** Several letters typed quickly search the whole beginning; the same letter again goes to the next match. */
    @Test
    fun typeAheadSearchesTheWholeBeginningAndCyclesTheSameLetter() {
        val menu = openMenu {
            WeaveMenuItem("Open", {})
            WeaveMenuItem("Notes", {})
            WeaveMenuItem("New file", {})
        }
        fun key(key: Key) = menu.performKeyInput { pressKey(key) }
        key(Key.N)
        compose.onNodeWithText("Notes").assertIsFocused()
        // "no" keeps the whole beginning: Notes, not Open.
        key(Key.O)
        compose.onNodeWithText("Notes").assertIsFocused()
        // The same letter again is not "non": it goes to the next row starting with n.
        key(Key.N)
        compose.onNodeWithText("New file").assertIsFocused()
    }

    /** Tamil and Hindi words match a prefix the same way, with no case to fold. */
    @Test
    fun typeAheadMatchesTamilAndHindi() {
        val labels = listOf("Open", "நாட்குறிப்பு", "நண்பர்", "नमस्ते", "नक्शा")
        assertEquals(1, nextTypeAheadMatch(labels, "நா", start = 0, includeCurrent = false))
        assertEquals(2, nextTypeAheadMatch(labels, "ந", start = 1, includeCurrent = false))
        assertEquals(3, nextTypeAheadMatch(labels, "न", start = 0, includeCurrent = false))
        assertEquals(4, nextTypeAheadMatch(labels, "नक", start = 3, includeCurrent = false))
        assertNull(nextTypeAheadMatch(labels, "ழ", start = 0, includeCurrent = true))
    }

    /** Two quick taps (or two Enters) on a choice act once: the app closes the menu, and the second lands on it closing. */
    /** A second tap before the caller has closed the menu is not a second choice either. */
    @Test
    fun aChoiceActsOnce() {
        var acted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(true, {}) { WeaveMenuItem("Rename", { acted++ }) }
            }
        }
        compose.onNodeWithText("Rename").performClick()
        compose.onNodeWithText("Rename").performClick()
        assertEquals(1, acted)
    }

    @Test
    fun enterActsOnce() {
        var acted = 0
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides Device(InputMode.Keyboard)) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveMenu(true, {}) { WeaveMenuItem("Rename", { acted++ }) }
                }
            }
        }
        compose.onNodeWithText("Rename").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithText("Rename").performKeyInput { pressKey(Key.Enter) }
        compose.onNodeWithText("Rename").performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, acted)
    }

    /** A tap on a disabled row does nothing at all: it neither acts nor closes the menu. */
    @Test
    fun aDisabledRowTakesNoTapAndClosesNothing() {
        var dismissed = 0
        var acted = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(true, { dismissed++ }) { WeaveMenuItem("Archive", { acted++ }, enabled = false) }
            }
        }
        compose.onNodeWithText("Archive").assertIsNotEnabled()
        compose.onNodeWithText("Archive").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(0, acted)
        assertEquals(0, dismissed)
        compose.onNodeWithText("Archive").assertExists()
    }

    /** Thirty rows in a short landscape window at 200 % text scroll inside the card, with the selected row in view. */
    @Test
    fun aLongMenuScrollsInsideTheCardWithTheSelectedRowInView() {
        compose.setWeaveContent(window = WeaveTestWidth.PhoneLandscape) {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                WeaveMenu(expanded = true, onDismiss = {}) {
                    repeat(30) { i -> WeaveMenuItem("Item " + i, {}, selected = i == 20) }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).assertExists()
        compose.onNodeWithText("Item 20").assertIsDisplayed()
        val window = WeaveTestWidth.PhoneLandscape
        val height = with(compose.density) { window.height.toPx() }.toInt()
        assertTrue("the card is taller than the window", compose.onNode(isPopup()).fetchSemanticsNode().size.height <= height)
    }

    /** A tap that lands while the menu is closing is not a choice. */
    @Test
    fun aTapWhileTheMenuClosesDoesNothing() {
        var open by mutableStateOf(true)
        var acted = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveMenu(open, { open = false }) { WeaveMenuItem("Rename", { acted++; open = false }) }
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Rename").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Rename").performClick()
        assertEquals(1, acted)
        compose.mainClock.advanceTimeBy(3_000)
        compose.mainClock.autoAdvance = true
    }

    /** Opening again while it closes keeps it open: the popup reverses instead of finishing. */
    @Test
    fun reopeningWhileClosingKeepsItOpen() {
        var open by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveMenu(open, { open = false }) { WeaveMenuItem("Rename", {}) } }
        }
        compose.mainClock.advanceTimeBy(1_000)
        open = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        open = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNode(isPopup()).assertExists()
        compose.mainClock.autoAdvance = true
    }

    /** An open menu with every kind of row, a divider and a section is read correctly by a screen reader. */
    @Test
    fun anOpenMenuPassesTheAccessibilityCheck() {
        compose.setWeaveContent {
            WeaveMenu(true, {}) {
                WeaveMenuItem("Rename", {}, icon = Weave.icons.edit, shortcut = "Ctrl+R")
                WeaveMenuItem("Sort by date", {}, selected = true, subtitle = "Newest first")
                WeaveMenuItem("Archive", {}, enabled = false)
                WeaveMenuDivider()
                WeaveMenuSection("More") { WeaveMenuItem("Share", {}) }
            }
        }
        compose.assertWeaveA11y()
    }

    /** Arrowing down a long menu brings each row into the card, not just the focus. */
    @Test
    fun arrowsKeepTheFocusedRowInView() {
        compose.setWeaveContent(window = WeaveTestWidth.PhoneLandscape) {
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalInputModeManager provides Device(InputMode.Keyboard),
            ) {
                WeaveMenu(expanded = true, onDismiss = {}) {
                    repeat(30) { i -> WeaveMenuItem("Item " + i, {}) }
                }
            }
        }
        compose.waitForIdle()
        val menu = compose.onNode(isPopup())
        repeat(20) { menu.performKeyInput { pressKey(Key.DirectionDown) } }
        compose.onNodeWithText("Item 19").assertIsDisplayed()
    }

    /** A 60-letter label never makes the card wider than the window, and takes two lines at most. */
    @Test
    fun aLongLabelStaysInsideTheWindowOnTwoLines() {
        val long = "M".repeat(60)
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenu(true, {}) { WeaveMenuItem(long, {}) } } }
        compose.waitForIdle()
        val popup = compose.onNode(isPopup()).fetchSemanticsNode()
        val screen = with(compose.density) { 360.dp.toPx() }.toInt()
        assertTrue("the popup is wider than the window", popup.size.width <= screen)
        val layout = textLayout(long)
        assertTrue("the label took " + layout.lineCount + " lines", layout.lineCount <= 2)
    }

    /** A setting in a menu that stays open ("Show completed") can be changed again without opening the menu anew. */
    @Test
    fun aRowThatKeepsTheMenuOpenWorksAgain() {
        var shown by mutableStateOf(false)
        var changes = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(true, {}) { WeaveMenuItem("Show completed", { shown = !shown; changes++ }, selected = shown) }
            }
        }
        repeat(3) {
            compose.onNodeWithText("Show completed").performClick()
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
        }
        assertEquals(3, changes)
    }

    /** A selected row is a visible step against the card in both modes, and only one step in light mode. */
    @Test
    fun selectedRowIsAVisibleStepAgainstTheCardInBothModes() {
        val grounds = mutableMapOf<String, Color>()
        val accents = mutableMapOf<String, Color>()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    for (mode in listOf(NorthstarMode.GeistLight, NorthstarMode.GeistDark)) {
                        NorthstarTheme(mode = mode, reduceMotion = true) {
                            grounds[mode.name] = Weave.colors.surfaceOverlay
                            accents[mode.name] = Weave.colors.accentSubtle
                            Box(Modifier.width(300.dp).background(Weave.colors.surfaceOverlay).padding(Weave.space.space1)) {
                                WeaveMenuItem("Sort by date", {}, modifier = Modifier.testTag("row-${mode.name}"), selected = true)
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        fun contrast(a: Color, b: Color): Double {
            val x = a.luminance().toDouble(); val y = b.luminance().toDouble()
            return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
        }
        val selected = mutableMapOf<String, Color>()
        for (mode in listOf(NorthstarMode.GeistLight, NorthstarMode.GeistDark)) {
            val map = compose.onNodeWithTag("row-${mode.name}").captureToImage().toPixelMap()
            // Bottom centre is inside the rounded highlight and clear of the label and check.
            selected[mode.name] = map[map.width / 2, map.height - 4]
            val ground = grounds.getValue(mode.name)
            val ratio = contrast(selected[mode.name]!!, ground)
            assertTrue("${mode.name}: selected ground $selected[${mode.name}] on $ground is only $ratio:1", ratio >= 1.15)
        }
        val light = selected.getValue("GeistLight")
        assertTrue("light highlight is one step lighter than accentSubtle: $light vs ${accents.getValue("GeistLight")}",
            light.luminance() > accents.getValue("GeistLight").luminance())
    }
}
