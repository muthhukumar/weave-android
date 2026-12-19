package com.muthukumar.weave

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the refined motion looks like in a real composition: the content stays put and the pair never both visible. */
@RunWith(RobolectricTestRunner::class)
class WeaveMotionResultTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun expandCollapseKeepsTheTopStillWhileItOpensAndCloses() {
        var open by mutableStateOf(false)
        var maxHeight = 0f
        var checked = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = false) {
                Column(Modifier.width(200.dp).background(Color.Black).testTag("frame")) {
                    Box(Modifier.width(200.dp).height(40.dp).testTag("anchor"))
                    val m = Weave.motion.expandCollapse()
                    androidx.compose.animation.AnimatedVisibility(open, enter = m.enter, exit = m.exit, label = "section") {
                        Column(Modifier.size(200.dp, 120.dp).testTag("content").background(Color.Gray)) {
                            Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0f, 1f, 0f)))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val density = compose.onNodeWithTag("frame").fetchSemanticsNode().layoutInfo.density.density
        val anchor = compose.onNodeWithTag("anchor").fetchSemanticsNode().boundsInRoot.bottom
        fun check(phase: String) {
            val node = compose.onAllNodes(hasTestTag("content")).fetchSemanticsNodes().firstOrNull() ?: return
            val height = node.boundsInRoot.height
            if (height > maxHeight) maxHeight = height
            val hDp = height / density
            if (hDp <= 8f) return
            val image = compose.onNodeWithTag("frame").captureToImage().toPixelMap()
            val px = image[(100f * density).toInt(), (anchor + 2f * density).toInt()]
            if (px.red < 0.004f && px.green < 0.004f && px.blue < 0.004f) return
            assertTrue(
                phase + ": the top of the content moved; the top band is not at its top: " + px + " at height " + hDp,
                px.green > px.red + 0.002f && px.green > px.blue + 0.002f,
            )
            checked++
        }
        open = true
        Snapshot.sendApplyNotifications()
        repeat(24) {
            compose.mainClock.advanceTimeBy(16)
            check("opening")
        }
        open = false
        Snapshot.sendApplyNotifications()
        repeat(26) {
            compose.mainClock.advanceTimeBy(16)
            check("closing")
        }
        compose.mainClock.autoAdvance = true
        assertTrue("the section never opened: max height " + maxHeight, maxHeight >= 110f * density)
        assertTrue("too few frames inspected: " + checked, checked > 6)
    }

    /** A transition driven by gentle() that is interrupted half-way keeps the gentle spring, not Compose's default. */
    @Test
    fun gentleExpandCollapseInterruptedHalfWayStaysOnTheGentleSpring() {
        val tokens = TemplateTheme.definition.motion
        var open by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = false) {
                val actual = Weave.motion.gentle<IntSize>()
                val expected = spring<IntSize>(tokens.gentle.damping, tokens.gentle.stiffness)
                Row(Modifier.width(240.dp)) {
                    Column(Modifier.width(120.dp)) {
                        AnimatedVisibility(
                            open,
                            enter = expandVertically(actual, expandFrom = Alignment.Top),
                            exit = shrinkVertically(actual, shrinkTowards = Alignment.Top),
                            label = "gentle-actual",
                        ) {
                            Box(Modifier.size(120.dp, 120.dp).testTag("gentle-actual-content"))
                        }
                    }
                    Column(Modifier.width(120.dp)) {
                        AnimatedVisibility(
                            open,
                            enter = expandVertically(expected, expandFrom = Alignment.Top),
                            exit = shrinkVertically(expected, shrinkTowards = Alignment.Top),
                            label = "gentle-expected",
                        ) {
                            Box(Modifier.size(120.dp, 120.dp).testTag("gentle-expected-content"))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        open = true
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        fun height(tag: String): Float? = compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.height
        val halfway = height("gentle-actual-content")
        assertTrue("opening did not reach halfway before interrupting: $halfway", halfway != null && halfway > 10f && halfway < 110f)
        open = false
        Snapshot.sendApplyNotifications()
        var compared = 0
        repeat(45) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val actualHeight = height("gentle-actual-content")
            val gentleHeight = height("gentle-expected-content")
            assertEquals("frame $frame after interrupting at $halfway: actual $actualHeight vs gentle $gentleHeight", gentleHeight ?: -1f, actualHeight ?: -1f, 0.01f)
            if (actualHeight != null && actualHeight > 1f) compared++
        }
        compose.mainClock.autoAdvance = true
        assertTrue("not enough interrupted frames compared: $compared", compared >= 3)
        compose.waitForIdle()
    }

    /** An expandCollapse interrupted half-way keeps following the gentle spring, not Compose's default one. */
    @Test
    fun expandCollapseInterruptedHalfWayStaysOnTheGentleSpring() {
        val tokens = TemplateTheme.definition.motion
        var open by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = false) {
                val section = Weave.motion.expandCollapse()
                val expected = spring<IntSize>(tokens.gentle.damping, tokens.gentle.stiffness, IntSize.VisibilityThreshold)
                Row(Modifier.width(240.dp)) {
                    Column(Modifier.width(120.dp)) {
                        AnimatedVisibility(open, enter = section.enter, exit = section.exit, label = "actual") {
                            Box(Modifier.size(120.dp, 120.dp).testTag("actual-content"))
                        }
                    }
                    Column(Modifier.width(120.dp)) {
                        AnimatedVisibility(
                            open,
                            enter = expandVertically(expected, expandFrom = Alignment.Top),
                            exit = shrinkVertically(expected, shrinkTowards = Alignment.Top),
                            label = "expected",
                        ) {
                            Box(Modifier.size(120.dp, 120.dp).testTag("expected-content"))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        open = true
        Snapshot.sendApplyNotifications()
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        fun height(tag: String): Float? = compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.height
        val halfway = height("actual-content")
        assertTrue("opening did not reach halfway before interrupting: $halfway", halfway != null && halfway > 10f && halfway < 110f)
        open = false
        Snapshot.sendApplyNotifications()
        var compared = 0
        repeat(45) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val actual = height("actual-content")
            val gentle = height("expected-content")
            assertEquals("frame $frame after interrupting at $halfway: actual $actual vs gentle $gentle", gentle ?: -1f, actual ?: -1f, 0.01f)
            if (actual != null && actual > 1f) compared++
        }
        compose.mainClock.autoAdvance = true
        assertTrue("not enough interrupted frames compared: $compared", compared >= 3)
        compose.waitForIdle()
    }

    /**
     * A swap sequences the old layer out as the new one arrives, with the plan's bounds at every frame:
     * the two are never both above 25 % opacity and the place is never empty (both below 15 %).
     */
    private fun assertSwapStaysWithinThePlan(name: String, reduceMotion: Boolean, transition: (WeaveMotion) -> ContentTransform) {
        var second by mutableStateOf(false)
        val samples = mutableListOf<Pair<Float, Float>>()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = reduceMotion) {
                val motion = Weave.motion
                Box(Modifier.size(120.dp).background(Color.Black).testTag("stage")) {
                    AnimatedContent(second, Modifier.fillMaxSize(), transitionSpec = { transition(motion) }, label = "swap") { value ->
                        Box(Modifier.fillMaxSize().background(if (value) Color(0f, 1f, 0f) else Color(1f, 0f, 0f)))
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(32)
        second = true
        Snapshot.sendApplyNotifications()
        repeat(40) {
            compose.mainClock.advanceTimeBy(16)
            val px = compose.onNodeWithTag("stage").captureToImage().toPixelMap()[60, 60]
            // Target green draws over the departing red over black: green = arriving alpha, red = leaving * (1 - arriving).
            val arriving = px.green.coerceIn(0f, 1f)
            val leaving = if (arriving < 0.999f) (px.red / (1f - arriving)).coerceIn(0f, 1f) else 0f
            samples += leaving to arriving
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val label = name + if (reduceMotion) " (reduce motion)" else ""
        for ((leaving, arriving) in samples) {
            assertTrue("$label: both layers above 25 %: old $leaving, new $arriving in $samples", !(leaving > 0.25f && arriving > 0.25f))
            assertTrue("$label: both layers below 15 % (empty frame): old $leaving, new $arriving in $samples", !(leaving < 0.15f && arriving < 0.15f))
        }
        assertTrue("$label: the old layer never faded out: $samples", samples.first().first > 0.5f && samples.any { it.first in 0.1f..0.8f })
        assertTrue("$label: the old layer stayed: $samples", samples.last().first < 0.02f)
        assertTrue("$label: the new layer never faded in: $samples", samples.any { it.second in 0.1f..0.8f } && samples.last().second > 0.98f)
    }

    @Test
    fun fadeThroughNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("fadeThrough", reduceMotion = false) { it.fadeThrough() }

    @Test
    fun sharedAxisXNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis X", reduceMotion = false) { it.sharedAxis(WeaveAxis.X) }

    @Test
    fun sharedAxisYNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis Y", reduceMotion = false) { it.sharedAxis(WeaveAxis.Y) }

    @Test
    fun sharedAxisZNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis Z", reduceMotion = false) { it.sharedAxis(WeaveAxis.Z) }

    @Test
    fun numberRollNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("numberRoll", reduceMotion = false) { it.numberRoll(increasing = true) }

    @Test
    fun fadeThroughUnderReduceMotionNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("fadeThrough", reduceMotion = true) { it.fadeThrough() }

    @Test
    fun sharedAxisXUnderReduceMotionNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis X", reduceMotion = true) { it.sharedAxis(WeaveAxis.X) }

    @Test
    fun sharedAxisYUnderReduceMotionNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis Y", reduceMotion = true) { it.sharedAxis(WeaveAxis.Y) }

    @Test
    fun sharedAxisZUnderReduceMotionNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("sharedAxis Z", reduceMotion = true) { it.sharedAxis(WeaveAxis.Z) }

    @Test
    fun numberRollUnderReduceMotionNeverHasTwoReadableLayersOrAnEmptyFrame() =
        assertSwapStaysWithinThePlan("numberRoll", reduceMotion = true) { it.numberRoll(increasing = true) }
}