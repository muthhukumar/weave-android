package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs
import kotlin.math.roundToInt

/** The switch: its look in every theme and the state it reports. */
@RunWith(RobolectricTestRunner::class)
class WeaveSwitchTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun toggles() = compose.weaveSnapshot("WeaveSwitch", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row {
                WeaveSwitch(true, {})
                WeaveSwitch(false, {})
                WeaveSwitch(true, {}, enabled = false)
                WeaveSearchField("", {}, collapsible = true)
            }
            Row {
                WeaveCheckbox(true, {}, label = "Done")
                WeaveCheckbox(false, {}, label = "Todo")
            }
            WeaveChipRow {
                WeaveChip("All", selected = true, onClick = {})
                WeaveChip("Open", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Work", selected = false, onClick = {}, leading = {
                    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
                })
            }
            WeaveSegmented(listOf("Day", "Week", "Month"), "Week", {}, label = { it })
        }
    }
    @Test
    fun switchSnapshotsWithoutLabel() = compose.weaveSnapshot("WeaveSwitch_default", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSwitch(true, {})
            WeaveSwitch(false, {})
            WeaveSwitch(true, {}, enabled = false)
            WeaveSwitch(false, {}, enabled = false)
        }
    }

    @Test
    fun switchReportsChanges() {
        var on by mutableStateOf(false)
            compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
            }
        }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn()
    }

    @Test
    fun switchFocus() = compose.weaveKeyboardFocusSnapshot("WeaveSwitch_focus", "switch") {
        WeaveSwitch(true, {}, Modifier.testTag("switch"))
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
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) { content() }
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

    /** The horizontal centre of the white thumb inside the captured switch. */
    private fun thumbCenterX(tag: String = "switch"): Float {
        val map = pixels(tag)
        val white = TestThemes.fixture.defaultLight.colors.onAccent
        var sum = 0f
        var count = 0
        for (y in 0 until map.height) for (x in 0 until map.width) {
            if (map[x, y].near(white)) {
                sum += x
                count++
            }
        }
        assertTrue("the thumb is drawn ($count pixels)", count > 30)
        return sum / count
    }

    /** The thumb is readable against the track at every tenth of its travel, in light mode, while enabled. */
    @Test
    fun thumbStandsOutAgainstItsTrackInLightMode() = thumbStandsOutAgainstItsTrack(NorthstarMode.GeistLight)

    /** The thumb is readable against the track at every tenth of its travel, in dark mode, while enabled. */
    @Test
    fun thumbStandsOutAgainstItsTrackInDarkMode() = thumbStandsOutAgainstItsTrack(NorthstarMode.GeistDark)

    private fun thumbStandsOutAgainstItsTrack(mode: NorthstarMode) {
        var on by mutableStateOf(false)
        var thumbInk = Color.Unspecified
        var offTrack = Color.Unspecified
        var onTrack = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = mode, reduceMotion = false) {
                thumbInk = Weave.colors.onAccent
                offTrack = Weave.colors.borderStrong
                onTrack = Weave.colors.accent
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(200)
        fun capture(): PixelMap = compose.onNodeWithTag("switch").captureToImage().toPixelMap()
        fun thumbCenter(map: PixelMap): Float {
            val y = map.height / 2
            var sum = 0f
            var count = 0
            for (x in 2 until map.width - 2) {
                if (map[x, y].near(thumbInk, 0.03f)) {
                    sum += x
                    count++
                }
            }
            assertTrue("the thumb is drawn on the centre line ($count pixels)", count > 10)
            return sum / count
        }
        fun contrastAt(map: PixelMap, center: Float): Float {
            val x = center.roundToInt().coerceIn(0, map.width - 1)
            val y = map.height / 2
            val trackX = if (center < map.width / 2f) map.width - 4 else 4
            val thumb = map[x, y].luminance()
            val track = map[trackX, y].luminance()
            return (maxOf(thumb, track) + 0.05f) / (minOf(thumb, track) + 0.05f)
        }
        val offCenter = thumbCenter(capture())
        compose.runOnIdle { on = true }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        val onCenter = thumbCenter(capture())
        assertTrue("the thumb travels: $offCenter -> $onCenter", onCenter > offCenter + 10f)
        compose.runOnIdle { on = false }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        val samples = mutableListOf<Pair<Float, Float>>()
        val rest = capture()
        samples += 0f to contrastAt(rest, thumbCenter(rest))
        compose.runOnIdle { on = true }
        Snapshot.sendApplyNotifications()
        repeat(45) {
            compose.mainClock.advanceTimeByFrame()
            val map = capture()
            val center = thumbCenter(map)
            val fraction = ((center - offCenter) / (onCenter - offCenter)).coerceIn(0f, 1f)
            samples += fraction to contrastAt(map, center)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = capture()
        samples += 1f to contrastAt(settled, thumbCenter(settled))
        val fractions = samples.map { it.first }
        assertTrue("$mode samples cover the travel: $fractions", fractions.min() <= 0.02f && fractions.max() >= 0.98f)
        for ((at, ratio) in samples) {
            assertTrue("$mode rendered contrast at " + String.format("%.2f", at) + " is " + String.format("%.2f", ratio) + ":1", ratio >= 2f)
        }
        for (step in 0..10) {
            val t = step / 10f
            val track = switchTrackColor(offTrack, onTrack, t)
            val a = thumbInk.luminance()
            val b = track.luminance()
            val ratio = (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
            assertTrue("$mode at " + (step * 10) + "% of travel contrast is " + String.format("%.2f", ratio) + ":1", ratio >= 2f)
        }
    }

    /** A disabled switch keeps its state distinguishable in light mode: off and on differ visibly. */
    @Test
    fun disabledStatesRemainDistinguishableInLightMode() = disabledStatesRemainDistinguishable(NorthstarMode.GeistLight)

    /** A disabled switch keeps its state distinguishable in dark mode: off and on differ visibly. */
    @Test
    fun disabledStatesRemainDistinguishableInDarkMode() = disabledStatesRemainDistinguishable(NorthstarMode.GeistDark)

    private fun disabledStatesRemainDistinguishable(mode: NorthstarMode) {
        compose.setContent {
            NorthstarTheme(mode = mode, reduceMotion = true) {
                Row(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveSwitch(false, {}, Modifier.testTag("offDisabled"), enabled = false)
                    WeaveSwitch(true, {}, Modifier.testTag("onDisabled"), enabled = false)
                }
            }
        }
        compose.waitForIdle()
        val off = pixels("offDisabled")
        val on = pixels("onDisabled")
        var changed = 0
        for (y in 0 until minOf(off.height, on.height)) for (x in 0 until minOf(off.width, on.width)) {
            if (!off[x, y].near(on[x, y], 0.02f)) changed++
        }
        assertTrue("$mode disabled off and on look different ($changed pixels)", changed > 40)
    }

    @Test
    fun theLabelIsOnlyForTalkBackAndIsSaidOnce() {
        var label by mutableStateOf<String?>(null)
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeaveSwitch(true, {}, Modifier.testTag("switch"), label = label)
            }
        }
        compose.waitForIdle()
        val without = compose.onNodeWithTag("switch").captureToImage().toPixelMap().buffer.copyOf()
        assertEquals(null, compose.onNodeWithTag("switch").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription))
        compose.runOnIdle { label = "Quiet hours" }
        compose.waitForIdle()
        val with = compose.onNodeWithTag("switch").captureToImage().toPixelMap().buffer.copyOf()
        assertTrue("the label draws nothing", without.contentEquals(with))
        val config = compose.onNodeWithTag("switch").fetchSemanticsNode().config
        assertEquals(listOf("Quiet hours"), config.getOrNull(SemanticsProperties.ContentDescription))
        assertTrue(config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        assertEquals(null, config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(Role.Switch, config.getOrNull(SemanticsProperties.Role))
        assertEquals(ToggleableState.On, config.getOrNull(SemanticsProperties.ToggleableState))
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        val node = compose.onNodeWithTag("switch").fetchSemanticsNode()
        val info = requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the switch is not in the tree" }
        assertTrue("a switch is checkable on Android", info.isCheckable)
        assertTrue("its state is reported", info.isChecked)
        assertEquals("its state is said", "On", info.stateDescription?.toString())
        assertTrue(info.isEnabled)
        val labelNodes = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Quiet hours")),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals("the label belongs to one node", 1, labelNodes.size)
        val labelInfo = requireNotNull(provider.createAccessibilityNodeInfo(labelNodes.single().id)) { "the label is not in the tree" }
        assertEquals("Quiet hours", labelInfo.contentDescription?.toString())
        assertTrue("the label is not repeated as text", labelInfo.text.isNullOrEmpty())
        val spoken = listOfNotNull(info.text?.toString(), info.contentDescription?.toString(), labelInfo.contentDescription?.toString())
            .joinToString(" ")
        assertEquals("the label is said once: $spoken", 1, Regex("Quiet hours").findAll(spoken).count())
    }

    @Test
    fun aSwitchInsideARowStaysOneSwitchNode() {
        show {
            WeaveListRow("Quiet hours", Modifier.testTag("row"), trailing = { WeaveSwitch(true, {}, Modifier.testTag("switch")) })
        }
        val config = compose.onNodeWithTag("switch").fetchSemanticsNode().config
        assertTrue("the row's text is not copied onto the switch", config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        assertEquals(null, config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals(Role.Switch, config.getOrNull(SemanticsProperties.Role))
        assertEquals(ToggleableState.On, config.getOrNull(SemanticsProperties.ToggleableState))
        compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch)).fetchSemanticsNodes().let {
            assertEquals("one switch node", 1, it.size)
        }
    }

    @Test
    fun tappingTogglesHapticAndDisabledIsSilent() {
        var on by mutableStateOf(false)
        var changes = 0
        show {
            Column {
                WeaveSwitch(on, { changes++; on = it }, Modifier.testTag("switch"))
                WeaveSwitch(true, { changes++ }, Modifier.testTag("disabled"), enabled = false)
            }
        }
        compose.onNodeWithTag("switch").performTouchInput { click() }
        assertEquals(true, on)
        assertEquals(1, changes)
        assertEquals(listOf(HapticFeedbackType.ToggleOn), played.toList())
        played.clear()
        compose.onNodeWithTag("switch").performTouchInput { click() }
        assertEquals(false, on)
        assertEquals(listOf(HapticFeedbackType.ToggleOff), played.toList())
        played.clear()
        compose.onNodeWithTag("disabled").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(2, changes)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun aRefusingOrLateCallerSeesNothingMoveEarly() {
        var on by mutableStateOf(false)
        var requests = 0
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveSwitch(on, { requests++ }, Modifier.testTag("switch")) }
        compose.mainClock.advanceTimeBy(200)
        val before = thumbCenterX()
        compose.onNodeWithTag("switch").performTouchInput { click() }
        assertEquals(1, requests)
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("no movement while the caller refuses", before, thumbCenterX(), 0.01f)
        }
        compose.onNodeWithTag("switch").assertIsOff()
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { on = true }
        Snapshot.sendApplyNotifications()
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("switch").assertIsOn()
        assertTrue("the caller's late answer moves the thumb", thumbCenterX() > before + 5f)
    }

    @Test
    fun disabledWhilePressedDoesNothingOnRelease() {
        var enabled by mutableStateOf(true)
        var on by mutableStateOf(false)
        var changes = 0
        show {
            WeaveSwitch(on, { changes++; on = it }, Modifier.testTag("switch"), enabled = enabled)
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("switch").performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { enabled = false }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("switch").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, changes)
        assertEquals(false, on)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun twoQuickTapsEndWhereTheStateSays() {
        var on by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveSwitch(on, { on = it }, Modifier.testTag("switch")) }
        compose.mainClock.advanceTimeBy(200)
        val off = thumbCenterX()
        compose.onNodeWithTag("switch").performTouchInput { click() }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("switch").performTouchInput { click() }
        assertEquals(false, on)
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the thumb returns to off", off, thumbCenterX(), 1f)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(off, thumbCenterX(), 0.01f)
    }

    @Test
    fun rightToLeftMirrorsTheThumbDirection() {
        var rtl by mutableStateOf(false)
        var on by mutableStateOf(true)
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val width = pixels("switch").width
        val ltrOn = thumbCenterX()
        assertTrue("LTR on is at the right: $ltrOn of $width", ltrOn > width / 2f)
        compose.onNodeWithTag("switch").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(false, on)
        val ltrOff = thumbCenterX()
        assertTrue("LTR off is at the left: $ltrOff of $width", ltrOff < width / 2f)
        compose.runOnIdle { rtl = true }
        Snapshot.sendApplyNotifications()
        compose.waitForIdle()
        val rtlOff = thumbCenterX()
        assertTrue("RTL off is at the right: $rtlOff of $width", rtlOff > width / 2f)
        compose.onNodeWithTag("switch").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(true, on)
        val rtlOn = thumbCenterX()
        assertTrue("RTL on is at the left: $rtlOn of $width", rtlOn < width / 2f)
        assertEquals("the two sides mirror", ltrOn - ltrOff, rtlOff - rtlOn, 1f)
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
                        WeaveSwitch(true, {}, Modifier.testTag("switch"), label = "Quiet hours")
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("switch").buffer.copyOf()
        compose.onNodeWithTag("switch").requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("switch").fetchSemanticsNode().config
        assertEquals("the node is focused", true, config.getOrNull(SemanticsProperties.Focused))
        assertEquals(InputMode.Keyboard, device.inputMode)
        val after = pixels("switch")
        val ring = NorthstarTheme.definition.defaultLight.colors.focusRing
        var ringPixels = 0
        for (y in 0 until after.height) for (x in 0 until after.width) if (after[x, y].near(ring, 0.05f)) ringPixels++
        assertTrue("a focus ring is painted ($ringPixels pixels)", ringPixels > 10)
        assertFalse("and the screen changed", before.contentEquals(after.buffer))
    }

    @Test
    fun everyStatePassesTheAccessibilityAuditAndReportsItsState() {
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveSwitch(true, {}, Modifier.testTag("on"), label = "Notifications")
                    WeaveSwitch(false, {}, Modifier.testTag("off"), label = "Sounds")
                    WeaveSwitch(true, {}, Modifier.testTag("disabled"), label = "Sync", enabled = false)
                    WeaveSwitch(false, {}, Modifier.testTag("long"), label = "Send me a notification for every message in every channel")
                }
            }
        }
        compose.assertWeaveA11y()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        fun info(tag: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for $tag is not in the tree" }
        }
        val on = info("on")
        assertTrue(on.isCheckable)
        assertTrue(on.isChecked)
        assertEquals("On", on.stateDescription?.toString())
        assertTrue(on.isEnabled)
        val off = info("off")
        assertTrue(off.isCheckable)
        assertFalse(off.isChecked)
        assertEquals("Off", off.stateDescription?.toString())
        assertTrue(off.isEnabled)
        val disabled = info("disabled")
        assertFalse("disabled is reported", disabled.isEnabled)
        assertTrue("disabled keeps its state", disabled.isChecked)
        assertTrue("a long label is still one switch", info("long").isCheckable)
        for ((tag, label) in listOf("on" to "Notifications", "off" to "Sounds", "disabled" to "Sync", "long" to "Send me a notification for every message in every channel")) {
            val config = compose.onNodeWithTag(tag).fetchSemanticsNode().config
            assertEquals(listOf(label), config.getOrNull(SemanticsProperties.ContentDescription))
            assertEquals(Role.Switch, config.getOrNull(SemanticsProperties.Role))
            assertTrue("label is not visible text", config.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
            assertEquals(
                "one label node",
                1,
                compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(label)), useUnmergedTree = true)
                    .fetchSemanticsNodes().size,
            )
        }
    }

    @Test
    fun reduceMotionSnapsTheThumb() {
        var on by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = true) { WeaveSwitch(on, { on = it }, Modifier.testTag("switch")) }
        compose.mainClock.advanceTimeBy(200)
        val off = thumbCenterX()
        compose.onNodeWithTag("switch").performTouchInput { click() }
        Snapshot.sendApplyNotifications()
        assertEquals(true, on)
        val frames = List(6) {
            compose.mainClock.advanceTimeByFrame()
            thumbCenterX()
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = thumbCenterX()
        assertTrue("the thumb moved", settled > off + 5f)
        assertTrue("no in-between position: $frames", frames.none { it > off + 1f && it < settled - 1f })
        assertTrue("it snaps by a couple of frames: $frames", frames.take(4).any { abs(it - settled) <= 1f })
    }
}
