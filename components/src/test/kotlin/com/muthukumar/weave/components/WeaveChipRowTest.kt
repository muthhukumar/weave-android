package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A dot with its own colour, the leading slot a chip can hold in a row too. */
@androidx.compose.runtime.Composable
private fun Dot() {
    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
}

/** Puts the device in keyboard mode, which is what lets a clickable take keyboard focus (a phone would have a keyboard). */
@androidx.compose.runtime.Composable
private fun AsKeyboard(content: @androidx.compose.runtime.Composable () -> Unit) {
    val input = LocalInputModeManager.current
    LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
    content()
}

/** The row's ground, so a picture can tell a chip from the space between two. */
private val GROUND = java.util.concurrent.atomic.AtomicReference(androidx.compose.ui.graphics.Color.Unspecified)

/** Whether the theme the row is in was built for reduced motion. */
private val REDUCED = java.util.concurrent.atomic.AtomicBoolean(false)

/** Taps a chip's own body: the start of its label, where its × target never reaches. */
private fun SemanticsNodeInteraction.tapTheChip() = performTouchInput { click(Offset(2f, centerY)) }


/** The chip row: the look of each kind of row, and how its chips move when one of them comes or goes. */
@RunWith(RobolectricTestRunner::class)
class WeaveChipRowTest {
    @get:Rule val compose = createComposeRule()

    /** The row sheet: one of many, several with a ×, an icon and a leading dot — one cell per theme, mode and font scale. */
    @Test
    fun chipRow() = compose.weaveSnapshot("WeaveChipRow", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveChipRow(singleChoice = true) {
                WeaveChip("All", selected = true, onClick = {})
                WeaveChip("Open", selected = false, onClick = {})
                WeaveChip("Done", selected = false, onClick = {})
            }
            WeaveChipRow {
                WeaveChip("Design", selected = true, onClick = {}, onRemove = {})
                WeaveChip("Home", selected = false, onClick = {}, onRemove = {})
                WeaveChip("Archived", selected = false, onClick = {}, enabled = false, onRemove = {})
            }
            WeaveChipRow {
                WeaveChip("Week", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Work", selected = true, onClick = {}, leading = { Dot() })
            }
        }
    }

    /** A row that is first shown is already settled: no chip slides in or opens. */
    @Test
    fun nothingMovesWhenTheRowFirstAppears() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            GROUND.set(Weave.colors.background)
            REDUCED.set(Weave.motion.reduced)
            WeaveChipRow(Modifier.testTag("row")) {
                WeaveChip("Design", selected = false, onClick = {})
                WeaveChip("Home", selected = false, onClick = {})
                WeaveChip("Ship", selected = false, onClick = {})
            }
        }
        val lefts = List(10) {
            compose.mainClock.advanceTimeByFrame()
            lastChipLeft()
        }
        assertTrue("a chip was drawn", lefts.last() > 0)
        assertEquals("the row never moved: $lefts", 1, lefts.distinct().size)
    }

    /** A chip that leaves takes its width and the gap after it at once, and the chips after it glide into the space. */
    @Test
    fun theRowGlidesWhenAChipIsRemoved() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            GROUND.set(Weave.colors.background)
            WeaveChipRow(Modifier.testTag("row")) {
                chips.forEach { label ->
                    key(label) {
                        WeaveChip(label, selected = false, onClick = {}, onRemove = { chips = chips - label })
                    }
                }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val before = lastChipLeft()
        compose.runOnIdle { chips = chips - "Home" }
        val lefts = List(40) {
            compose.mainClock.advanceTimeByFrame()
            lastChipLeft()
        }
        assertEquals("one chip went", listOf("Design", "Ship"), chips)
        assertTrue("the last chip glided, through ${lefts.distinct().size} places: $lefts", lefts.distinct().size > 4)
        assertTrue("it moved towards the start: $before -> ${lefts.last()}", lefts.last() < before)
        assertEquals("and came to rest: ${lefts.takeLast(5)}", 1, lefts.takeLast(5).distinct().size)
    }

    /** The chip that left is gone from the row: it takes no tap and holds no place. */
    @Test
    fun theChipThatLeftTakesNoTaps() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        var taps = 0
        compose.setWeaveContent {
            WeaveChipRow {
                chips.forEach { label ->
                    key(label) {
                        WeaveChip(label, selected = false, onClick = { taps++ }, onRemove = { chips = chips - label })
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Remove Home").performTouchInput { click(center) }
        compose.waitForIdle()
        compose.onNodeWithText("Home").assertDoesNotExist()
        // What sits where it was is the chip after it now: a tap there is that chip's, never the one that left.
        compose.onNodeWithText("Ship").tapTheChip()
        compose.waitForIdle()
        assertEquals("only the chip that is there was tapped", 1, taps)
    }

    /** Two quick taps on one × remove one chip, not two. */
    @Test
    fun twoQuickTapsOnACrossRemoveOneChip() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        compose.setWeaveContent {
            WeaveChipRow {
                chips.forEach { label ->
                    key(label) { WeaveChip(label, selected = false, onClick = {}, onRemove = { chips = chips - label }) }
                }
            }
        }
        compose.onNodeWithContentDescription("Remove Home").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("one chip went", listOf("Design", "Ship"), chips)
        compose.onNodeWithText("Design").assertExists()
        compose.onNodeWithText("Ship").assertExists()
    }

    /** Removing the chip that was chosen leaves none lit, and the row still chooses. */
    @Test
    fun removingTheChosenChipLeavesNoneLitAndTheRowStillChooses() {
        var chips by mutableStateOf(listOf("All", "Open", "Done"))
        var picked by mutableStateOf<String?>("All")
        compose.setWeaveContent {
            WeaveChipRow(singleChoice = true) {
                chips.forEach { label ->
                    key(label) {
                        WeaveChip(
                            label,
                            selected = picked == label,
                            onClick = { picked = label },
                            onRemove = {
                                chips = chips - label
                                if (picked == label) picked = null
                            },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Open").tapTheChip()
        compose.waitForIdle()
        compose.onNodeWithText("Open").assertIsSelected()
        compose.onNodeWithText("All").assertIsNotSelected()
        compose.onNodeWithContentDescription("Remove Open").performTouchInput { click(center) }
        compose.waitForIdle()
        compose.onNodeWithText("All").assertIsNotSelected()
        compose.onNodeWithText("Done").assertIsNotSelected()
        compose.onNodeWithText("Done").tapTheChip()
        compose.waitForIdle()
        compose.onNodeWithText("Done").assertIsSelected()
    }

    /** A chip added at the start of a scrolled row does not move the row under the person's finger. */
    @Test
    fun addingAChipAtTheStartKeepsTheScrollOffset() {
        var chips by mutableStateOf(listOf("Design system", "Home renovation", "Shipping soon", "Reading list", "Later today"))
        compose.setWeaveContent {
            WeaveChipRow(Modifier.testTag("row")) {
                chips.forEach { label -> key(label) { WeaveChip(label, selected = false, onClick = {}) } }
            }
        }
        compose.onNodeWithTag("row").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        val scrolled = scrollOffset()
        assertTrue("the row scrolled: $scrolled", scrolled > 0f)
        chips = listOf("Backlog") + chips
        compose.waitForIdle()
        assertEquals("the row stayed where it was", scrolled, scrollOffset())
        compose.onNodeWithText("Backlog").assertExists()
    }

    /** A chip added at the start glides the chips after it, rather than jumping them across. */
    @Test
    fun aChipAddedAtTheStartGlidesTheOthers() {
        var chips by mutableStateOf(listOf("Design", "Home"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            GROUND.set(Weave.colors.background)
            WeaveChipRow(Modifier.testTag("row")) {
                chips.forEach { label -> key(label) { WeaveChip(label, selected = false, onClick = {}) } }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val before = lastChipLeft()
        compose.runOnIdle { chips = listOf("Backlog today") + chips }
        val lefts = List(40) {
            compose.mainClock.advanceTimeByFrame()
            lastChipLeft()
        }
        assertTrue("the chips glided, through ${lefts.distinct().size} places: $lefts", lefts.distinct().size > 4)
        assertTrue("they moved towards the end: $before -> ${lefts.last()}", lefts.last() > before)
    }

    /** A second change while the row is still gliding picks up from what is on screen: nothing jumps back. */
    @Test
    fun aChangeInTheMiddleOfTheGlideDoesNotJump() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship", "Done"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            GROUND.set(Weave.colors.background)
            WeaveChipRow(Modifier.testTag("row")) {
                chips.forEach { label ->
                    key(label) {
                        WeaveChip(label, selected = false, onClick = {}, onRemove = { chips = chips - label })
                    }
                }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithContentDescription("Remove Design").performTouchInput { click(center) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val midway = lastChipLeft()
        compose.onNodeWithContentDescription("Remove Home").performTouchInput { click(center) }
        compose.mainClock.advanceTimeByFrame()
        val after = lastChipLeft()
        assertTrue("the chip kept going from where it was ($midway -> $after), never back", after <= midway)
        assertTrue("and it did not jump: $midway -> $after", midway - after < 40)
        compose.mainClock.advanceTimeBy(2_000)
        val settled = lastChipLeft()
        compose.mainClock.advanceTimeBy(500)
        assertEquals("it came to rest", settled, lastChipLeft())
    }

    /** With reduce motion the row is where it belongs on the first frame after a change. */
    @Test
    fun theRowSnapsUnderReduceMotion() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            GROUND.set(Weave.colors.background)
            WeaveChipRow(Modifier.testTag("row")) {
                chips.forEach { label ->
                    key(label) {
                        WeaveChip(label, selected = false, onClick = {}, onRemove = { chips = chips - label })
                    }
                }
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val before = lastChipLeft()
        compose.onNodeWithContentDescription("Remove Home").performTouchInput { click(center) }
        // With reduce motion there is one step, not a glide: nothing between the old place and the new one.
        val lefts = List(10) {
            compose.mainClock.advanceTimeByFrame()
            lastChipLeft()
        }
        assertEquals("one chip went", listOf("Design", "Ship"), chips)
        assertEquals("it is home from the frame after the change: $lefts", 1, lefts.drop(1).distinct().size)
        assertTrue("and it did move: $before -> ${lefts.last()}", lefts.last() < before)
    }

    /** Backspace removes the focused chip, and the keyboard's focus goes to the chip after it, or before it at the end. */
    @Test
    fun backspaceRemovesTheFocusedChipAndTheFocusGoesNextDoor() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        compose.setWeaveContent {
            AsKeyboard {
                WeaveChipRow {
                    chips.forEach { label ->
                        key(label) {
                            WeaveChip(
                                label,
                                selected = false,
                                onClick = {},
                                modifier = Modifier.testTag(label),
                                onRemove = { chips = chips - label },
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithTag("Home").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("Home").assertIsFocused()
        compose.onNodeWithTag("Home").performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("Home went", listOf("Design", "Ship"), chips)
        compose.onNodeWithTag("Ship").assertIsFocused()
        compose.onNodeWithTag("Ship").performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("Ship went, and Design is left", listOf("Design"), chips)
        compose.onNodeWithTag("Design").assertIsFocused()
    }

    /** The next chip is the next one a person sees, also when it joined the row later. */
    @Test
    fun theFocusFollowsTheOrderOnScreen() {
        var chips by mutableStateOf(listOf("Design", "Ship"))
        compose.setWeaveContent {
            AsKeyboard {
                WeaveChipRow {
                    chips.forEach { label -> key(label) { WeaveChip(label, false, {}, Modifier.testTag(label), onRemove = { chips = chips - label }) } }
                }
            }
        }
        chips = listOf("New", "Design", "Ship")
        compose.waitForIdle()
        compose.onNodeWithTag("New").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("New").performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals(listOf("Design", "Ship"), chips)
        compose.onNodeWithTag("Design").assertIsFocused()
    }

    /** With [WeaveForEach], as the KDoc says, the row ends where it belongs: no hole, the normal gap. */
    @Test
    fun aChipRemovedThroughWeaveForEachLeavesNoHole() {
        var chips by mutableStateOf(listOf("Design", "Home", "Ship"))
        compose.setWeaveContent { WeaveChipRow { WeaveForEach(chips, key = { it }) { WeaveChip(it, false, {}, Modifier.testTag(it), onRemove = {}) } } }
        val start = compose.onNodeWithTag("Design").getBoundsInRoot().left
        chips = listOf("Home", "Ship")
        compose.waitForIdle()
        assertEquals(start.value, compose.onNodeWithTag("Home").getBoundsInRoot().left.value, 1f)
    }

    /** The first chip of the row reads first, and right to left the last one does: the row is laid out in reading order. */
    @Test
    fun rightToLeftPutsTheFirstChipOnTheRight() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveChipRow {
                    WeaveChip("Design", selected = false, onClick = {})
                    WeaveChip("Home", selected = false, onClick = {})
                }
            }
        }
        val design = compose.onNodeWithText("Design").fetchSemanticsNode().boundsInRoot
        val home = compose.onNodeWithText("Home").fetchSemanticsNode().boundsInRoot
        assertTrue("the first chip is on the right in RTL", design.left > home.left)
    }

    /** Every kind of row passes the accessibility check: both controls of a removable chip, each with its own name. */
    @Test
    fun theRowsPassTheAccessibilityCheck() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChipRow(singleChoice = true) {
                    WeaveChip("All", selected = true, onClick = {})
                    WeaveChip("Open", selected = false, onClick = {})
                }
                WeaveChipRow {
                    WeaveChip("Design", selected = true, onClick = {}, onRemove = {})
                    WeaveChip("Home", selected = false, onClick = {}, enabled = false, onRemove = {})
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** The left edge of the last chip in the row's picture: the last stretch of columns that is not bare ground. */
    private fun lastChipLeft(): Int {
        val map = compose.onNodeWithTag("row").captureToImage().toPixelMap()
        val ground = GROUND.get()
        var start = -1
        var last = -1
        for (x in 0 until map.width) {
            val painted = (0 until map.height).any { y ->
                val pixel = map[x, y]
                kotlin.math.abs(pixel.red - ground.red) > 0.02f || kotlin.math.abs(pixel.green - ground.green) > 0.02f || kotlin.math.abs(pixel.blue - ground.blue) > 0.02f
            }
            if (painted) {
                if (start < 0) start = x
            } else if (start >= 0) {
                last = start
                start = -1
            }
        }
        return if (start >= 0) start else last
    }

    private fun scrollOffset(): Float {
        val range = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange]
        return range.value()
    }
}
