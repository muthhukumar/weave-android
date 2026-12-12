package com.muthukumar.weave

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0: single-owner selection never shows two items selected, even when switched quickly. */
@RunWith(RobolectricTestRunner::class)
class WeaveSelectionTest {
    @get:Rule val compose = createComposeRule()

    private val selectedState = mutableStateOf("A")
    private var selected: String
        get() = selectedState.value
        set(v) { selectedState.value = v; Snapshot.sendApplyNotifications() }
    private lateinit var selection: WeaveSelection<String>
    private val keys = listOf("A", "B", "C")

    private fun start() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = false) {
                selection = rememberWeaveSelection(selected)
            }
        }
        // Past the first frames, where a selection appears at once.
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
    }

    /** Advances [frames] frames, checking after each that at most one item reads as selected. */
    private fun frames(frames: Int, trace: MutableList<Map<String, Float>>? = null) = repeat(frames) {
        compose.mainClock.advanceTimeByFrame()
        val f = keys.associateWith { selection.fraction(it) }
        trace?.add(f)
        val lit = f.values.sortedDescending()
        assertTrue("two items lit at once: $f", lit[1] <= OVERLAP_MAX)
        assertTrue("shares sum past one: $f", f.values.sum() <= 1.0001f)
    }

    @Test
    fun oldClearsBeforeNewLights() {
        start()
        assertEquals(1f, selection.fraction("A"))
        selected = "B"
        val trace = mutableListOf<Map<String, Float>>()
        frames(90, trace)
        assertEquals(0f, selection.fraction("A"))
        assertEquals(1f, selection.fraction("B"))
        // A only falls and B only rises: one crisp hand-over, no flicker.
        trace.zipWithNext().forEach { (a, b) ->
            assertTrue("A rose: $a → $b", b.getValue("A") <= a.getValue("A") + 1e-4f)
            assertTrue("B fell: $a → $b", b.getValue("B") >= a.getValue("B") - 1e-4f)
        }
        // While B is half lit, A is already gone.
        trace.filter { it.getValue("B") >= 0.5f }.forEach { assertEquals(0f, it.getValue("A")) }
    }

    @Test
    fun rapidSwitchesLeaveOnlyTheLast() {
        start()
        selected = "B"; frames(3)
        selected = "C"; frames(2)
        selected = "A"; frames(4)
        selected = "C"; frames(90)
        assertEquals(1f, selection.fraction("C"))
        assertEquals(0f, selection.fraction("A"))
        assertEquals(0f, selection.fraction("B"))
        assertEquals("C", selection.selected)
    }

    @Test
    fun revertingMidMoveContinuesFromWhatIsOnScreen() {
        start()
        selected = "B"; frames(2)
        val aBefore = selection.fraction("A")
        selected = "A"
        compose.mainClock.advanceTimeByFrame()
        // The frame in which the choice is taken back still moves on: at most an ordinary frame's share of the hand-over.
        assertTrue("A jumped down when re-selected: $aBefore → ${selection.fraction("A")}", selection.fraction("A") >= aBefore - 0.35f)
        frames(90)
        assertEquals(1f, selection.fraction("A"))
        assertEquals(0f, selection.fraction("B"))
    }

    @Test
    fun aSelectionRegisteredInTheFirstFramesAppearsAtOnce() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = false) {
                // Like a menu: nothing is known at creation; the selected item registers itself after composing.
                val registered = androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
                selection = rememberWeaveSelection(registered.value)
                androidx.compose.runtime.SideEffect { registered.value = "B" }
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(1f, selection.fraction("B"))
        assertEquals(0f, selection.fraction("A"))
    }

    @Test
    fun transparentOffFadesTheOnColourOnly() {
        val on = Color(0xFF3366CC)
        val s = WeaveSelection("A")
        assertEquals(on, s.color("A", on, Color.Transparent))
        assertEquals(on.copy(alpha = 0f), s.color("B", on, Color.Transparent))
    }

    private companion object {
        /** Highest share the dimmer of two items may have mid-move (both are under it in the overlap window). */
        const val OVERLAP_MAX = 0.13f
    }
}
