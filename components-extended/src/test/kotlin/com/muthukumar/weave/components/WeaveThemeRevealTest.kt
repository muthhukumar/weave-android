package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The theme reveal applies the change once and cleans up. */
@RunWith(RobolectricTestRunner::class)
class WeaveThemeRevealTest {
    @get:Rule val compose = createComposeRule()

    /** Both looks are visible mid-reveal, in each direction, so the circle and the crisp change can be reviewed. */
    @Test
    fun revealMidwayShowsTheOldLookOutsideTheCircleAndTheNewLookInside() {
        val modes = TestThemes.default.modes
        val light = modes.first { !it.isDark }
        val dark = modes.first { it.isDark }
        var mode by mutableStateOf(light)
        var generation by mutableIntStateOf(0)
        var stateRef: WeaveThemeRevealState? = null
        lateinit var scope: CoroutineScope
        compose.mainClock.autoAdvance = false
        compose.setContent {
            scope = rememberCoroutineScope()
            key(generation) {
                val state = rememberWeaveThemeRevealState()
                stateRef = state
                WeaveTheme(TestThemes.default, mode = mode, reduceMotion = false, animateColors = false) {
                    WeaveThemeReveal(state, Modifier.fillMaxSize().testTag("frame")) {
                        Column(
                            Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4),
                            verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
                        ) {
                            WeaveText("Settings", style = Weave.type.headline)
                            WeaveCard {
                                WeaveText("Appearance", style = Weave.type.titleSmall)
                                WeaveText("Follows the system", style = Weave.type.body, color = Weave.colors.textSecondary)
                            }
                            WeaveCard {
                                WeaveText("Notifications", style = Weave.type.titleSmall)
                                WeaveText("Daily at 9:00", style = Weave.type.body, color = Weave.colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        for ((name, from, to) in listOf(
            Triple("LightToDark", light, dark),
            Triple("DarkToLight", dark, light),
        )) {
            mode = from
            generation++
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeByFrame()
            repeat(3) {
                compose.mainClock.advanceTimeByFrame()
                compose.onNodeWithTag("frame").captureToImage()
            }
            val job = compose.runOnUiThread {
                scope.launch {
                    stateRef!!.reveal(Offset(300f, 140f)) { mode = to }
                }
            }
            var tries = 0
            while (stateRef!!.snapshot == null && tries < 40) {
                compose.mainClock.advanceTimeByFrame()
                compose.onNodeWithTag("frame").captureToImage()
                tries++
            }
            assertNotNull("the old look is captured for " + name, stateRef!!.snapshot)
            compose.mainClock.advanceTimeBy(110)
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("frame").captureRoboImage(
                "src/test/snapshots/WeaveThemeReveal/northstar_reveal" + name + ".png",
                WeaveRoborazziOptions,
            )
            compose.mainClock.advanceTimeBy(2_000)
            var waited = 0
            while (!job.isCompleted && waited < 30) {
                compose.mainClock.advanceTimeByFrame()
                waited++
            }
            assertTrue("the reveal finishes for " + name, job.isCompleted)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** The reveal captures the old look, applies the change once, and ends with nothing drawn over the new one. */
    @Test
    fun themeRevealAppliesTheChangeAndCleansUp() {
        val state = WeaveThemeRevealState()
        var label by mutableStateOf("Light")
        var changes = 0
        lateinit var scope: CoroutineScope
        compose.setContent {
            scope = rememberCoroutineScope()
            NorthstarTheme { WeaveThemeReveal(state) { WeaveText(label) } }
        }
        compose.waitForIdle()
        val done = compose.runOnUiThread { scope.async { state.reveal(Offset.Zero) { label = "Dark"; changes++ } } }
        compose.waitUntil(5_000) { done.isCompleted }
        assertEquals(1, changes)
        compose.onNodeWithText("Dark").assertExists()
        assertEquals(null, state.snapshot)
        assertEquals(false, state.capturing)
    }
}
