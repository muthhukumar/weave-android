package com.muthukumar.weave

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** Layer 0: the focus ring and the hover layer — when they show, who draws them, and what they cost. */
@RunWith(RobolectricTestRunner::class)
class WeaveHoverFocusTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition
    private val c = theme.defaultLight.colors

    /**
     * The input mode as the pointer and the keyboard take turns over it. The platform's own manager only lets a test ask
     * for a keyboard, so the test provides one it can move both ways.
     */
    private class Device(start: InputMode = InputMode.Touch) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
        fun touch() = apply { mode = InputMode.Touch }
        fun keyboard() = apply { mode = InputMode.Keyboard }
    }

    /** [pointer] true forces a pointer, false a finger alone, and null leaves the real window to say. */
    @Composable
    private fun Themed(pointer: Boolean? = false, device: Device = Device(InputMode.Touch), content: @Composable () -> Unit) {
        val window = pointer?.let { WeaveWindow(WeaveWidthClass.Compact, WeaveHeightClass.Expanded, 411.dp, 891.dp, pointer = it, keyboard = true) }
        CompositionLocalProvider(LocalForcedWeaveWindow provides window, LocalInputModeManager provides device) {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = false, content = content)
        }
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) < 2.5f / 255f && abs(a.green - b.green) < 2.5f / 255f && abs(a.blue - b.blue) < 2.5f / 255f

    /** [ink] painted at [alpha] over [ground], as the canvas composites it. */
    private fun over(ink: Color, ground: Color, alpha: Float): Color = Color(
        red = ink.red * alpha + ground.red * (1f - alpha),
        green = ink.green * alpha + ground.green * (1f - alpha),
        blue = ink.blue * alpha + ground.blue * (1f - alpha),
        alpha = 1f,
    )

    @Test
    fun aKeyboardFocusDrawsTheRingOnTheBorder() {
        val device = Device()
        compose.setContent {
            Themed(device = device) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.waitForIdle()
        assertTrue("a resting surface has no ring", close(c.surface, pixels("s")[0, 60]))
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("s").assertIsFocused()
        val p = pixels("s")
        assertTrue("the ring is not drawn: ${p[0, 60]} wanted ${c.focusRing}", close(c.focusRing, p[0, 60]))
        assertTrue("the ring is wider than stroke.focus", close(c.surface, p[4, 60]))
        assertTrue("the ring filled the surface", close(c.surface, p[60, 60]))
    }

    /**
     * The ring is only for the keyboard: a touch hides it again (and, in Compose, takes the focus with it), and the
     * keyboard brings it back. The mode is read while drawing, so the ring can never be left over from the input that
     * focus arrived on.
     */
    @Test
    fun aTouchHidesTheRingAKeyboardShows() {
        val device = Device()
        compose.setContent {
            Themed(device = device) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.waitForIdle()
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("s").assertIsFocused()
        assertTrue("the keyboard did not show the ring", close(c.focusRing, pixels("s")[0, 60]))
        // A finger on the screen hides it.
        compose.runOnIdle { device.touch() }
        compose.waitForIdle()
        compose.onNodeWithTag("s").assertIsNotFocused()
        assertTrue("the ring stayed after a touch", !close(c.focusRing, pixels("s")[0, 60]))
        assertTrue("something else took the border's place", close(c.surface, pixels("s")[0, 60]))
        // The keyboard again: focus from it draws the ring once more.
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        assertTrue("the ring did not come back for the keyboard", close(c.focusRing, pixels("s")[0, 60]))
    }

    /** Every surface draws its own ring, whatever its indication: NoRipple draws no press, but it is still focusable. */
    @Test
    fun aNoRippleSurfaceDrawsTheRingToo() {
        val device = Device()
        compose.setContent {
            Themed(device = device) {
                WeaveSurface(WeaveAction.Select(true, {}, Role.Tab), WeaveIndication.NoRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        assertTrue("a NoRipple surface has no ring", close(c.focusRing, pixels("s")[0, 60]))
    }

    /** And so does the overload whose colours are already animated frame by frame (a selection, a group). */
    @Test
    fun theDrivenColourSurfaceDrawsTheRingToo() {
        val device = Device()
        compose.setContent {
            Themed(device = device) {
                WeaveSurface(
                    WeaveAction.Click({}), WeaveIndication.NoRipple, androidx.compose.ui.graphics.ColorProducer { c.surface },
                    modifier = Modifier.size(120.dp).testTag("s"),
                ) {}
            }
        }
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        assertTrue("the driven-colour surface has no ring", close(c.focusRing, pixels("s")[0, 60]))
        assertTrue("the ring filled the surface", close(c.surface, pixels("s")[60, 60]))
    }

    @Test
    fun hoverShowsOnlyWithAPointer() {
        compose.setContent {
            Themed(pointer = false) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertTrue("a hover layer without a pointer", close(c.surface, pixels("s")[60, 60]))
    }

    @Test
    fun aPointerHoverTintsTheGroundWithTheInk() {
        compose.setContent {
            Themed(pointer = true) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertTrue("the hover layer is not the ink at ${Weave.opacity.hover}", close(over(c.text, c.surface, Weave.opacity.hover), pixels("s")[60, 60]))
        compose.onNodeWithTag("s").performMouseInput { exit() }
        compose.waitForIdle()
        assertTrue("the hover did not fade when the pointer left", close(c.surface, pixels("s")[60, 60]))
    }

    @Test
    fun aFingerTakesTheHoverAway() {
        compose.setContent {
            Themed(pointer = null) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertTrue("no hover to begin with", close(over(c.text, c.surface, Weave.opacity.hover), pixels("s")[60, 60]))
        compose.onNodeWithTag("s").performTouchInput { down(center); up() }
        compose.waitForIdle()
        assertTrue("the hover stayed under a finger", close(c.surface, pixels("s")[60, 60]))
    }

    @Test
    fun aSurfaceShownAgainUnderThePointerHasOneHoverLayerNotTwo() {
        var shown by mutableStateOf(true)
        compose.setContent {
            Themed(pointer = true) {
                Box(Modifier.size(160.dp)) {
                    if (shown) {
                        WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertTrue("no hover to begin with", close(over(c.text, c.surface, Weave.opacity.hover), pixels("s")[60, 60]))
        shown = false
        compose.waitForIdle()
        shown = true
        compose.waitForIdle()
        // Its own layer, taken from the pointer now: not one left over from the surface that went away.
        assertTrue("the new surface stacked a stale hover layer", close(over(c.text, c.surface, Weave.opacity.hover), pixels("s")[60, 60]))
    }

    /**
     * The interaction source has no replay: an effect that restarts for a pointer or a theme change loses the event
     * that arrives with it, and a layer can stay for good. It is collected once, for the source, and the rest is read
     * as it is now.
     */
    @Test
    fun theInteractionCollectorSurvivesAPointerAndAThemeChange() {
        val device = Device()
        var reduce by androidx.compose.runtime.mutableStateOf(false)
        lateinit var visuals: FocusVisuals
        compose.setContent {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = reduce) {
                CompositionLocalProvider(LocalInputModeManager provides device) {
                    visuals = rememberFocusVisuals(remember { MutableInteractionSource() })
                    WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {}
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertEquals("the mouse started the collection again", 1, visuals.collections)
        reduce = true
        compose.waitForIdle()
        compose.runOnIdle { device.keyboard() }
        compose.waitForIdle()
        assertEquals("a theme or input change started it again", 1, visuals.collections)
    }

    /** Nothing the pointer or the keyboard does may recompose what a surface holds. */
    @Stable
    private class Counter {
        var count = 0
    }

    @Test
    fun focusAndHoverRedrawWithoutRecomposingTheContent() {
        val device = Device()
        val counter = Counter()
        compose.setContent {
            Themed(pointer = true, device = device) {
                WeaveSurface(WeaveAction.Click({}), WeaveIndication.TonalRipple, Modifier.size(120.dp).testTag("s"), ground = c.surface) {
                    counter.count++
                    Box(Modifier.size(20.dp))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("s").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        compose.runOnIdle { device.keyboard() }
        compose.onNodeWithTag("s").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("s").performTouchInput { down(center); up() }
        compose.waitForIdle()
        assertEquals("the content recomposed for focus or hover", 1, counter.count)
    }
}
