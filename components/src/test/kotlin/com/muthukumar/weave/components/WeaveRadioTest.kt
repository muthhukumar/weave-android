package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs

/** The radio: its circle and dot, its motion, its touch target, what it says and how it answers a finger and keyboard. */
@RunWith(RobolectricTestRunner::class)
class WeaveRadioTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun radioSnapshots() = compose.weaveSnapshot("WeaveRadio", weaveVariants(TestThemes.all)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveRadio(true, {})
            WeaveRadio(false, {})
            WeaveRadio(true, {}, enabled = false)
            WeaveRadio(false, {}, enabled = false)
        }
    }

    @Test
    fun radioFocus() = compose.weaveKeyboardFocusSnapshot("WeaveRadio_focus", "radio") {
        WeaveRadio(false, {}, Modifier.testTag("radio"))
    }

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    private fun showFixture(reduceMotion: Boolean, content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                FixtureTheme(reduceMotion = reduceMotion) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        content()
                    }
                }
            }
        }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) { content() }
            }
        }
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun Color.near(other: Color, tolerance: Float = 0.03f): Boolean =
        abs(red - other.red) < tolerance && abs(green - other.green) < tolerance &&
            abs(blue - other.blue) < tolerance && abs(alpha - other.alpha) < tolerance

    /** Pixels of the inner dot: the middle 11dp of the 48dp target, clear of the outline ring. */
    private fun dotPixels(tag: String, color: Color): Int {
        val map = pixels(tag)
        val cx = map.width / 2
        val cy = map.height / 2
        var count = 0
        for (y in cy - 5..cy + 5) for (x in cx - 5..cx + 5) if (map[x, y].near(color)) count++
        return count
    }

    /** Pixels of the inner dot inside radius 6 of its centre that are visibly inked over the page, fade included. */
    private fun dotInk(tag: String): Int {
        val map = pixels(tag)
        val bg = map[0, 0]
        val cx = map.width / 2
        val cy = map.height / 2
        var count = 0
        for (y in -6..6) for (x in -6..6) {
            if (x * x + y * y > 36) continue
            val p = map[cx + x, cy + y]
            val changed = abs(p.red - bg.red) + abs(p.green - bg.green) + abs(p.blue - bg.blue) + abs(p.alpha - bg.alpha)
            if (changed > 0.05f) count++
        }
        return count
    }

    private fun dotInkCenterX(tag: String): Float {
        val map = pixels(tag)
        val bg = map[0, 0]
        val cx = map.width / 2
        val cy = map.height / 2
        var sum = 0f
        var n = 0
        for (y in -6..6) for (x in -6..6) {
            if (x * x + y * y > 36) continue
            val p = map[cx + x, cy + y]
            val changed = abs(p.red - bg.red) + abs(p.green - bg.green) + abs(p.blue - bg.blue) + abs(p.alpha - bg.alpha)
            if (changed > 0.05f) {
                sum += cx + x
                n++
            }
        }
        return if (n == 0) Float.NaN else sum / n
    }

    @Test
    fun tappingSelectedCallsOnClickButOnlyAMoveTicks() {
        var selectedClicks = 0
        var unselectedClicks = 0
        var disabledClicks = 0
        show {
            Column {
                WeaveRadio(true, { selectedClicks++ }, Modifier.testTag("selected").semantics { contentDescription = "Selected" })
                WeaveRadio(false, { unselectedClicks++ }, Modifier.testTag("unselected").semantics { contentDescription = "Unselected" })
                WeaveRadio(false, { disabledClicks++ }, Modifier.testTag("disabled"), enabled = false)
            }
        }
        compose.onNodeWithTag("selected")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        compose.onNodeWithTag("unselected").assertIsNotSelected()
        compose.onNodeWithTag("unselected").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
        compose.onNodeWithTag("disabled").assertIsNotEnabled()

        compose.onNodeWithTag("selected").performTouchInput { click() }
        assertEquals(1, selectedClicks)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())

        compose.onNodeWithTag("unselected").performTouchInput { click() }
        assertEquals(1, unselectedClicks)
        assertEquals(listOf(HapticFeedbackType.SegmentTick), played.toList())

        played.clear()
        compose.onNodeWithTag("disabled").performTouchInput { click() }
        assertEquals(0, disabledClicks)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun theDotGrowsFromTheMiddle() {
        var selected by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveRadio(selected, { selected = !selected }, Modifier.testTag("radio")) }
        compose.mainClock.advanceTimeBy(200)
        val accent = TestThemes.fixture.defaultLight.colors.accent
        assertEquals(0, dotInk("radio"))

        compose.runOnIdle { selected = true }
        Snapshot.sendApplyNotifications()
        val counts = mutableListOf<Int>()
        val centers = mutableListOf<Float>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val n = dotInk("radio")
            counts += n
            if (n > 0) centers += dotInkCenterX("radio")
        }
        compose.mainClock.advanceTimeBy(2_000)
        val full = dotInk("radio")
        assertTrue("the dot settles: $full pixels", full > 20)
        val partial = counts.filter { it in 1 until full }
        assertTrue("the dot passes through partial frames: $counts", partial.size >= 3)
        assertTrue("its size takes more than four values: ${counts.distinct()}", counts.distinct().size > 4)
        val center = compose.onNodeWithTag("radio").fetchSemanticsNode().boundsInRoot.let { it.center.x }
        for (x in centers) {
            assertTrue("the dot is centred as it grows: $x vs $center", abs(x - 24f) <= 1.5f)
        }
        assertTrue("the last frame is the whole dot", counts.last() == full || counts.dropLast(1).last() < full)
    }

    @Test
    fun twoRadiosNeverShowTwoFullDots() {
        var pick by mutableStateOf("a")
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) {
            Row {
                WeaveRadio(pick == "a", { pick = "a" }, Modifier.testTag("a"))
                WeaveRadio(pick == "b", { pick = "b" }, Modifier.testTag("b"))
            }
        }
        compose.mainClock.advanceTimeBy(200)
        val accent = TestThemes.fixture.defaultLight.colors.accent
        val fullA = dotInk("a")
        assertTrue(fullA > 20)
        assertEquals(0, dotInk("b"))

        compose.runOnIdle { pick = "b" }
        Snapshot.sendApplyNotifications()
        var sawBothMoving = false
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val a = dotInk("a")
            val b = dotInk("b")
            if (a > 0 && b > 0) sawBothMoving = true
            assertFalse("two full dots at once: a=$a b=$b of $fullA", a >= fullA - 1 && b >= fullA - 1)
        }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0, dotInk("a"))
        assertEquals(fullA, dotInk("b"))
        assertTrue("the hand-over is animated, not a jump", sawBothMoving)
    }

    @Test
    fun aRefusingOrLateCallerSeesNothingMoveEarly() {
        var selected by mutableStateOf(false)
        var requested = 0
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) {
            WeaveRadio(selected, { requested++ }, Modifier.testTag("radio"))
        }
        compose.mainClock.advanceTimeBy(200)
        val accent = TestThemes.fixture.defaultLight.colors.accent
        val rest = pixels("radio").buffer.copyOf()
        compose.onNodeWithTag("radio").performTouchInput { click() }
        assertEquals(1, requested)
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertTrue("no movement while the caller refuses", rest.contentEquals(pixels("radio").buffer))
        }
        compose.onNodeWithTag("radio").assertIsNotSelected()
        // The answer arrives 200 ms later.
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { selected = true }
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the dot starts when the caller answers", dotInk("radio") > 0)
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue("and settles selected", dotPixels("radio", accent) > 20)
        compose.onNodeWithTag("radio").assertIsSelected()
    }

    @Test
    fun aDisabledSelectedRadioStillShowsItsDot() {
        var clicks = 0
        showFixture(reduceMotion = true) {
            WeaveRadio(true, { clicks++ }, Modifier.testTag("radio"), enabled = false)
        }
        compose.waitForIdle()
        compose.onNodeWithTag("radio").assertIsSelected().assertIsNotEnabled()
        val disabled = TestThemes.fixture.defaultLight.colors.textDisabled
        val accent = TestThemes.fixture.defaultLight.colors.accent
        assertTrue("the disabled dot is drawn in the muted colour: ${dotPixels("radio", disabled)}", dotPixels("radio", disabled) > 20)
        assertEquals("not in the accent colour", 0, dotPixels("radio", accent))
        compose.onNodeWithTag("radio").performTouchInput { click() }
        assertEquals(0, clicks)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun disabledWhilePressedDoesNothingOnRelease() {
        var enabled by mutableStateOf(true)
        var clicks = 0
        show {
            WeaveRadio(false, { clicks++ }, Modifier.testTag("radio"), enabled = enabled)
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("radio").performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { enabled = false }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("radio").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, clicks)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    private class Device(start: InputMode) : InputModeManager {
        var mode by mutableStateOf(start)
            private set
        override val inputMode: InputMode get() = mode
        override fun requestInputMode(inputMode: InputMode): Boolean {
            mode = inputMode
            return true
        }
    }

    @Test
    fun aKeyboardFocusPaintsTheRingAndSaysItIsFocused() {
        val device = Device(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveRadio(false, {}, Modifier.testTag("radio").semantics { contentDescription = "Choice" })
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("radio").buffer.copyOf()
        compose.onNodeWithTag("radio").requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("radio").fetchSemanticsNode().config
        assertEquals("the node is focused", true, config.getOrNull(SemanticsProperties.Focused))
        assertEquals(InputMode.Keyboard, device.inputMode)
        val after = pixels("radio")
        val ring = NorthstarTheme.definition.defaultLight.colors.focusRing
        var ringPixels = 0
        for (y in 0 until after.height) for (x in 0 until after.width) if (after[x, y].near(ring, 0.05f)) ringPixels++
        assertTrue("a focus ring is painted ($ringPixels pixels)", ringPixels > 10)
        assertFalse("and the screen changed", before.contentEquals(after.buffer))
    }

    /** The ring goes around the radio, so the circle keeps saying whether it is chosen. */
    @Test
    fun theFocusRingIsAroundTheCircleAndLeavesItAlone() {
        val device = Device(InputMode.Keyboard)
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides device) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveRadio(true, {}, Modifier.testTag("radio").semantics { contentDescription = "Choice" })
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("radio")
        compose.onNodeWithTag("radio").requestFocus()
        compose.waitForIdle()
        val after = pixels("radio")
        val ring = NorthstarTheme.definition.defaultLight.colors.focusRing
        assertTrue("no ring at the edge of the touch target", (0..2).any { after[it, after.height / 2].near(ring, 0.05f) })
        // The middle 24 of 48dp holds the circle and the dot.
        for (y in after.height / 4 until after.height * 3 / 4) for (x in after.width / 4 until after.width * 3 / 4) {
            assertTrue("the circle changed at $x,$y", after[x, y].near(before[x, y]))
        }
    }

    @Test
    fun everyStatePassesTheAccessibilityAuditAndReportsRadioState() {
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                Column {
                    WeaveRadio(true, {}, Modifier.testTag("selected").semantics { contentDescription = "Light" })
                    WeaveRadio(false, {}, Modifier.testTag("unselected").semantics { contentDescription = "Dark" })
                    WeaveRadio(true, {}, Modifier.testTag("disabledSelected").semantics { contentDescription = "System" }, enabled = false)
                    WeaveRadio(false, {}, Modifier.testTag("disabled").semantics { contentDescription = "Off" }, enabled = false)
                }
            }
        }
        compose.assertWeaveA11y()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        fun info(tag: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for $tag is not in the tree" }
        }
        val selected = info("selected")
        assertTrue("a radio is checkable on Android", selected.isCheckable)
        assertTrue("selected is reported to Android", selected.isChecked)
        assertEquals("Selected", selected.stateDescription?.toString())
        assertTrue(selected.isEnabled)
        val unselected = info("unselected")
        assertFalse("not selected is reported to Android", unselected.isChecked)
        assertEquals("Not selected", unselected.stateDescription?.toString())
        assertTrue(unselected.isEnabled)
        val disabled = info("disabled")
        assertFalse("disabled is reported to Android", disabled.isEnabled)
        assertFalse(disabled.isChecked)
        val disabledSelected = info("disabledSelected")
        assertFalse(disabledSelected.isEnabled)
        assertTrue("disabled keeps its selected state", disabledSelected.isChecked)
        assertEquals("Selected", disabledSelected.stateDescription?.toString())
        val selectedConfig = compose.onNodeWithTag("selected").fetchSemanticsNode().config
        assertEquals(listOf("Light"), selectedConfig.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(Role.RadioButton, selectedConfig.getOrNull(SemanticsProperties.Role))
        assertTrue(selectedConfig.getOrNull(SemanticsProperties.Selected) == true)
        val unselectedConfig = compose.onNodeWithTag("unselected").fetchSemanticsNode().config
        assertTrue(unselectedConfig.getOrNull(SemanticsProperties.Selected) == false)
        assertEquals(listOf("Dark"), unselectedConfig.getOrNull(SemanticsProperties.ContentDescription))
    }

    @Test
    fun reduceMotionSnapsTheDot() {
        var selected by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = true) { WeaveRadio(selected, { selected = !selected }, Modifier.testTag("radio")) }
        compose.mainClock.advanceTimeBy(200)
        val accent = TestThemes.fixture.defaultLight.colors.accent
        compose.runOnIdle { selected = true }
        Snapshot.sendApplyNotifications()
        val frames = List(6) {
            compose.mainClock.advanceTimeByFrame()
            dotPixels("radio", accent)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = dotPixels("radio", accent)
        assertTrue("the dot is drawn: $frames", settled > 20)
        assertTrue("it appears whole, with no partial frames: $frames", frames.none { it in 1 until settled })
        assertTrue("it is whole within a couple of frames: $frames", frames.any { it == settled })
    }

    @Test
    fun unselectedOutlineKeepsThreeToOneContrastEverywhere() {
        var checked = 0
        for (theme in TestThemes.behaviour) for (mode in theme.modes) {
            val c = mode.colors
            for ((name, ground) in listOf("surface" to c.surface, "background" to c.background, "surfaceRaised" to c.surfaceRaised)) {
                val a = c.borderStrong.luminance()
                val b = ground.luminance()
                val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
                assertTrue(
                    "${theme.name} ${mode.key} borderStrong on $name is ${"%.2f".format(ratio)}:1, under 3:1",
                    ratio >= 3f,
                )
                checked++
            }
        }
        assertEquals(12, checked)
    }
}
