package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.platform.testTag
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The stepper stops at the ends of its range, keeps its button sizes, and repeats on a hold. */
@RunWith(RobolectricTestRunner::class)
class WeaveStepperTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun stepperStopsAtTheEndOfItsRange() {
        var n by mutableStateOf(0)
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveStepper(n, { n = it }, range = 0..1) } }
        compose.onNodeWithText("0").assertExists()
        compose.onNode(hasContentDescription("Decrease")).assertIsNotEnabled()
        compose.onNode(hasContentDescription("Increase")).performClick()
        compose.onNodeWithText("1").assertExists()
        compose.onNode(hasContentDescription("Increase")).assertIsNotEnabled()
        compose.onNode(hasContentDescription("Increase")).performClick()
        assertEquals(1, n)
    }

    @Test
    fun buttonsStayTheSameSizeAtTheLimits() {
        var n by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveStepper(n, { n = it }, Modifier.testTag("stepper"), range = 0..1)
            }
        }
        compose.waitForIdle()
        val lowDecrease = compose.onNode(hasContentDescription("Decrease")).getBoundsInRoot()
        val lowIncrease = compose.onNode(hasContentDescription("Increase")).getBoundsInRoot()
        val lowRow = compose.onNodeWithTag("stepper").getBoundsInRoot()
        val lowWidth = lowRow.right - lowRow.left
        n = 1
        compose.waitForIdle()
        val highDecrease = compose.onNode(hasContentDescription("Decrease")).getBoundsInRoot()
        val highIncrease = compose.onNode(hasContentDescription("Increase")).getBoundsInRoot()
        val highRow = compose.onNodeWithTag("stepper").getBoundsInRoot()
        val highWidth = highRow.right - highRow.left
        assertEquals("decrease keeps its size", (lowDecrease.right - lowDecrease.left).value, (highDecrease.right - highDecrease.left).value, 0.1f)
        assertEquals("increase keeps its size", (lowIncrease.right - lowIncrease.left).value, (highIncrease.right - highIncrease.left).value, 0.1f)
        assertEquals("buttons are finger tall", 48f, (lowDecrease.right - lowDecrease.left).value, 0.6f)
        assertEquals("buttons are finger tall", 48f, (lowDecrease.bottom - lowDecrease.top).value, 0.6f)
        assertEquals("the row does not change width at the limit", lowWidth.value, highWidth.value, 0.1f)
    }

    @Test
    fun holdingRepeatsSlowlyAtFirstThenFasterAndReleasingDoesNotClick() {
        var n by mutableStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveStepper(n, { n = it }, range = 0..50)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        val increase = compose.onNode(hasContentDescription("Increase"))
        increase.performTouchInput { down(center) }
        val changes = mutableListOf<Pair<Long, Int>>() // (time, value)
        var last = n
        var t = 0L
        while (t < 2_200L && changes.size < 6) {
            compose.mainClock.advanceTimeBy(20)
            t += 20
            if (n != last) {
                changes += t to n
                last = n
            }
        }
        increase.performTouchInput { up() }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("holding steps repeatedly: " + changes.map { it.second }, changes.size >= 4)
        val first = changes[0]
        val second = changes[1]
        val third = changes[2]
        assertTrue("the first repeat waits for the hold delay, not a tap: " + first.first, first.first >= 280)
        val firstGap = (second.first - first.first).toInt()
        val laterGap = (changes.last().first - changes[changes.lastIndex - 1].first).toInt()
        assertTrue("repeats start slowly ($firstGap ms) and then speed up ($laterGap ms)", firstGap > laterGap)
        assertTrue("the repeats are spaced slowly at first: $firstGap ms", firstGap >= 120)
        val released = n
        assertEquals("release adds no extra click after the repeats", released, changes.last().second)
    }
}
