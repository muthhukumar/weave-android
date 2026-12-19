package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The pickers: slider, stepper, day picker and swatches, and the slider's measured behaviour. */
@RunWith(RobolectricTestRunner::class)
class WeaveSliderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun pickers() = compose.weaveSnapshot("WeavePickers", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSlider(0.4f, {})
            WeaveStepper(3, {})
            WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {})
            WeaveSwatchPicker(
                listOf(
                    WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)),
                    WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent)),
                ),
                selected = 0,
                onSelect = {},
            )
        }
    }

    private fun Color.close(other: Color, tolerance: Float = 0.08f): Boolean =
        abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) <= tolerance

    private fun spanAt(map: PixelMap, x: Int, target: Color): Int {
        var first = -1
        var last = -1
        for (y in 0 until map.height) {
            if (map[x.coerceIn(0, map.width - 1), y].close(target)) {
                if (first < 0) first = y
                last = y
            }
        }
        return if (first < 0) 0 else last - first + 1
    }

    @Test
    fun theThumbFollowsTheFingerWithoutDelayAndGrowsOnHold() {
        var value by mutableFloatStateOf(0.5f)
        var accent = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                WeaveSlider(value, { value = it }, Modifier.testTag("slider"))
            }
        }
        compose.waitForIdle()
        val rest = compose.onNodeWithTag("slider").captureToImage().toPixelMap()
        val density = compose.onNodeWithTag("slider").fetchSemanticsNode().layoutInfo.density.density
        val restX = compose.onNodeWithTag("slider").fetchSemanticsNode().size.width / 2
        val restSpan = spanAt(rest, restX, accent)
        assertTrue("the resting thumb is drawn in the active colour (span " + restSpan + ")", restSpan > 5)

        compose.onNodeWithTag("slider").performTouchInput {
            down(Offset(width * 0.5f, height / 2f))
        }
        compose.waitForIdle()
        val held = compose.onNodeWithTag("slider").captureToImage().toPixelMap()
        val heldSpan = spanAt(held, restX, accent)
        assertTrue("holding the thumb grows it (" + restSpan + " -> " + heldSpan + ")", heldSpan > restSpan + 1)

        compose.onNodeWithTag("slider").performTouchInput {
            moveTo(Offset(width * 0.75f, height / 2f), delayMillis = 16)
        }
        // The callback has already heard the finger's place, before any snap animation could run.
        val caughtAt = value
        assertTrue("the value follows the finger at once: " + caughtAt, abs(caughtAt - 0.75f) < 0.03f)
        compose.waitForIdle()
        val moved = compose.onNodeWithTag("slider").captureToImage().toPixelMap()
        val rightMost = (0 until moved.width).lastOrNull { x ->
            (0 until moved.height).any { y -> moved[x, y].close(accent) }
        } ?: 0
        val expected = (moved.width - 2 * 9.6f * density) * 0.75f + 9.6f * density
        assertTrue("the thumb is drawn under the finger (right edge " + rightMost + ", expected centre " + expected + ")", rightMost > expected - 3f && rightMost < expected + 16f * density)
        compose.onNodeWithTag("slider").performTouchInput { up() }
        compose.waitForIdle()
    }

    @Test
    fun stepsSnapAndTickOncePerStop() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) { played += hapticFeedbackType }
        }
        var value by mutableFloatStateOf(0f)
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    WeaveSlider(value, { value = it }, Modifier.testTag("slider"), steps = 3)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("slider").performTouchInput {
            down(Offset(width * 0.05f, height / 2f))
            moveTo(Offset(width * 0.5f, height / 2f), delayMillis = 16)
            moveTo(Offset(width * 0.9f, height / 2f), delayMillis = 16)
            up()
        }
        compose.waitForIdle()
        val snapped = value * 4f
        assertEquals("the value sits on a stop, not between (value " + value + ")", snapped, Math.round(snapped).toFloat(), 0.001f)
        assertTrue("each crossed stop ticks: " + played, played.isNotEmpty())
        assertTrue(played.all { it == HapticFeedbackType.SegmentFrequentTick })
        val ticks = played.size
        val last = value
        compose.onNodeWithTag("slider").performTouchInput {
            down(Offset(width * 0.90f, height / 2f))
            moveTo(Offset(width * 0.95f, height / 2f), delayMillis = 16)
            up()
        }
        compose.waitForIdle()
        assertEquals("moving within one stop does not tick again", ticks, played.size)
        assertEquals(last, value, 0.001f)
    }

    @Test
    fun aVerticalDragScrollsTheListInsteadOfChangingTheValue() {
        var value by mutableFloatStateOf(0.4f)
        val scroll = androidx.compose.foundation.ScrollState(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.height(200.dp).verticalScroll(scroll)) {
                    Column(Modifier.height(400.dp), verticalArrangement = Arrangement.Top) {
                        WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"))
                    }
                    Column(Modifier.height(800.dp)) {}
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("slider").performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("the list scrolled (" + scroll.value + ")", scroll.value > 0)
        assertEquals("the slider ignored the vertical drag", 0.4f, value, 0.0001f)
    }

    @Test
    fun anExternalValueGlidesToItsStopWithoutAJump() {
        var value by mutableFloatStateOf(0f)
        var accent = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                WeaveSlider(value, { value = it }, Modifier.testTag("slider"))
            }
        }
        compose.mainClock.advanceTimeBy(100)
        fun thumbCenter(): Float {
            val map = compose.onNodeWithTag("slider").captureToImage().toPixelMap()
            val xs = (0 until map.width).filter { x -> (0 until map.height).any { y -> map[x, y].close(accent) } }
            return xs.maxOrNull()?.toFloat() ?: 0f
        }
        val atZero = thumbCenter()
        value = 1f
        compose.mainClock.advanceTimeByFrame()
        val first = thumbCenter()
        assertTrue("the first frame after the change is not already at the end (" + atZero + " -> " + first + ")", first < atZero + (atZero * 0.75f))
        var last = first
        var steps = 0
        repeat(90) {
            compose.mainClock.advanceTimeByFrame()
            val next = thumbCenter()
            if (next > last + 0.2f) steps++
            last = next
        }
        assertTrue("the thumb travels over several frames (" + steps + ")", steps >= 3)
        assertTrue("and rests near the end (" + last + " from " + atZero + ")", last > atZero * 0.95f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theScreenReaderGetsTheValueRangeAndDisabledState() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSlider(0.5f, {}, Modifier.testTag("slider"), valueRange = 0f..10f, steps = 4)
                WeaveSlider(0.5f, {}, Modifier.testTag("off"), enabled = false)
            }
        }
        val config = compose.onNodeWithTag("slider").fetchSemanticsNode().config
        val info = config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        assertEquals(0.5f, info?.current ?: -1f, 0.001f)
        assertEquals(0f, info?.range?.start ?: -1f, 0.001f)
        assertEquals(10f, info?.range?.endInclusive ?: -1f, 0.001f)
        assertEquals(4, info?.steps ?: -1)
        assertTrue(compose.onNodeWithTag("off").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) != null)
        assertFalse(compose.onNodeWithTag("slider").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) != null)
    }
}
