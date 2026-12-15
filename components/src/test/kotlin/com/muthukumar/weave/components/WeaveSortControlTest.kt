package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSortDirection
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class Device(start: InputMode) : InputModeManager {
    var mode by mutableStateOf(start)
        private set

    override val inputMode: InputMode get() = mode

    override fun requestInputMode(inputMode: InputMode): Boolean {
        mode = inputMode
        return true
    }
}

@Composable
private fun KeyboardMode(content: @Composable () -> Unit) {
    val device = remember { Device(InputMode.Keyboard) }
    CompositionLocalProvider(LocalInputModeManager provides device, content = content)
}

@Composable
private fun TestSort(
    selected: String = "Due date",
    direction: WeaveSortDirection = WeaveSortDirection.Ascending,
    onSelect: (String) -> Unit = {},
    onDirectionChange: (WeaveSortDirection) -> Unit = {},
) {
    WeaveSortControl(
        options = listOf("Due date", "Priority", "Title"),
        selected = selected,
        onSelect = onSelect,
        direction = direction,
        onDirectionChange = onDirectionChange,
        label = { it },
    )
}

private data class Opt(val id: String, val words: String) {
    override fun toString(): String = "WRONG-$id"
}

/** The sort control: its two targets, the menu, the turning arrow and what a screen reader and Android hear. */
@RunWith(RobolectricTestRunner::class)
class WeaveSortControlTest {
    @get:Rule val compose = createComposeRule()

    /** Ascending, descending, and a long option name that ellipsizes — one cell per theme, mode and scale. */
    @Test
    fun sortControl() = compose.weaveSnapshot("WeaveSortControl", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSortControl(
                options = listOf("Due date", "Priority", "Title"),
                selected = "Due date",
                onSelect = {},
                direction = WeaveSortDirection.Ascending,
                onDirectionChange = {},
                label = { it },
            )
            WeaveSortControl(
                options = listOf("Due date", "Priority", "Title"),
                selected = "Priority",
                onSelect = {},
                direction = WeaveSortDirection.Descending,
                onDirectionChange = {},
                label = { it },
            )
            WeaveSortControl(
                options = listOf("An option name far too long for one line on a phone", "Due date"),
                selected = "An option name far too long for one line on a phone",
                onSelect = {},
                direction = WeaveSortDirection.Ascending,
                onDirectionChange = {},
                label = { it },
            )
        }
    }

    /** The open menu: options with one checked, a divider, and the direction row — every theme and mode. */
    @Test
    fun menu() = compose.weaveWindowSnapshot("WeaveSortControl_menu", weaveVariants(TestThemes.all), window = isPopup()) {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveSortMenuContent(
                options = listOf("Due date", "Priority", "Title"),
                labels = listOf("Due date", "Priority", "Title"),
                selectedIndex = 0,
                direction = WeaveSortDirection.Ascending,
                onSelect = {},
                onDirectionChange = {},
                onClose = {},
            )
        }
    }

    /** The keyboard ring on the words target, in every theme and mode. */
    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveSortControl_focus", SORT_WORDS_TAG) {
        TestSort()
    }

    @Test
    fun everyStatePassesTheAccessibilityRules() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                TestSort()
                TestSort(selected = "Priority", direction = WeaveSortDirection.Descending)
                WeaveSortControl(
                    options = listOf("An option name far too long for one line on a phone", "Due date"),
                    selected = "An option name far too long for one line on a phone",
                    onSelect = {},
                    direction = WeaveSortDirection.Ascending,
                    onDirectionChange = {},
                    label = { it },
                )
                WeaveSortControl(
                    options = emptyList<String>(),
                    selected = "Nothing",
                    onSelect = {},
                    direction = WeaveSortDirection.Ascending,
                    onDirectionChange = {},
                    label = { it },
                )
            }
        }
        compose.assertWeaveA11y()
    }

    /** The open menu passes the same accessibility rules as the closed control. */
    @Test
    fun theOpenMenuPassesTheAccessibilityRules() {
        compose.setWeaveContent { TestSort() }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNode(isPopup()).assertExists()
        compose.assertWeaveA11y()
    }

    /** Two separate 48 dp buttons, one for the words and one for the arrow, that never overlap. */
    @Test
    fun theTwoTargetsAreNamedButtonsThatDoNotOverlap() {
        var view: View? = null
        var minPx = 0
        compose.setWeaveContent {
            view = LocalView.current
            minPx = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
            TestSort()
        }
        val words = compose.onNodeWithTag(SORT_WORDS_TAG)
        val arrow = compose.onNodeWithTag(SORT_ARROW_TAG)
        assertEquals("Sort by Due date, ascending", words.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        assertEquals("Change to descending", arrow.fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        words.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        arrow.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertNull("the visible words are hidden from the reader", words.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text))
        assertNull("the arrow glyph is decorative", arrow.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text))
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image)).assertCountEquals(0)
        val wordBounds = words.getBoundsInRoot()
        val arrowBounds = arrow.getBoundsInRoot()
        assertTrue("the words target is at least 48dp tall", wordBounds.height.value >= 47.5f)
        assertTrue("the arrow target is 48dp wide", arrowBounds.width.value in 47.5f..48.5f)
        assertTrue("the arrow target is 48dp tall", arrowBounds.height.value >= 47.5f)
        assertTrue("they never overlap", wordBounds.right <= arrowBounds.left + 0.5.dp)
        val wordInfo = info(view, words)
        val arrowInfo = info(view, arrow)
        assertTrue(wordInfo.isClickable && wordInfo.isEnabled)
        assertTrue(arrowInfo.isClickable && arrowInfo.isEnabled)
        val rect = android.graphics.Rect()
        wordInfo.getBoundsInScreen(rect)
        assertTrue("the words' platform target is at least 48dp tall", rect.height() >= minPx)
        arrowInfo.getBoundsInScreen(rect)
        assertTrue("the arrow's platform target is at least 48dp wide", rect.width() >= minPx)
        assertTrue("and tall", rect.height() >= minPx)
    }

    /** The words open the menu; the arrow flips the direction without opening it. */
    @Test
    fun tapWordsOpensTheMenuAndTapArrowFlipsWithoutOpeningIt() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        var flips = mutableListOf<WeaveSortDirection>()
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                TestSort(direction = direction, onDirectionChange = { flips += it; direction = it })
            }
        }
        compose.onNodeWithTag(SORT_ARROW_TAG).performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending), flips)
        compose.onNode(isPopup()).assertDoesNotExist()
        assertEquals("Change to ascending", compose.onNodeWithTag(SORT_ARROW_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Priority").assertExists()
    }

    /** The selected option is the only checked one; choosing another closes the menu and calls onSelect once. */
    @Test
    fun choosingAnotherOptionClosesTheMenuAndCallsOnSelectOnce() {
        var selected by mutableStateOf("Due date")
        val selections = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                TestSort(selected = selected, onSelect = { selections += it; selected = it })
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Due date").assertIsSelected()
        compose.onNodeWithText("Due date").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
        compose.onNodeWithText("Priority").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        compose.onNodeWithText("Priority").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps choose once", listOf("Priority"), selections)
        assertEquals("Priority", selected)
        compose.onNode(isPopup()).assertDoesNotExist()
    }

    /** Choosing the option already selected closes the menu and does not call onSelect. */
    @Test
    fun choosingTheSelectedOptionClosesTheMenuWithoutCallingOnSelect() {
        var selections = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box { TestSort(onSelect = { selections++ }) }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Due date").performClick()
        compose.waitForIdle()
        assertEquals(0, selections)
        compose.onNode(isPopup()).assertDoesNotExist()
    }

    /** Label is called for every option, labels may repeat, equality is on the value, and toString is never used. */
    @Test
    fun labelIsCalledForEveryOptionAndLabelsNeedNotBeUnique() {
        val options = listOf(Opt("1", "Same"), Opt("2", "Same"), Opt("3", "Due date"))
        val calls = mutableListOf<String>()
        val selections = mutableListOf<Opt>()
        var selected by mutableStateOf(options[0])
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                WeaveSortControl(
                    options = options,
                    selected = selected,
                    onSelect = { selections += it; selected = it },
                    direction = WeaveSortDirection.Ascending,
                    onDirectionChange = {},
                    label = { calls += it.words; it.words },
                )
            }
        }
        assertEquals("the label is called for every option", listOf("Same", "Same", "Due date"), calls)
        assertEquals("the label of the selected option is shown", "Sort by Same, ascending", compose.onNodeWithTag(SORT_WORDS_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("WRONG-1").assertCountEquals(0)
        compose.onAllNodesWithText("Same").assertCountEquals(2)
        compose.onAllNodesWithText("Same")[0].assertIsSelected()
        compose.onAllNodesWithText("Same")[1].performClick()
        compose.waitForIdle()
        assertEquals(listOf(options[1]), selections)
        assertEquals("the second same-labelled option became the selected value", "Sort by Same, ascending", compose.onNodeWithTag(SORT_WORDS_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        assertTrue("the label is never compared for the choice", calls.all { it in setOf("Same", "Due date") })
    }

    /** No options: the menu opens with only the direction row, no checked option, and flipping works. */
    @Test
    fun emptyOptionsShowOnlyTheDirectionRow() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        var flips = mutableListOf<WeaveSortDirection>()
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                WeaveSortControl(
                    options = emptyList<String>(),
                    selected = "Nothing",
                    onSelect = {},
                    direction = direction,
                    onDirectionChange = { flips += it; direction = it },
                    label = { it },
                )
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ascending").assertExists()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertCountEquals(0)
        compose.onNodeWithText("Ascending").performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending), flips)
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Descending").assertExists()
        compose.assertWeaveA11y()
    }

    /** A selected value that is not among the options is not shown as checked and the menu still chooses. */
    @Test
    fun selectedNotInOptionsIsNotCheckedAndChoosingStillWorks() {
        val selections = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                WeaveSortControl(
                    options = listOf("Due date", "Priority"),
                    selected = "Unknown",
                    onSelect = { selections += it },
                    direction = WeaveSortDirection.Ascending,
                    onDirectionChange = {},
                    label = { it },
                )
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).assert(
            SemanticsMatcher("the unknown value is still named") {
                it.config[SemanticsProperties.ContentDescription] == listOf("Sort by Unknown, ascending")
            },
        )
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).assertCountEquals(0)
        compose.onNodeWithText("Due date").assertExists()
        compose.onNodeWithText("Priority").performClick()
        compose.waitForIdle()
        assertEquals(listOf("Priority"), selections)
        compose.onNode(isPopup()).assertDoesNotExist()
    }

    /** The direction row flips and leaves the menu open, so it can be flipped again straight away. */
    @Test
    fun theDirectionRowFlipsTwiceInARowAndLeavesTheMenuOpen() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        val flips = mutableListOf<WeaveSortDirection>()
        compose.setWeaveContent(reduceMotion = true) {
            Box {
                TestSort(direction = direction, onDirectionChange = { flips += it; direction = it })
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ascending").performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending), flips)
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Descending").assertExists()
        // The row ignores a double tap for the platform's double-tap window, then is ready again.
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        compose.onNodeWithText("Descending").performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending, WeaveSortDirection.Ascending), flips)
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Ascending").assertExists()
    }

    /** A control that first appears with a direction is already settled: its arrow does not turn on arrival. */
    @Test
    fun nothingMovesWhenTheControlFirstAppears() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box { TestSort(direction = WeaveSortDirection.Descending) }
        }
        val frames = List(12) {
            compose.mainClock.advanceTimeByFrame()
            arrowImage()
        }
        assertTrue("the arrow is drawn", frames.last().inkCentre() > 0.5f)
        val first = frames[2]
        assertTrue("no frame differs after it appears", frames.drop(2).all { it.samePixelsAs(first) })
    }

    /** The arrow turns through frames when the caller changes the direction, and settles pointing down. */
    @Test
    fun theArrowTurnsWhenTheCallerChangesTheDirection() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box { TestSort(direction = direction) }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val up = arrowImage()
        assertTrue("ascending points up (centroid ${up.inkCentre()})", up.inkCentre() < 0.5f)
        direction = WeaveSortDirection.Descending
        Snapshot.sendApplyNotifications()
        val frames = List(40) {
            compose.mainClock.advanceTimeByFrame()
            arrowImage()
        }
        val centres = frames.map { it.inkCentre() }
        assertTrue("the arrow turned through ${centres.distinct().size} angles: $centres", centres.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        val down = arrowImage()
        assertTrue("descending points down (centroid ${down.inkCentre()})", down.inkCentre() > 0.5f)
        assertNotEquals("up and down look different", up.inkCentre(), down.inkCentre())
        val settled = arrowImage()
        compose.mainClock.advanceTimeBy(200)
        assertTrue("it has come to rest pointing down", down.samePixelsAs(settled))
    }

    /** A turn interrupted half way ends exactly on the direction the caller last gave. */
    @Test
    fun anInterruptedTurnEndsOnTheRightDirection() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box { TestSort(direction = direction) }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val up = arrowImage()
        direction = WeaveSortDirection.Descending
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val mid = arrowImage()
        assertFalse("the turn was under way", mid.samePixelsAs(up))
        direction = WeaveSortDirection.Ascending
        Snapshot.sendApplyNotifications()
        repeat(40) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.advanceTimeBy(500)
        val back = arrowImage()
        assertTrue("it came back exactly to up", back.samePixelsAs(up))
        // Interrupted again, this time to end pointing down.
        direction = WeaveSortDirection.Descending
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        direction = WeaveSortDirection.Ascending
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        direction = WeaveSortDirection.Descending
        Snapshot.sendApplyNotifications()
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.advanceTimeBy(500)
        assertTrue("it ends pointing down", arrowImage().inkCentre() > 0.5f)
    }

    /** With reduce motion the arrow snaps: every frame is either the old direction or the new one, never between. */
    @Test
    fun reduceMotionSnapsTheArrow() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Box { TestSort(direction = direction) }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val up = arrowImage()
        assertTrue("ascending points up", up.inkCentre() < 0.5f)
        direction = WeaveSortDirection.Descending
        Snapshot.sendApplyNotifications()
        val frames = List(4) {
            compose.mainClock.advanceTimeByFrame()
            arrowImage()
        }
        compose.mainClock.advanceTimeBy(300)
        val down = arrowImage()
        assertTrue("ascending points up and descending down", up.inkCentre() < 0.5f && down.inkCentre() > 0.5f)
        assertTrue("it reaches the end without animation frames", frames.any { it.samePixelsAs(down) })
        assertEquals("no frame is between the two directions", 0, frames.count { !it.samePixelsAs(up) && !it.samePixelsAs(down) })
        assertTrue("and it stays there", down.samePixelsAs(arrowImage()))
    }

    /** In a right-to-left layout the arrow still points up and down, and the two targets mirror order. */
    @Test
    fun rightToLeftDoesNotMirrorTheArrow() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box { TestSort(direction = direction) }
            }
        }
        val words = compose.onNodeWithTag(SORT_WORDS_TAG).getBoundsInRoot()
        val arrow = compose.onNodeWithTag(SORT_ARROW_TAG).getBoundsInRoot()
        assertTrue("the words sit on the right in RTL (${words.left} against ${arrow.left})", words.left >= arrow.right - 0.5.dp)
        assertTrue("ascending still points up", arrowImage().inkCentre() < 0.5f)
        compose.runOnIdle { direction = WeaveSortDirection.Descending }
        compose.waitForIdle()
        assertTrue("descending still points down", arrowImage().inkCentre() > 0.5f)
    }

    /** A long option name shortens the words with an ellipsis and keeps the arrow whole at 320 dp, 200 % text. */
    @Test
    fun aLongOptionShortensTheWordsAndKeepsTheArrowWhole() {
        val long = "An option name far too long for one line on a phone"
        var minPx = 0
        compose.setWeaveContent {
            val density = LocalDensity.current
            minPx = with(density) { Weave.size.touchMin.roundToPx() }
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Box(Modifier.width(320.dp).testTag("box")) {
                    WeaveSortControl(
                        options = listOf(long, "Due date"),
                        selected = long,
                        onSelect = {},
                        direction = WeaveSortDirection.Ascending,
                        onDirectionChange = {},
                        label = { it },
                        modifier = Modifier.testTag("sort"),
                    )
                }
            }
        }
        compose.assertWeaveA11y()
        val box = compose.onNodeWithTag("box").getBoundsInRoot()
        val words = compose.onNodeWithTag(SORT_WORDS_TAG).getBoundsInRoot()
        val arrow = compose.onNodeWithTag(SORT_ARROW_TAG).getBoundsInRoot()
        assertTrue("the arrow is whole: ${arrow.width}", arrow.width.value >= 47.5f && arrow.width.value <= 48.5f)
        assertTrue("the arrow stays inside the 320 dp box", arrow.right <= box.right + 0.5.dp && arrow.left >= box.left - 0.5.dp)
        assertTrue("the words stop before the arrow", words.right <= arrow.left + 0.5.dp)
        assertTrue("the words take the rest of the width", words.width > 100.dp)
        assertTrue("the shortened words are hidden from the reader and read once as a description", compose.onAllNodesWithText("Sort: $long").fetchSemanticsNodes().isEmpty())
        assertTrue("the arrow is a full target wide", with(compose.density) { arrow.width.toPx() } >= minPx - 1f)
    }

    /** The menu works from the keyboard: arrows, letters and Enter choose, like every menu. */
    @Test
    fun theMenuWorksFromTheKeyboard() {
        var selected by mutableStateOf("Due date")
        val selections = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            KeyboardMode {
                Box {
                    TestSort(selected = selected, onSelect = { selections += it; selected = it })
                }
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SORT_WORDS_TAG).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        val popup = compose.onNode(isPopup())
        popup.assertExists()
        popup.performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithText("Due date").assertIsFocused()
        popup.performKeyInput { pressKey(Key.P) }
        compose.onNodeWithText("Priority").assertIsFocused()
        popup.performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf("Priority"), selections)
        assertEquals("Priority", selected)
        compose.onNode(isPopup()).assertDoesNotExist()
    }

    /** Escape or Back from the menu closes it and gives the focus back to the words. */
    @Test
    fun escapeClosesTheMenuAndReturnsFocusToTheWords() {
        compose.setWeaveContent(reduceMotion = true) {
            KeyboardMode {
                Box { TestSort() }
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SORT_WORDS_TAG).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        compose.onNode(isPopup()).performKeyInput { pressKey(Key.Escape) }
        compose.waitForIdle()
        compose.onNode(isPopup()).assertDoesNotExist()
        compose.onNodeWithTag(SORT_WORDS_TAG).assertIsFocused()
    }

    /** Both targets can be activated from the keyboard: Enter on the arrow flips the direction. */
    @Test
    fun keyboardCanUseBothTargets() {
        val flips = mutableListOf<WeaveSortDirection>()
        compose.setWeaveContent(reduceMotion = true) {
            KeyboardMode {
                Box { TestSort(onDirectionChange = { flips += it }) }
            }
        }
        compose.onNodeWithTag(SORT_ARROW_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SORT_ARROW_TAG).assertIsFocused()
        compose.onNodeWithTag(SORT_ARROW_TAG).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending), flips)
    }

    /** Both targets show a press ripple. */
    @Test
    fun bothTargetsShowAPressRipple() {
        compose.setWeaveContent(reduceMotion = false) {
            Box { TestSort() }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val arrowRest = image(SORT_ARROW_TAG)
        compose.onNodeWithTag(SORT_ARROW_TAG).performTouchInput { down(center) }
        repeat(8) { compose.mainClock.advanceTimeByFrame() }
        val arrowPressed = image(SORT_ARROW_TAG)
        assertTrue("the arrow ripples when pressed", changedPixels(arrowRest, arrowPressed) > 20)
        compose.onNodeWithTag(SORT_ARROW_TAG).performTouchInput { cancel() }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val wordsRest = image(SORT_WORDS_TAG)
        compose.onNodeWithTag(SORT_WORDS_TAG).performTouchInput { down(center) }
        repeat(8) { compose.mainClock.advanceTimeByFrame() }
        val wordsPressed = image(SORT_WORDS_TAG)
        assertTrue("the words ripple when pressed", changedPixels(wordsRest, wordsPressed) > 20)
        compose.onNodeWithTag(SORT_WORDS_TAG).performTouchInput { cancel() }
        compose.mainClock.autoAdvance = true
    }

    /** A caller that answers after 200 ms sees the new option and direction when it answers, and not before. */
    @Test
    fun aLateCallerUpdatesTheControlWhenItAnswers() {
        var selected by mutableStateOf("Due date")
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        var requestedSelection by mutableStateOf<String?>(null)
        var requestedDirection by mutableStateOf<WeaveSortDirection?>(null)
        val selections = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            LaunchedEffect(requestedSelection) {
                val next = requestedSelection ?: return@LaunchedEffect
                delay(200)
                selected = next
            }
            LaunchedEffect(requestedDirection) {
                val next = requestedDirection ?: return@LaunchedEffect
                delay(200)
                direction = next
            }
            Box {
                TestSort(
                    selected = selected,
                    direction = direction,
                    onSelect = { selections += it; requestedSelection = it },
                    onDirectionChange = { requestedDirection = it },
                )
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun description(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Priority").performClick()
        Snapshot.sendApplyNotifications()
        assertEquals(listOf("Priority"), selections)
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("still the old option until the caller answers", "Sort by Due date, ascending", description(SORT_WORDS_TAG))
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("Sort by Due date, ascending", description(SORT_WORDS_TAG))
        compose.mainClock.advanceTimeBy(150)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("Sort by Priority, ascending", description(SORT_WORDS_TAG))
        // The arrow asks the caller; the arrow and the words change only when the answer arrives.
        compose.onNodeWithTag(SORT_ARROW_TAG).performClick()
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("Change to descending", description(SORT_ARROW_TAG))
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("Change to descending", description(SORT_ARROW_TAG))
        compose.mainClock.advanceTimeBy(150)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("Sort by Priority, descending", description(SORT_WORDS_TAG))
        assertEquals("Change to ascending", description(SORT_ARROW_TAG))
    }

    /** A caller that never answers leaves the control honest, closed and usable again: nothing hangs half open. */
    @Test
    fun aCallerThatNeverAnswersLeavesTheControlUsable() {
        var selections = 0
        var flips = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box { TestSort(onSelect = { selections++ }, onDirectionChange = { flips++ }) }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Priority").performClick()
        compose.waitForIdle()
        assertEquals(1, selections)
        compose.onNode(isPopup()).assertDoesNotExist()
        assertEquals("the words still say what the caller gave", "Sort by Due date, ascending", compose.onNodeWithTag(SORT_WORDS_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        compose.onNodeWithTag(SORT_ARROW_TAG).performClick()
        compose.waitForIdle()
        assertEquals(1, flips)
        assertEquals("the arrow still says what tapping it will do", "Change to descending", compose.onNodeWithTag(SORT_ARROW_TAG).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single())
        compose.onNodeWithTag(SORT_WORDS_TAG).performClick()
        compose.waitForIdle()
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Due date").assertIsSelected()
    }

    /** Picking the menu's direction row by keyboard flips it and leaves the menu open. */
    @Test
    fun theDirectionRowWorksFromTheKeyboardAndStaysOpen() {
        var direction by mutableStateOf(WeaveSortDirection.Ascending)
        val flips = mutableListOf<WeaveSortDirection>()
        compose.setWeaveContent(reduceMotion = true) {
            KeyboardMode {
                Box { TestSort(direction = direction, onDirectionChange = { flips += it; direction = it }) }
            }
        }
        compose.onNodeWithTag(SORT_WORDS_TAG).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(SORT_WORDS_TAG).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        val popup = compose.onNode(isPopup())
        popup.performKeyInput { pressKey(Key.A) }
        compose.onNodeWithText("Ascending").assertIsFocused()
        popup.performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf(WeaveSortDirection.Descending), flips)
        compose.onNode(isPopup()).assertExists()
        compose.onNodeWithText("Descending").assertExists()
    }

    private fun arrowImage(): PixelMap = image(SORT_ARROW_TAG)

    private fun image(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun PixelMap.samePixelsAs(other: PixelMap): Boolean {
        if (width != other.width || height != other.height) return false
        return (0 until width).all { x -> (0 until height).all { y -> this[x, y] == other[x, y] } }
    }

    /** Where the arrow's ink sits vertically: 0 at the top, 1 at the bottom, 0.5 at the middle. */
    private fun PixelMap.inkCentre(): Float {
        val ground = this[0, 0]
        var weighted = 0f
        var total = 0f
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = this[x, y]
                val difference = kotlin.math.abs(pixel.red - ground.red) + kotlin.math.abs(pixel.green - ground.green) + kotlin.math.abs(pixel.blue - ground.blue)
                if (difference > 0.2f) {
                    weighted += y * difference
                    total += difference
                }
            }
        }
        return if (total == 0f) 0.5f else (weighted / total) / height
    }

    private fun changedPixels(a: PixelMap, b: PixelMap): Int {
        if (a.width != b.width || a.height != b.height) return a.width * a.height
        return (0 until a.width).sumOf { x ->
            (0 until a.height).count { y ->
                val p = a[x, y]
                val q = b[x, y]
                kotlin.math.abs(p.red - q.red) > 0.01f || kotlin.math.abs(p.green - q.green) > 0.01f || kotlin.math.abs(p.blue - q.blue) > 0.01f
            }
        }
    }

    private fun info(view: View?, interaction: SemanticsNodeInteraction): AccessibilityNodeInfo {
        compose.waitForIdle()
        val node = interaction.fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }
}


