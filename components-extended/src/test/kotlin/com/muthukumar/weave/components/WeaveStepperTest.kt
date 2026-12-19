package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
        assertTrue("the stepper is no wider than before 4b: " + lowWidth.value, lowWidth.value <= 128f + 0.6f)
        val middle = highIncrease.left - highDecrease.right
        assertTrue("no extra gaps inside the stepper: " + middle.value, middle.value <= 32f + 0.8f)
    }

    @Test
    fun holdingAButtonStopsWhenTheListStartsToScroll() {
        var n by mutableStateOf(0)
        val listState = androidx.compose.foundation.lazy.LazyListState()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LazyColumn(Modifier.fillMaxWidth().height(260.dp).testTag("list"), state = listState) {
                    item { androidx.compose.foundation.layout.Spacer(Modifier.fillMaxWidth().height(80.dp)) }
                    item {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            WeaveStepper(n, { n = it }, Modifier.testTag("stepper"), range = 0..100)
                        }
                    }
                    items(20) { Box(Modifier.fillMaxWidth().height(64.dp)) }
                }
            }
        }
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val button = compose.onNode(hasContentDescription("Increase"))
        val bounds = button.getBoundsInRoot()
        val x = (bounds.left.value + bounds.right.value) / 2f
        val y = (bounds.top.value + bounds.bottom.value) / 2f
        compose.onNodeWithTag("list").performTouchInput { down(androidx.compose.ui.geometry.Offset(x, y)) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val beforeScroll = n
        assertTrue("holding already repeats before the scroll: " + beforeScroll, beforeScroll > 0)
        // Drag 40 dp up in small steps: the list scrolls under the finger and carries the button with it.
        repeat(10) { i ->
            compose.onNodeWithTag("list").performTouchInput {
                moveTo(androidx.compose.ui.geometry.Offset(x, y - (i + 1) * 4f), delayMillis = 16)
            }
            compose.mainClock.advanceTimeBy(16)
            compose.mainClock.advanceTimeByFrame()
        }
        assertTrue("the list scrolled under the finger: " + listState.firstVisibleItemScrollOffset, listState.firstVisibleItemScrollOffset > 0)
        val afterScroll = n
        compose.mainClock.advanceTimeBy(1_200)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("holding the scrolled button does not keep counting", afterScroll, n)
        assertTrue("the button stopped as the list started to scroll: before=$beforeScroll after=$afterScroll", afterScroll <= beforeScroll + 1)
        compose.onNodeWithTag("list").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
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
