package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.down
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.math.abs
import kotlin.math.roundToInt

/** The checkbox: its look, its drawn tick, its states, what it says and how it answers a finger and a keyboard. */
@RunWith(RobolectricTestRunner::class)
class WeaveCheckboxTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun checkboxSnapshots() = compose.weaveSnapshot("WeaveCheckbox", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCheckbox(false, {}, label = "Todo")
            WeaveCheckbox(true, {}, label = "Done")
            WeaveCheckbox(false, {}, label = "Archived", enabled = false)
            WeaveCheckbox(true, {}, label = "Archived", enabled = false)
        }
    }

    @Test
    fun checkboxStates() = compose.weaveSnapshot("WeaveCheckbox_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCheckbox(false, {}, label = "Off")
            WeaveCheckbox(true, {}, label = "On")
            WeaveCheckbox(ToggleableState.Indeterminate, {}, label = "Some items selected")
            WeaveCheckbox(false, {}, label = "Accept the terms", error = true)
            WeaveCheckbox(true, {}, label = "Ticked in error", error = true)
            WeaveCheckbox(ToggleableState.Indeterminate, {}, label = "Mixed, disabled", enabled = false)
            WeaveCheckbox(false, {}, label = "Disabled", enabled = false)
        }
    }

    @Test
    fun checkboxLongLabel() = compose.weaveSnapshot("WeaveCheckbox_longLabel", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCheckbox(false, {}, label = "Send me a weekly summary of every unanswered question from my team")
            WeaveCheckbox(true, {}, label = "Keep a copy of every receipt and invoice I upload, for seven years", error = true)
        }
    }

    @Test
    fun checkboxFocus() = compose.weaveKeyboardFocusSnapshot("WeaveCheckbox_focus", "checkbox") {
        WeaveCheckbox(false, {}, Modifier.testTag("checkbox"), label = "Remember me")
    }

    /** Checkbox: the box filling is the feedback. While a finger rests on it nothing around it lights up. */
    @Test
    fun checkboxNeverRipples() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) { WeaveCheckbox(false, {}, label = "Also delete backups") }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val page = compose.onNodeWithTag("page")
        fun pixels() = page.captureToImage().toPixelMap().buffer.copyOf()
        val rest = pixels()
        page.performTouchInput { down(center) }
        repeat(12) {
            compose.mainClock.advanceTimeBy(32)
            assertArrayEquals("a press draws nothing (${it * 32} ms)", rest, pixels())
        }
        page.performTouchInput { up() }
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

    private fun pixels(tag: String = "box"): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun Color.near(other: Color, tolerance: Float = 0.03f): Boolean =
        abs(red - other.red) < tolerance && abs(green - other.green) < tolerance &&
            abs(blue - other.blue) < tolerance && abs(alpha - other.alpha) < tolerance

    /** The box is iconMd square, vertically centred in the row and at the start; at density 1 it is 20 px. */
    private fun boxMetrics(tag: String = "box"): Triple<Int, Int, Int> {
        val density = compose.onNodeWithTag(tag).fetchSemanticsNode().layoutInfo.density.density
        val side = (TestThemes.fixture.size.iconMd.value * density).roundToInt()
        val markSide = (TestThemes.fixture.size.iconSm.value * density).roundToInt()
        return Triple(side, markSide, 0)
    }

    /** How much of the white mark ink is in [c] over [ground]: 0 is the ground, 1 is onAccent. */
    private fun markShare(c: Color, ground: Color): Float {
        val ink = TestThemes.fixture.defaultLight.colors.onAccent
        val vr = ink.red - ground.red
        val vg = ink.green - ground.green
        val vb = ink.blue - ground.blue
        val len = vr * vr + vg * vg + vb * vb
        if (len == 0f) return 0f
        return ((c.red - ground.red) * vr + (c.green - ground.green) * vg + (c.blue - ground.blue) * vb) / len
    }

    /** The mark pixels inside the 16dp icon square centred in the box, measured against the box ground of this frame. */
    private fun markMask(map: PixelMap, tag: String = "box"): Set<Int> {
        val (boxSide, markSide, _) = boxMetrics(tag)
        val boxTop = (map.height - boxSide) / 2
        val ground = map[boxSide / 2, boxTop + (boxSide * 0.85f).roundToInt()]
        val left = (boxSide - markSide) / 2
        val top = boxTop + (boxSide - markSide) / 2
        val out = mutableSetOf<Int>()
        for (y in top + 1 until top + markSide - 1) for (x in left + 1 until left + markSide - 1) {
            val c = map[x, y]
            if (markShare(c, ground) > 0.25f) out += y * map.width + x
        }
        return out
    }

    private fun markPixels(map: PixelMap, tag: String = "box"): Int = markMask(map, tag).size

    /** How far the box's ground (sampled below the mark) has faded from the page towards the accent: 0 off, 1 filled. */
    private fun fillAmount(map: PixelMap): Float {
        val bg = TestThemes.fixture.defaultLight.colors.background
        val accent = TestThemes.fixture.defaultLight.colors.accent
        val (side, _, _) = boxMetrics()
        val x = side / 2
        val y = (map.height - side) / 2 + (side * 0.85f).roundToInt()
        val c = map[x, y]
        val dr = accent.red - bg.red
        val dg = accent.green - bg.green
        val db = accent.blue - bg.blue
        val len = dr * dr + dg * dg + db * db
        if (len == 0f) return 0f
        val dot = (c.red - bg.red) * dr + (c.green - bg.green) * dg + (c.blue - bg.blue) * db
        return (dot / len).coerceIn(0f, 1f)
    }

    private fun Set<Int>.overlap(other: Set<Int>): Int = count { it in other }

    private fun colorAt(map: PixelMap, x: Int, y: Int): Color = map[x, y]

    @Test
    fun booleanCheckboxTogglesWithTheHapticOfTheNewState() {
        var checked by mutableStateOf(false)
        var changes = 0
        show {
            WeaveCheckbox(checked, { changes++; checked = it }, Modifier.testTag("box"), label = "Agree")
        }
        compose.onNodeWithTag("box").performClick()
        assertEquals(true, checked)
        assertEquals(1, changes)
        assertEquals(listOf(HapticFeedbackType.ToggleOn), played.toList())
        played.clear()
        compose.onNodeWithTag("box").performClick()
        assertEquals(false, checked)
        assertEquals(2, changes)
        assertEquals(listOf(HapticFeedbackType.ToggleOff), played.toList())
    }

    @Test
    fun indeterminateIsACheckboxWithAMixedState() {
        var state by mutableStateOf(ToggleableState.Indeterminate)
        var clicks = 0
        show {
            WeaveCheckbox(state, { clicks++ }, Modifier.testTag("box"), label = "Select all")
        }
        compose.onNodeWithTag("box")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
        compose.onNodeWithTag("box").performClick()
        assertEquals(1, clicks)
    }

    /** The tri-state caller decides the next state; the haptic follows the state that actually arrived, and a refusal is silent. */
    @Test
    fun triStateHapticFitsTheStateThatArrived() {
        var state by mutableStateOf(ToggleableState.Off)
        var next: ToggleableState? = ToggleableState.On
        show {
            WeaveCheckbox(
                state,
                {
                    next?.let { state = it }
                },
                Modifier.testTag("box"),
                label = "Select all",
            )
        }
        compose.onNodeWithTag("box").performClick()
        compose.waitForIdle()
        assertEquals(ToggleableState.On, state)
        assertEquals(listOf(HapticFeedbackType.ToggleOn), played.toList())

        played.clear()
        compose.runOnIdle { next = ToggleableState.Off }
        compose.onNodeWithTag("box").performClick()
        compose.waitForIdle()
        assertEquals(ToggleableState.Off, state)
        assertEquals(listOf(HapticFeedbackType.ToggleOff), played.toList())

        played.clear()
        compose.runOnIdle { next = ToggleableState.Indeterminate }
        compose.onNodeWithTag("box").performClick()
        compose.waitForIdle()
        assertEquals(ToggleableState.Indeterminate, state)
        assertEquals(listOf(HapticFeedbackType.ToggleOff), played.toList())

        // A caller that refuses the tap changes nothing, so there is nothing to feel.
        played.clear()
        compose.runOnIdle { next = null }
        compose.onNodeWithTag("box").performClick()
        compose.waitForIdle()
        assertEquals(ToggleableState.Indeterminate, state)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    /** A refused tap is over: a state that changes much later, by something else, is not felt as that tap. */
    @Test
    fun aRefusedTapDoesNotMakeALaterChangeVibrate() {
        var state by mutableStateOf(ToggleableState.Off)
        show { WeaveCheckbox(state, {}, Modifier.testTag("box"), label = "Select all") }
        compose.onNodeWithTag("box").performClick()
        compose.mainClock.advanceTimeBy(2_000)
        compose.runOnIdle { state = ToggleableState.On }
        compose.waitForIdle()
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    private var methodCalls = 0
    private fun onBoolean(v: Boolean) { methodCalls++ }
    private fun onTri() { methodCalls++ }

    /** The two overloads stay unambiguous for a literal, a lambda variable and a method reference. */
    @Test
    fun overloadsResolveForLiteralsLambdaVariablesAndMethodReferences() {
        val onChecked: (Boolean) -> Unit = { methodCalls++ }
        val onClick: () -> Unit = { methodCalls++ }
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveCheckbox(true, {})
                    WeaveCheckbox(false, onChecked, Modifier.testTag("lambdaBool"))
                    WeaveCheckbox(false, ::onBoolean, Modifier.testTag("refBool"))
                    WeaveCheckbox(ToggleableState.On, onClick, Modifier.testTag("lambdaTri"))
                    WeaveCheckbox(ToggleableState.Off, ::onTri, Modifier.testTag("refTri"))
                    WeaveCheckbox(true, {}, Modifier.testTag("literal"))
                }
            }
        }
        compose.onNodeWithTag("lambdaBool").performClick()
        compose.onNodeWithTag("refBool").performClick()
        compose.onNodeWithTag("lambdaTri").performClick()
        compose.onNodeWithTag("refTri").performClick()
        compose.onNodeWithTag("literal").performClick()
        assertEquals(4, methodCalls)
    }

    /** At rest a box is either off (no mark) or fully marked; a box composed already marked draws its whole tick at once. */
    @Test
    fun aBoxThatStartsCheckedIsCheckedAtOnce() {
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveCheckbox(true, {}, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeByFrame()
        val first = markPixels(pixels())
        compose.mainClock.advanceTimeBy(2_000)
        val settled = markPixels(pixels())
        assertTrue("the tick is drawn", settled > 10)
        assertEquals("nothing draws in on first appearance", settled, first)
    }

    /** The tick draws along its path: partial solid frames appear, their white pixels grow, and none leaves the full shape. */
    @Test
    fun theTickDrawsAlongItsPath() {
        var checked by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveCheckbox(checked, { checked = it }, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeBy(200)
        val offMask = markMask(pixels())
        assertTrue("off has no mark", offMask.isEmpty())

        compose.runOnIdle { checked = true }
        Snapshot.sendApplyNotifications()
        val counts = mutableListOf<Int>()
        val masks = mutableListOf<Set<Int>>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            counts += markPixels(map)
            masks += markMask(map)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val fullMap = pixels()
        val fullMask = markMask(fullMap)
        val full = markPixels(fullMap)
        assertTrue("the tick settles whole", full > 10)
        val partial = counts.withIndex().filter { it.value in 1 until full }
        assertTrue("the tick passes through partial frames: ${counts.take(15)}", partial.size >= 3)
        assertTrue("its size takes more than four values: ${counts.distinct()}", counts.distinct().size > 4)
        // Solid white partial frames: a plain opacity fade would never be the mark colour.
        for (i in partial.take(3)) {
            val frame = masks[i.index]
            assertTrue("partial frame ${i.index} is solid mark", frame.isNotEmpty())
            assertTrue("partial frame stays on the path", fullMask.containsAll(frame))
        }
        assertTrue("the first frames are smaller than the whole", counts.first() < full)
    }

    /**
     * The tick draws from its short leg first (the left end of the check), and unticking is quick and plain: the whole
     * mark drops at once and the box’s fill fades away, instead of drawing back along the path.
     */
    @Test
    fun theTickStartsAtItsShortLegAndUntickingFadesPlainly() {
        var checked by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveCheckbox(checked, { checked = it }, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithTag("box").performTouchInput { click() }
        Snapshot.sendApplyNotifications()
        var firstMask: Set<Int>? = null
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            if (firstMask == null) {
                val mask = markMask(map)
                if (mask.size >= 3) firstMask = mask
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val fullMap = pixels()
        val fullMask = markMask(fullMap)
        val first = requireNotNull(firstMask) { "no partial tick was drawn" }
        fun meanX(mask: Set<Int>) = mask.map { it % fullMap.width }.average()
        assertTrue("the partial tick starts on the short leg at the left (" + meanX(first) + " vs " + meanX(fullMask) + ")", meanX(first) + 2f < meanX(fullMask))
        assertTrue("the partial tick lies on the full path", fullMask.containsAll(first))

        // Untick: the whole box fades together; the tick never retracts partway along its path.
        compose.runOnIdle { checked = false }
        Snapshot.sendApplyNotifications()
        val offCounts = mutableListOf<Pair<Int, Float>>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            offCounts += markPixels(map) to fillAmount(map)
        }
        assertTrue(
            "the whole tick stays while the fill is visible: " + offCounts,
            offCounts.filter { it.second > 0.5f }.all { it.first >= fullMask.size * 0.8f },
        )
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("and the box ends empty", 0, markPixels(pixels()))
        assertEquals("the fill fades out", 0f, fillAmount(pixels()), 0.05f)
    }

    /** On, indeterminate and off cross over: never a frame with both shapes complete, and the filled box is never empty. */
    @Test
    fun triStateShapesCrossWithoutBothFullOrAnEmptyBox() {
        var state by mutableStateOf(ToggleableState.On)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveCheckbox(state, {}, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeBy(1_000)
        val onMap = pixels()
        val onMask = markMask(onMap)
        val fillFull = fillAmount(onMap)
        assertTrue("on is filled", fillFull > 0.9f)

        compose.runOnIdle { state = ToggleableState.Indeterminate }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        val indMap = pixels()
        val indMask = markMask(indMap)
        assertTrue("indeterminate draws a bar", markPixels(indMap) > 10)
        assertFalse("the bar differs from the tick", onMask == indMask)
        assertTrue("indeterminate keeps the fill", fillAmount(indMap) > 0.9f)

        // On -> Indeterminate, frame by frame.
        compose.runOnIdle { state = ToggleableState.On }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        compose.runOnIdle { state = ToggleableState.Indeterminate }
        Snapshot.sendApplyNotifications()
        val counts = mutableListOf<Pair<Int, Float>>()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            val mask = markMask(map)
            val filled = fillAmount(map)
            counts += markPixels(map) to filled
            assertTrue("filled box is never empty at frame ${counts.size}: ${counts.last()}", filled < 0.5f || mask.isNotEmpty())
            assertFalse("both shapes are never complete together", mask.containsAll(onMask) && mask.containsAll(indMask))
        }
        assertTrue("the mark changes over frames: ${counts.map { it.first }}", counts.map { it.first }.distinct().size > 4)

        // Indeterminate -> Off: as the fill fades the bar retracts; no strongly filled frame is empty.
        compose.mainClock.advanceTimeBy(2_000)
        compose.runOnIdle { state = ToggleableState.Off }
        Snapshot.sendApplyNotifications()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            val filled = fillAmount(map)
            val mark = markPixels(map)
            assertTrue("no empty filled box: filled=$filled mark=$mark", filled < 0.5f || mark > 0)
        }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("off is empty", 0, markPixels(pixels()))
    }

    /** A reader hears what is wrong only when there is something wrong, the box can be used, and the app gave words. */
    @Test
    fun theErrorMessageIsSaidOnlyWhileItApplies() {
        val words = "Accept the terms to continue"
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveCheckbox(false, {}, Modifier.testTag("wrong"), label = "I accept", error = true, errorMessage = words)
                    WeaveCheckbox(ToggleableState.Off, {}, Modifier.testTag("wrongThree"), label = "All", error = true, errorMessage = words)
                    WeaveCheckbox(false, {}, Modifier.testTag("fine"), label = "Fine", errorMessage = words)
                    WeaveCheckbox(false, {}, Modifier.testTag("disabled"), label = "Disabled", enabled = false, error = true, errorMessage = words)
                    WeaveCheckbox(false, {}, Modifier.testTag("wordless"), label = "Wordless", error = true)
                }
            }
        }
        fun said(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error)
        assertEquals(words, said("wrong"))
        assertEquals(words, said("wrongThree"))
        for (tag in listOf("fine", "disabled", "wordless")) assertEquals(tag, null, said(tag))
        compose.assertWeaveA11y()
    }

    /** Error colours only the outline of an unchecked box; a filled box and a disabled box ignore it. */
    @Test
    fun errorColoursOnlyTheUncheckedEnabledOutline() {
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                Column(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveCheckbox(false, {}, Modifier.testTag("error"), error = true)
                    WeaveCheckbox(false, {}, Modifier.testTag("plain"))
                    WeaveCheckbox(true, {}, Modifier.testTag("checkedError"), error = true)
                    WeaveCheckbox(ToggleableState.Indeterminate, {}, Modifier.testTag("mixedError"), error = true)
                    WeaveCheckbox(false, {}, Modifier.testTag("disabledError"), enabled = false, error = true)
                }
            }
        }
        val danger = TestThemes.fixture.defaultLight.colors.danger
        val strong = TestThemes.fixture.defaultLight.colors.borderStrong
        val border = TestThemes.fixture.defaultLight.colors.border
        val accent = TestThemes.fixture.defaultLight.colors.accent
        // The left edge of each 20dp box, halfway down its 48dp row.
        fun edge(tag: String): Color {
            val map = pixels(tag)
            return colorAt(map, 1, map.height / 2)
        }
        assertTrue("an unchecked error box has a danger outline: ${edge("error")}", edge("error").near(danger, 0.08f))
        assertTrue("a plain unchecked box keeps borderStrong: ${edge("plain")}", edge("plain").near(strong, 0.08f))
        assertTrue("a ticked error box stays filled accent: ${edge("checkedError")}", edge("checkedError").near(accent, 0.08f))
        assertTrue("a mixed error box stays filled accent: ${edge("mixedError")}", edge("mixedError").near(accent, 0.08f))
        assertTrue("disabled wins over error and uses the quiet border: ${edge("disabledError")}", edge("disabledError").near(border, 0.08f))
        assertFalse("a filled error box draws no danger", edge("checkedError").near(danger, 0.08f))
    }

    /** Fill starts first, the tick follows about 50 ms later, and the whole change finishes in about 220 ms. */
    @Test
    fun theFillLeadsTheTickAndTheWholeChangeIsAbout220ms() {
        var checked by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = false) { WeaveCheckbox(checked, { checked = it }, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { checked = true }
        Snapshot.sendApplyNotifications()
        val fills = mutableListOf<Float>()
        val marks = mutableListOf<Int>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val map = pixels()
            fills += fillAmount(map)
            marks += markPixels(map)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = markPixels(pixels())
        assertTrue("the tick settles: $settled", settled > 10)
        val fillStart = fills.indexOfFirst { it > 0.03f }
        val tickStart = marks.indexOfFirst { it > 0 }
        assertTrue("the fill starts ($fills)", fillStart >= 0)
        assertTrue("the tick starts ($marks)", tickStart >= 0)
        val gap = tickStart - fillStart
        assertTrue("the tick starts about 50 ms (3 frames) after the fill: fill=$fillStart tick=$tickStart marks=$marks", gap in 2..5)
        val full = marks.indexOfFirst { it >= settled - 1 }
        assertTrue("the tick is whole within about 220 ms: full frame $full, marks=$marks", full in 1..14)
    }

    /** The tick is drawn at the new tick stroke width, not the thin icon stroke scaled down. */
    @Test
    fun theTickUsesTheTickStrokeWidth() {
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveCheckbox(true, {}, Modifier.testTag("box"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val map = pixels()
        val mask = markMask(map)
        var longestRow = 0
        for (y in 0 until map.height) {
            var run = 0
            for (x in 0 until map.width) {
                run = if (mask.contains(y * map.width + x)) run + 1 else 0
                if (run > longestRow) longestRow = run
            }
        }
        var longestColumn = 0
        for (x in 0 until map.width) {
            var run = 0
            for (y in 0 until map.height) {
                run = if (mask.contains(y * map.width + x)) run + 1 else 0
                if (run > longestColumn) longestColumn = run
            }
        }
        assertTrue("the tick stroke is near 2.5dp thick at density 2 (row=$longestRow col=$longestColumn, marks=${mask.size})", maxOf(longestRow, longestColumn) >= 4)
    }

    @Test
    fun disabledIgnoresTapsAndNeverRipples() {
        var clicks = 0
        compose.mainClock.autoAdvance = false
        show {
            WeaveCheckbox(false, { clicks++ }, Modifier.testTag("box"), label = "Agree", enabled = false)
        }
        compose.mainClock.advanceTimeBy(200)
        val rest = compose.onNodeWithTag("box").captureToImage().toPixelMap().buffer.copyOf()
        compose.onNodeWithTag("box").performTouchInput { click() }
        repeat(6) {
            compose.mainClock.advanceTimeBy(32)
            assertArrayEquals("a disabled press draws nothing", rest, compose.onNodeWithTag("box").captureToImage().toPixelMap().buffer.copyOf())
        }
        assertEquals(0, clicks)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
        compose.onNodeWithTag("box").assertIsNotEnabled()
    }

    @Test
    fun disabledWhilePressedDoesNothingOnRelease() {
        var enabled by mutableStateOf(true)
        var clicks = 0
        var checked by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    WeaveCheckbox(checked, { clicks++; checked = it }, Modifier.testTag("box"), enabled = enabled, label = "Agree")
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("box").performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { enabled = false }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("box").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(0, clicks)
        assertEquals(false, checked)
        assertEquals(emptyList<HapticFeedbackType>(), played.toList())
    }

    @Test
    fun everyStatePassesTheAccessibilityAuditAndReportsItsState() {
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                Column {
                    WeaveCheckbox(false, {}, Modifier.testTag("off"), label = "Off")
                    WeaveCheckbox(true, {}, Modifier.testTag("on"), label = "On")
                    WeaveCheckbox(ToggleableState.Indeterminate, {}, Modifier.testTag("mixed"), label = "Some items selected")
                    WeaveCheckbox(false, {}, Modifier.testTag("error"), label = "Accept the terms", error = true)
                    WeaveCheckbox(true, {}, Modifier.testTag("disabled"), label = "Disabled", enabled = false)
                    WeaveCheckbox(ToggleableState.Indeterminate, {}, Modifier.testTag("disabledMixed"), label = "Disabled mixed", enabled = false)
                }
            }
        }
        compose.assertWeaveA11y()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        fun info(tag: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for $tag is not in the tree" }
        }
        fun textInfo(label: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the text node for $label is not in the tree" }
        }
        val off = info("off")
        assertTrue("a checkbox is checkable", off.isCheckable)
        assertFalse(off.isChecked)
        assertTrue(off.isEnabled)
        assertEquals("the label is said on the text node, not repeated on the control", "Off", textInfo("Off").text?.toString()?.trim())
        assertTrue("the control itself does not repeat the label", off.text.isNullOrEmpty() && off.contentDescription.isNullOrEmpty())
        assertTrue("a ticked checkbox is checked", info("on").isChecked)
        assertTrue(info("on").isCheckable)
        val mixedInfo = info("mixed")
        assertTrue(mixedInfo.isCheckable)
        assertEquals("Partially checked", mixedInfo.stateDescription?.toString())
        assertFalse("a mixed checkbox is not simply checked", mixedInfo.isChecked)
        assertEquals("Some items selected", textInfo("Some items selected").text?.toString()?.trim())
        assertFalse("disabled is reported to Android", info("disabled").isEnabled)
        assertTrue("still checked while disabled", info("disabled").isChecked)
        val disabledMixed = info("disabledMixed")
        assertFalse("disabled mixed is reported disabled", disabledMixed.isEnabled)
        assertEquals("Partially checked", disabledMixed.stateDescription?.toString())
        assertTrue(info("error").isEnabled)
        val mixed = compose.onNodeWithTag("mixed").fetchSemanticsNode().config
        assertEquals(ToggleableState.Indeterminate, mixed.getOrNull(SemanticsProperties.ToggleableState))
        assertEquals(Role.Checkbox, mixed.getOrNull(SemanticsProperties.Role))
        assertTrue(mixed.getOrNull(SemanticsProperties.Text)?.map { it.text } == listOf("Some items selected"))
        assertEquals(null, mixed.getOrNull(SemanticsProperties.ContentDescription))
    }

    @Test
    fun reduceMotionSnapsTheTick() {
        var checked by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        showFixture(reduceMotion = true) { WeaveCheckbox(checked, { checked = it }, Modifier.testTag("box")) }
        compose.mainClock.advanceTimeBy(200)
        compose.runOnIdle { checked = true }
        Snapshot.sendApplyNotifications()
        val frames = List(6) {
            compose.mainClock.advanceTimeByFrame()
            markPixels(pixels())
        }
        compose.mainClock.advanceTimeBy(2_000)
        val settled = markPixels(pixels())
        assertTrue("the tick is drawn: $frames", settled > 10)
        assertTrue("a visible tick is whole, never trimmed: $frames", frames.filter { it > 0 }.all { it >= settled * 0.85f })
        assertTrue("it is whole within a couple of frames: $frames", frames.take(4).any { it >= settled * 0.85f })
    }

    /** Right to left puts the box at the right and the label to its left; the tick itself is not mirrored. */
    @Test
    fun rightToLeftMirrorsTheBoxButNotTheTick() {
        var rtl by mutableStateOf(false)
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides
                        if (rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr,
                ) {
                    Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                        WeaveCheckbox(true, {}, Modifier.testTag("row"), label = "Done")
                    }
                }
            }
        }
        fun boxCrop(): Triple<Int, Int, Array<Color>> {
            val map = pixels("row")
            val node = compose.onNodeWithTag("row").fetchSemanticsNode()
            val side = (20f * node.layoutInfo.density.density).toInt()
            val top = (map.height - side) / 2
            val left = if (rtl) map.width - side else 0
            val out = Array(side * side) { i -> map[left + i % side, top + i / side] }
            return Triple(left, side, out)
        }
        val ltr = boxCrop()
        assertTrue("LTR box is on the left", ltr.first == 0)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val rtlCrop = boxCrop()
        val rowWidth = pixels("row").width
        assertTrue("RTL box is on the right", rtlCrop.first > rowWidth / 2)
        assertEquals("the box size is the same", ltr.second, rtlCrop.second)
        for (y in 0 until ltr.second) for (x in 0 until ltr.second) {
            val a = ltr.third[y * ltr.second + x]
            val b = rtlCrop.third[y * ltr.second + x]
            assertTrue("the tick is not mirrored at $x,$y ($a vs $b)", a.near(b, 0.02f))
        }
    }

    /** The keyboard ring appears on the checkbox's node when a keyboard focuses it, in keyboard mode. */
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
                        WeaveCheckbox(false, {}, Modifier.testTag("box"), label = "Remember me")
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = pixels("box").buffer.copyOf()
        compose.onNodeWithTag("box").requestFocus()
        compose.waitForIdle()
        val config = compose.onNodeWithTag("box").fetchSemanticsNode().config
        assertEquals("the node is focused", true, config.getOrNull(SemanticsProperties.Focused))
        assertEquals(InputMode.Keyboard, device.inputMode)
        val after = pixels("box")
        val ring = NorthstarTheme.definition.defaultLight.colors.focusRing
        var ringPixels = 0
        for (y in 0 until after.height) for (x in 0 until after.width) if (after[x, y].near(ring, 0.05f)) ringPixels++
        assertTrue("a focus ring is painted ($ringPixels pixels)", ringPixels > 20)
        assertFalse("and the screen changed", before.contentEquals(after.buffer))
    }
}
