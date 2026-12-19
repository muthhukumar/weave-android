package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    /** The horizontal centre of the round thumb and its vertical chord at that centre. */
    private fun thumbMetrics(map: PixelMap, target: Color, heightPx: Float): Pair<Float, Int>? {
        val counts = IntArray(map.width) { x ->
            (0 until map.height).count { y -> map[x, y].close(target, 0.12f) }
        }
        val lineThickness = heightPx * Weave.metrics.sliderThumbRatio / 2.5f * 2f
        val threshold = max(2, (lineThickness * 1.12f).toInt())
        val columns = (0 until map.width).filter { counts[it] > threshold }
        if (columns.isEmpty()) return null
        val centre = (columns.first() + columns.last()) / 2f
        val chord = columns.maxOf { counts[it] }
        return centre to chord
    }

    private fun thumbCenterX(map: PixelMap, accent: Color, heightPx: Float): Float =
        thumbMetrics(map, accent, heightPx)?.first ?: error("no thumb found")

    @Test
    fun theThumbFollowsTheFingerWithoutDelayAndGrowsOnHold() {
        var value by mutableFloatStateOf(0.5f)
        var accent = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"))
                }
            }
        }
        compose.mainClock.autoAdvance = false
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        val slider = compose.onNodeWithTag("slider")
        val heightPx = slider.fetchSemanticsNode().size.height.toFloat()
        val rest = slider.captureToImage().toPixelMap()
        val restMetrics = thumbMetrics(rest, accent, heightPx)!!
        assertTrue("the resting thumb is drawn in the active colour (chord " + restMetrics.second + ")", restMetrics.second > 5)

        slider.performTouchInput { down(Offset(width * 0.5f, height / 2f)) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.advanceTimeByFrame()
        val early = thumbMetrics(slider.captureToImage().toPixelMap(), accent, heightPx)!!
        assertTrue("touching down does not grow the thumb before a hold or horizontal drag: " + restMetrics.second + " -> " + early.second, early.second <= restMetrics.second + 1)

        compose.mainClock.advanceTimeBy(800)
        compose.mainClock.advanceTimeByFrame()
        val held = thumbMetrics(slider.captureToImage().toPixelMap(), accent, heightPx)!!
        assertTrue("holding past the tap delay grows it (" + restMetrics.second + " -> " + held.second + ")", held.second > restMetrics.second + 1)

        slider.performTouchInput {
            moveTo(Offset(width * 0.75f, height / 2f), delayMillis = 16)
        }
        val caughtAt = value
        assertTrue("the value follows the finger at once: " + caughtAt, abs(caughtAt - 0.75f) < 0.03f)
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        val moved = slider.captureToImage().toPixelMap()
        val widthPx = slider.fetchSemanticsNode().size.width.toFloat()
        val baseR = heightPx * Weave.metrics.sliderThumbRatio
        val expected = baseR * 1.24f + (widthPx - 2f * baseR * 1.24f) * caughtAt
        val centre = thumbMetrics(moved, accent, heightPx)!!.first
        assertTrue("the thumb is drawn under the finger (centre " + centre + ", expected " + expected + ")", abs(centre - expected) <= 1.5f)
        slider.performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun theThumbMeetsTheFingerAtFiveFiftyAndNinetyFivePercent() {
        var value by mutableFloatStateOf(0.5f)
        var accent = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"))
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("slider")
        val widthPx = node.fetchSemanticsNode().size.width.toFloat()
        val heightPx = node.fetchSemanticsNode().size.height.toFloat()
        val baseR = heightPx * Weave.metrics.sliderThumbRatio
        val edge = baseR * 1.24f
        val travel = widthPx - 2f * edge
        for (fraction in listOf(0.05f, 0.5f, 0.95f)) {
            value = 0.5f
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            val targetX = edge + travel * fraction
            node.performTouchInput {
                down(Offset(width * 0.5f, height / 2f))
                moveTo(Offset(targetX, height / 2f), delayMillis = 16)
                up()
            }
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
            assertEquals("the value maps through the same inset formula at " + fraction, fraction, value, 0.003f)
            val centre = thumbCenterX(node.captureToImage().toPixelMap(), accent, heightPx)
            assertEquals("the thumb centre meets the finger at " + fraction, targetX, centre, 1f)
        }
    }

    @Test
    fun sliderMirrorsDrawingAndTouchInRightToLeftLayout() {
        var value by mutableFloatStateOf(0f)
        var accent = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("slider")
        val widthPx = node.fetchSemanticsNode().size.width.toFloat()
        val heightPx = node.fetchSemanticsNode().size.height.toFloat()
        val baseR = heightPx * Weave.metrics.sliderThumbRatio
        val edge = baseR * 1.24f
        val travel = widthPx - 2f * edge
        val zeroCentre = thumbCenterX(node.captureToImage().toPixelMap(), accent, heightPx)
        assertEquals("the minimum sits on the right in RTL", widthPx - edge, zeroCentre, 1.5f)

        val targetX = edge + travel * 0.90f // value 0.1: position 0.9 from the left
        node.performTouchInput {
            down(Offset(width * 0.5f, height / 2f))
            moveTo(Offset(targetX, height / 2f), delayMillis = 16)
            up()
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals("touch mapping is mirrored in RTL", 0.1f, value, 0.003f)
        val centre = thumbCenterX(node.captureToImage().toPixelMap(), accent, heightPx)
        assertEquals("the thumb follows the finger in RTL", targetX, centre, 1f)
    }

    @Test
    fun disablingWhileDraggingReleasesTheGrow() {
        var enabled by mutableStateOf(true)
        var value by mutableFloatStateOf(0.5f)
        var accent = Color.Unspecified
        var disabledInk = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                accent = Weave.colors.accent
                disabledInk = Weave.colors.textDisabled
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveSlider(value, { value = it }, Modifier.fillMaxWidth().testTag("slider"), enabled = enabled)
                }
            }
        }
        compose.waitForIdle()
        val node = compose.onNodeWithTag("slider")
        val heightPx = node.fetchSemanticsNode().size.height.toFloat()
        val restChord = thumbMetrics(node.captureToImage().toPixelMap(), accent, heightPx)!!.second
        node.performTouchInput { down(Offset(width * 0.5f, height / 2f)) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(50)
        node.performTouchInput { moveTo(Offset(width * 0.65f, height / 2f), delayMillis = 16) }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        assertTrue("the horizontal drag moved the value: " + value, value > 0.55f)
        val grown = thumbMetrics(node.captureToImage().toPixelMap(), accent, heightPx)!!.second
        assertTrue("horizontal dragging grows the thumb: $restChord -> $grown", grown > restChord + 1)

        enabled = false
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        val after = thumbMetrics(node.captureToImage().toPixelMap(), disabledInk, heightPx)
        assertTrue("cancelling the gesture by disabling resets dragging and the thumb's size: $grown -> ${after?.second}", after != null && after.second <= restChord + 1)
        node.performTouchInput { up() }
        compose.waitForIdle()
    }

    @Test
    fun disabledSliderHidesSetProgressAndEnabledSetProgressSnapsToSteps() {
        var value by mutableFloatStateOf(0f)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSlider(value, { value = it }, Modifier.testTag("slider"), valueRange = 0f..10f, steps = 3)
                WeaveSlider(0.5f, {}, Modifier.testTag("off"), enabled = false)
            }
        }
        compose.waitForIdle()
        val off = compose.onNodeWithTag("off").fetchSemanticsNode()
        assertTrue("the disabled slider is disabled", off.config.getOrNull(SemanticsProperties.Disabled) != null)
        assertNull("a disabled slider offers no setProgress", off.config.getOrNull(SemanticsActions.SetProgress))
        val config = compose.onNodeWithTag("slider").fetchSemanticsNode().config
        val action = config.getOrNull(SemanticsActions.SetProgress)?.action
        assertNotNull("an enabled slider offers setProgress", action)
        assertTrue(action!!.invoke(3.3f))
        compose.waitForIdle()
        assertEquals("setProgress snaps down to the nearest stop", 2.5f, value, 0.001f)
        assertTrue(action.invoke(9.0f))
        compose.waitForIdle()
        assertEquals("setProgress snaps up to the nearest stop", 10f, value, 0.001f)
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
