package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The keyboard focus ring, in every theme and mode, on each kind of control: one node draws it, in the shape a person
 * sees, and a touch takes it away. The images are recorded into `src/test/snapshots/WeaveFocusRing_*`.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveFocusRingTest {
    @get:Rule val compose = createComposeRule()

    /** The input mode, so a test can move between a keyboard and a finger. */
    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    private fun ringSnapshot(
        name: String,
        device: Device = Device(InputMode.Keyboard),
        focus: () -> SemanticsNodeInteraction,
        content: @Composable () -> Unit,
    ) {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                WeaveTheme(theme, mode = mode, reduceMotion = true) {
                    Box(Modifier.testTag(ROOT).background(Weave.colors.background).padding(Weave.space.space4)) { content() }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            focus().requestFocus()
            compose.waitForIdle()
            compose.onNodeWithTag(ROOT).captureRoboImage(
                "src/test/snapshots/$name/${t.name}_${m.key}_keyboard.png",
                roborazziOptions = WeaveRoborazziOptions,
            )
        }
    }

    @Test
    fun primaryButton() = ringSnapshot("WeaveFocusRing_buttonPrimary", focus = { compose.onNodeWithTag("b", useUnmergedTree = true) }) {
        WeaveButton("Save", {}, Modifier.testTag("b"))
    }

    @Test
    fun tonalButton() = ringSnapshot("WeaveFocusRing_buttonTonal", focus = { compose.onNodeWithTag("b", useUnmergedTree = true) }) {
        WeaveButton("Add to today", {}, Modifier.testTag("b"), kind = WeaveButtonKind.Tonal)
    }

    @Test
    fun quietButton() = ringSnapshot("WeaveFocusRing_buttonQuiet", focus = { compose.onNodeWithTag("b", useUnmergedTree = true) }) {
        WeaveButton("See all", {}, Modifier.testTag("b"), kind = WeaveButtonKind.Text)
    }

    @Test
    fun listRow() = ringSnapshot("WeaveFocusRing_listRow", focus = { compose.onNodeWithTag("row", useUnmergedTree = true) }) {
        WeaveListRow("Notifications", Modifier.testTag("row"), subtitle = "Daily summary at 9:00", onClick = {})
    }

    @Test
    fun chip() = ringSnapshot("WeaveFocusRing_chip", focus = { compose.onNodeWithTag("chip", useUnmergedTree = true) }) {
        WeaveChip("Work", selected = false, onClick = {}, modifier = Modifier.testTag("chip"))
    }

    @Test
    fun switch() = ringSnapshot("WeaveFocusRing_switch", focus = { compose.onAllNodes(hasClickAction())[0] }) {
        WeaveSwitch(true, {}, Modifier.testTag("switch"))
    }

    @Test
    fun tab() = ringSnapshot("WeaveFocusRing_tab", focus = { compose.onAllNodes(hasClickAction())[0] }) {
        WeaveTabs(listOf("Open", "Done"), "Open", {}, tab = { WeaveTab(it) })
    }

    @Test
    fun segment() = ringSnapshot("WeaveFocusRing_segment", focus = { compose.onAllNodes(hasClickAction())[1] }) {
        WeaveSegmented(listOf("Day", "Week", "Month"), "Week", {}, label = { it })
    }

    /** A finger's focus shows no ring: the images above are the keyboard's alone. */
    @Test
    fun aTouchTakesTheRingAway() {
        val device = Device(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                WeaveTheme(NorthstarTheme.definition, mode = NorthstarTheme.definition.defaultLight, reduceMotion = true) {
                    Box(Modifier.background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveButton("Save", {}, Modifier.testTag("b"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val resting = ringPixels()
        compose.onNodeWithTag("b", useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        val lit = ringPixels()
        assertTrue("the keyboard draws no ring ($lit pixels in the focus colour, $resting at rest)", lit > resting + 40)
        compose.runOnIdle { device.requestInputMode(InputMode.Touch) }
        compose.waitForIdle()
        assertEquals("a touch left the ring behind", resting, ringPixels())
    }

    private fun ringPixels(): Int {
        val ring = NorthstarTheme.definition.defaultLight.colors.focusRing
        val p: PixelMap = compose.onNodeWithTag("b", useUnmergedTree = true).captureToImage().toPixelMap()
        return (0 until p.width).sumOf { x -> (0 until p.height).count { y -> near(ring, p[x, y]) } }
    }

    private fun near(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Boolean =
        kotlin.math.abs(a.red - b.red) < 2.5f / 255f && kotlin.math.abs(a.green - b.green) < 2.5f / 255f && kotlin.math.abs(a.blue - b.blue) < 2.5f / 255f

    private companion object {
        const val ROOT = "weave-focus-ring"
    }
}
