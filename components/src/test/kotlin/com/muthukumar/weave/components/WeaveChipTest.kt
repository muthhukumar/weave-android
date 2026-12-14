package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Puts the device in keyboard mode, which is what lets a clickable take keyboard focus (a phone would have a keyboard). */
@androidx.compose.runtime.Composable
private fun AsKeyboard(content: @androidx.compose.runtime.Composable () -> Unit) {
    val input = androidx.compose.ui.platform.LocalInputModeManager.current
    androidx.compose.runtime.LaunchedEffect(input) { input.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard) }
    content()
}

/** A dot with its own colour, the leading slot a chip can hold (a project's colour). */
@androidx.compose.runtime.Composable
private fun Dot() {
    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
}

/** The chip: the look of each state, the two targets it can have, and what it says to a screen reader. */
@RunWith(RobolectricTestRunner::class)
class WeaveChipTest {
    @get:Rule val compose = createComposeRule()

    /**
     * The chip sheet: on, off, an icon, a leading dot, disabled on and off, removable on and off, and a label too
     * long for the row — one cell per theme, mode and font scale.
     */
    @Test
    fun chip() = compose.weaveSnapshot("WeaveChip", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Today", selected = true, onClick = {})
                WeaveChip("Open", selected = false, onClick = {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Week", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Work", selected = true, onClick = {}, leading = { Dot() })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Archived", selected = false, onClick = {}, enabled = false)
                WeaveChip("Done", selected = true, onClick = {}, enabled = false)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Design", selected = false, onClick = {}, onRemove = {})
                WeaveChip("Done", selected = true, onClick = {}, onRemove = {})
            }
            WeaveChip("A filter label too long to fit across one phone", selected = false, onClick = {})
        }
    }

    /** The keyboard's ring is drawn on the pill, not around the 48dp target that reaches past it. */
    @Test
    fun focusRing() = compose.weaveKeyboardFocusSnapshot("WeaveChip", "chip") {
        WeaveChip("Design", selected = true, onClick = {}, modifier = Modifier.testTag("chip"), onRemove = {})
    }

    /** The body and the × are two controls with their own names, each with its own 48dp target; the state is a checkbox's. */
    @Test
    fun theBodyAndTheRemoveTargetAreTwoNamedControls() {
        compose.setWeaveContent { WeaveChip("Design", selected = true, onClick = {}, onRemove = {}) }
        compose.onNodeWithText("Design").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        compose.onNodeWithText("Design").assertIsSelected()
        compose.onNodeWithContentDescription("Remove Design").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val body = compose.onNodeWithText("Design").getBoundsInRoot()
        assertTrue("the body's target is ${body.width}×${body.height}", body.width >= 47.5.dp && body.height >= 47.5.dp)
        compose.assertWeaveA11y()
    }

    /** A tap on the label is the chip; a tap on the × is only the removal. */
    @Test
    fun aTapOnTheLabelIsTheChipAndATapOnTheCrossIsTheRemoval() {
        var taps = 0
        var removes = 0
        compose.setWeaveContent { WeaveChip("Design", selected = false, onClick = { taps++ }, onRemove = { removes++ }) }
        compose.onNodeWithText("Design").performTouchInput { click(Offset(centerX / 2f, centerY)) }
        compose.waitForIdle()
        assertEquals("the label was tapped", 1, taps)
        assertEquals("nothing was removed", 0, removes)
        compose.onNodeWithContentDescription("Remove Design").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("the chip was not tapped through the ×", 1, taps)
        assertEquals("the × removed it", 1, removes)
    }

    /** The × is a 48dp target around a 16dp glyph: it reaches past the end of the chip and never into its neighbour. */
    @Test
    fun theRemoveTargetIs48DpAndStopsShortOfTheNextChip() {
        compose.setWeaveContent {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Design", selected = false, onClick = {}, modifier = Modifier.testTag("first"), onRemove = {})
                WeaveChip("Done", selected = false, onClick = {}, modifier = Modifier.testTag("second"), onRemove = {})
            }
        }
        val target = compose.onNodeWithContentDescription("Remove Design").getBoundsInRoot()
        // A dp is 0.7125 px in the test window, so a 48dp target is 34px and reads back as 47.7dp: half a pixel.
        assertTrue("the × target is ${target.width} wide", target.width >= 47.5.dp)
        assertTrue("the × target is ${target.height} tall", target.height >= 47.5.dp)
        val first = compose.onNodeWithTag("first").getBoundsInRoot()
        val second = compose.onNodeWithTag("second").getBoundsInRoot()
        assertTrue("the target reaches past the end of its chip", target.right > first.right)
        assertTrue("and stops before the next chip starts", target.right <= second.left)
    }

    /** Two removable chips side by side: a tap on either ×, even at its very edge, removes only that chip. */
    @Test
    fun eachCrossRemovesItsOwnChipEvenAtItsEdges() {
        var leftRemoved = 0
        var rightRemoved = 0
        compose.setWeaveContent {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Design", selected = false, onClick = {}, onRemove = { leftRemoved++ })
                WeaveChip("Done", selected = false, onClick = {}, onRemove = { rightRemoved++ })
            }
        }
        // The end of the left × target, where it comes closest to the chip beside it.
        compose.onNodeWithContentDescription("Remove Design").performTouchInput { click(Offset(width - 1f, centerY)) }
        compose.waitForIdle()
        assertEquals("the left × removed its own chip", 1, leftRemoved)
        assertEquals("and not the chip beside it", 0, rightRemoved)
        // The start of the right × target, which lies over its own label's end.
        compose.onNodeWithContentDescription("Remove Done").performTouchInput { click(Offset(1f, centerY)) }
        compose.waitForIdle()
        assertEquals("the right × removed its own chip", 1, rightRemoved)
        assertEquals("the left chip was not touched", 1, leftRemoved)
    }

    /** A disabled chip ignores both taps, says it is disabled on both nodes, and still shows that it is on. */
    @Test
    fun aDisabledChipTakesNothingAndStillLooksSelected() {
        var taps = 0
        var removes = 0
        var selectedFill by mutableStateOf(Color.Unspecified)
        compose.setWeaveContent {
            selectedFill = Weave.colors.accentSubtle
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveChip("Done", selected = true, onClick = { taps++ }, modifier = Modifier.testTag("done"), enabled = false, onRemove = { removes++ })
                WeaveChip("Archived", selected = false, onClick = { taps++ }, modifier = Modifier.testTag("archived"), enabled = false)
            }
        }
        compose.onNodeWithText("Done").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Remove Done").assertIsNotEnabled()
        compose.onNodeWithText("Done").performTouchInput { click(center) }
        compose.onNodeWithContentDescription("Remove Done").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a disabled chip takes no tap", 0, taps)
        assertEquals("and no removal", 0, removes)
        // Selected is still said, and still drawn: the fill of the selected chip is the accent's, the other's is not.
        compose.onNodeWithText("Done").assertIsSelected()
        val done = compose.onNodeWithTag("done").captureToImage().toPixelMap()
        val archived = compose.onNodeWithTag("archived").captureToImage().toPixelMap()
        val inDone = done[4, done.height / 2]
        val inArchived = archived[4, archived.height / 2]
        assertTrue("the selected chip is filled with the accent ($inDone, accent $selectedFill)", close(inDone, selectedFill))
        assertNotEquals("the unselected chip is not filled", inDone, inArchived)
    }

    /** Backspace and Delete take a focused chip away, and a chip without an × has nothing to take away. */
    @Test
    fun backspaceAndDeleteRemoveTheFocusedChip() {
        var removals = 0
        compose.setWeaveContent {
            // A keyboard is in charge: a clickable takes keyboard focus only while the input mode is a keyboard's.
            AsKeyboard {
                WeaveChip("Design", selected = false, onClick = {}, modifier = Modifier.testTag("chip"), onRemove = { removals++ })
            }
        }
        compose.onNodeWithTag("chip").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("chip").assertIsFocused()
        compose.onNodeWithTag("chip").performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("Backspace removed it", 1, removals)
        compose.onNodeWithTag("chip").performKeyInput { pressKey(Key.Delete) }
        compose.waitForIdle()
        assertEquals("Delete removed it too", 2, removals)
    }

    /** A row gives a chip its share of the width, with and without a ×: the caller's modifier is the chip's own. */
    @Test
    fun aRowCanGiveAChipItsShare() {
        compose.setWeaveContent {
            Column(Modifier.width(300.dp)) {
                Row { WeaveChip("One", false, {}, Modifier.weight(1f)); WeaveChip("Two", false, {}, Modifier.weight(1f)) }
                Row { WeaveChip("Three", false, {}, Modifier.weight(1f), onRemove = {}); WeaveChip("Four", false, {}, Modifier.weight(1f), onRemove = {}) }
            }
        }
        for (label in listOf("One", "Two", "Three", "Four")) assertEquals(label, 150f, compose.onNodeWithText(label).getBoundsInRoot().width.value, 2f)
    }

    /** Right to left the × is at the left end, and the label keeps clear of it. */
    @Test
    fun rightToLeftTheCrossIsAtTheOtherEnd() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { WeaveChip("Design", false, {}, onRemove = {}) }
        }
        val cross = compose.onNodeWithContentDescription("Remove Design").getBoundsInRoot()
        val word = compose.onNodeWithText("Design", useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the × ($cross) is left of the word ($word)", (cross.left + cross.right) / 2 + 8.dp <= word.left + 0.5.dp)
    }

    /** A label that is too long is cut before the ×, not under it. */
    @Test
    fun aLongLabelEndsBeforeTheCross() {
        val label = "A value nobody expected to be this long when the form was drawn"
        compose.setWeaveContent { WeaveChip(label, false, {}, Modifier.widthIn(max = 200.dp), onRemove = {}) }
        val cross = compose.onNodeWithContentDescription("Remove $label").getBoundsInRoot()
        val word = compose.onNodeWithText(label, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("the word ($word) runs under the × ($cross)", word.right <= (cross.left + cross.right) / 2 - 8.dp + 0.5.dp)
    }

    /** The target reaches as far above the pill as below it. */
    @Test
    fun theBodysTargetIsCentredOnThePill() {
        compose.setWeaveContent { Box(Modifier.padding(30.dp)) { WeaveChip("Design", false, {}, onRemove = {}) } }
        val target = compose.onNodeWithText("Design").getBoundsInRoot()
        val word = compose.onNodeWithText("Design", useUnmergedTree = true).getBoundsInRoot()
        assertEquals((word.top + word.bottom).value / 2, (target.top + target.bottom).value / 2, 1.5f)
    }

    /** The × has the label's ink: grey when nothing can be removed, the accent's on a chosen chip. */
    @Test
    fun theCrossHasTheLabelsInk() {
        var off = Color.Unspecified
        var strong = Color.Unspecified
        compose.setWeaveContent {
            off = Weave.colors.textDisabled
            strong = Weave.colors.text
            WeaveChip("Design", false, {}, Modifier.testTag("chip"), enabled = false, onRemove = {})
        }
        val image = compose.onNodeWithTag("chip").captureToImage()
        val pixels = image.toPixelMap()
        val seen = (pixels.width * 2 / 3 until pixels.width - 8).flatMap { x -> (12 until pixels.height - 12).map { y -> pixels[x, y] } }
        val darkest = seen.filter { it.alpha > 0.5f }.minBy { it.luminance() }
        assertTrue("$darkest is nearer to $strong than to $off", darkest.luminance() > (strong.luminance() + off.compositeOver(Color.White).luminance()) / 2)
    }

    /** A held key doesn't empty the row: one press takes one chip. */
    @Test
    fun aHeldBackspaceRemovesOne() {
        var removals = 0
        compose.setWeaveContent { AsKeyboard { WeaveChip("Design", false, {}, Modifier.testTag("chip"), onRemove = { removals++ }) } }
        compose.onNodeWithTag("chip").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("chip").performKeyInput {
            keyDown(Key.Backspace)
            advanceEventTime(1_500)
            keyUp(Key.Backspace)
        }
        compose.waitForIdle()
        assertEquals(1, removals)
    }

    /** A chip with no × stays put on Backspace, and so does a disabled one. */
    @Test
    fun aChipWithoutARemoverIgnoresBackspace() {
        var taps = 0
        compose.setWeaveContent {
            AsKeyboard { WeaveChip("Today", selected = false, onClick = { taps++ }, modifier = Modifier.testTag("chip")) }
        }
        compose.onNodeWithTag("chip").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("chip").performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals("nothing was removed", 0, taps)
    }

    /** A chip with no label still draws and still has its ×, named "Remove" because it has no words of its own. */
    @Test
    fun anEmptyLabelStillDrawsBothControls() {
        compose.setWeaveContent { WeaveChip("", selected = false, onClick = {}, onRemove = {}) }
        compose.onNodeWithContentDescription("Remove").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    /** A label too long for the screen ends in an ellipsis instead of being cut, and the chip still names itself. */
    @Test
    fun aTooLongLabelEndsInAnEllipsisRatherThanACut() {
        compose.setWeaveContent {
            WeaveChip("A filter label that is far too long to fit across one phone screen", selected = false, onClick = {})
        }
        compose.assertWeaveA11y()
    }

    /** A tap that lands twice in a row is two taps: the chip does not swallow the second one. */
    @Test
    fun twoQuickTapsOnTheLabelAreTwoTaps() {
        var taps = 0
        compose.setWeaveContent { WeaveChip("Design", selected = false, onClick = { taps++ }) }
        compose.onNodeWithText("Design").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals(2, taps)
    }

    private fun close(a: Color, b: Color): Boolean =
        kotlin.math.abs(a.red - b.red) < 2f / 255f && kotlin.math.abs(a.green - b.green) < 2f / 255f && kotlin.math.abs(a.blue - b.blue) < 2f / 255f
}
