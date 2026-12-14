package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.width
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveIconButtonPair: one ground, two half targets, and each half's own press, ring and hover. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconButtonPairTest {
    @get:Rule val compose = createComposeRule()

    /** Both halves live, then each of them off in turn: a disabled half stays in place, greyed. */
    @Test
    fun pair() = compose.weaveSnapshot("WeaveIconButtonPair", weaveVariants(TestThemes.all)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            WeaveIconButtonPair(
                WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
            )
            WeaveIconButtonPair(
                WeaveIconAction(Weave.icons.undo, "Undo", onClick = {}),
                WeaveIconAction(Weave.icons.redo, "Redo", onClick = {}, enabled = false),
            )
            WeaveIconButtonPair(
                WeaveIconAction(Weave.icons.undo, "Undo off", onClick = {}, enabled = false),
                WeaveIconAction(Weave.icons.redo, "Redo live", onClick = {}),
            )
        }
    }

    /** A disabled half keeps its place, greyed, and takes no tap; the other half still works. */
    @Test
    fun aDisabledHalfStaysInPlaceAndTakesNoTap() {
        var taps = 0
        compose.setWeaveContent {
            Box(Modifier.testTag("pair")) {
                WeaveIconButtonPair(
                    WeaveIconAction(Weave.icons.undo, "Undo", onClick = { taps++ }),
                    WeaveIconAction(Weave.icons.redo, "Redo", onClick = { taps++ }, enabled = false),
                )
            }
        }
        val first = compose.onNodeWithContentDescription("Undo").getBoundsInRoot()
        val second = compose.onNodeWithContentDescription("Redo").getBoundsInRoot()
        compose.onNodeWithContentDescription("Redo").performClick()
        assertEquals("the disabled half takes no tap", 0, taps)
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals("the live half still does", 1, taps)
        assertEquals(
            "the disabled half kept its place",
            first.width.value,
            compose.onNodeWithContentDescription("Undo").getBoundsInRoot().width.value,
            0.5f,
        )
        assertTrue("the second half is still its own target", second.width.value > 0f)
        compose.assertWeaveA11y()
    }

    /** The keyboard's ring on the second half, in every theme and mode, recorded into `snapshots/WeaveIconButtonPair_focus`. */
    @Test
    fun focusedHalf() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        val device = Device(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                WeaveTheme(theme, mode = mode, reduceMotion = true) {
                    Box(Modifier.testTag("root").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveIconButtonPair(
                            WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                            WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
                        )
                    }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            compose.onAllNodes(hasClickAction())[1].requestFocus()
            compose.waitForIdle()
            compose.onNodeWithTag("root").captureRoboImage(
                "src/test/snapshots/WeaveIconButtonPair_focus/${t.name}_${m.key}_keyboard.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

    /**
     * The keyboard's ring on one half is drawn inside that half: every pixel it lights is in the half that has focus,
     * never on the other one or on the divider.
     */
    @Test
    fun theFocusRingOfAHalfStaysInsideThatHalf() {
        val device = Device(InputMode.Touch)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.testTag("root").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveIconButtonPair(
                            WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                            WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val resting = image()
        val first = compose.onNodeWithContentDescription("Good").getBoundsInRoot()
        val second = compose.onNodeWithContentDescription("Bad").getBoundsInRoot()

        device.mode = InputMode.Keyboard
        compose.onAllNodes(hasClickAction())[1].requestFocus()
        compose.waitForIdle()
        val lit = litPixels(resting, image())
        assertTrue("the focused half draws a ring", lit.isNotEmpty())
        val scale = scale()
        val outside = lit.filter { (x, _) -> x <= second.left.value * scale }
        assertTrue("no ring pixel is on the first half: ${outside.size} of ${lit.size}", outside.isEmpty())
        assertTrue("the ring reaches its own half", lit.any { (x, _) -> x > first.right.value * scale })
    }

    /**
     * The pointer's hover layer belongs to the half under the pointer: moving onto the second half lights no pixel
     * of the first.
     */
    @Test
    fun theHoverLayerOfAHalfStaysInsideThatHalf() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.testTag("root").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveIconButtonPair(
                        WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                        WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
                    )
                }
            }
        }
        compose.waitForIdle()
        val resting = image()
        val second = compose.onNodeWithContentDescription("Bad").getBoundsInRoot()
        compose.onNodeWithContentDescription("Bad").performMouseInput { moveTo(Offset(center.x, center.y)) }
        compose.waitForIdle()
        val hovered = litPixels(resting, image())
        assertTrue("the pointer lights its own half", hovered.isNotEmpty())
        val scale = scale()
        val firstHalf = hovered.filter { (x, _) -> x < second.left.value * scale }
        assertTrue("no hover pixel is on the other half: ${firstHalf.size} of ${hovered.size}", firstHalf.isEmpty())
    }

    /** The input mode a test switches by hand, so a keyboard ring can be asked for without a keyboard. */
    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    private fun image(): PixelMap = compose.onNodeWithTag("root").captureToImage().toPixelMap()

    private fun scale(): Float = image().width / compose.onNodeWithTag("root").getBoundsInRoot().width.value

    /** The pixels that changed between two images: one half lighting up, and nothing else. */
    private fun litPixels(before: PixelMap, after: PixelMap): List<Pair<Float, Float>> = buildList {
        if (before.width != after.width || before.height != after.height) return@buildList
        for (x in 0 until after.width) {
            for (y in 0 until after.height) {
                if (before[x, y] != after[x, y]) add(x.toFloat() to y.toFloat())
            }
        }
    }

}