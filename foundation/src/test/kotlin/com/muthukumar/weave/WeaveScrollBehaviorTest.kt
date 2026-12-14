package com.muthukumar.weave

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Velocity
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The scroll behaviour, driven by a fake nested scroll: what it collapses, what it hides, what it consumes and
 * what it keeps.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveScrollBehaviorTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var behavior: WeaveScrollBehavior
    private val collapseDistance = 100f
    private val hideDistance = 200f

    private fun start(
        collapsible: Boolean = true,
        hideOnScroll: Boolean = true,
        reduceMotion: Boolean = false,
        content: (@androidx.compose.runtime.Composable () -> Unit)? = null,
    ) {
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = reduceMotion) {
                behavior = rememberWeaveScrollBehavior(collapsible, hideOnScroll)
                behavior.collapseDistance = collapseDistance
                behavior.hideDistance = hideDistance
                if (content != null) content() else Box(Modifier.fillMaxSize())
            }
        }
    }

    /** One step of content scroll, as the scrolling child reports it after consuming it. */
    private fun scroll(delta: Float) = compose.runOnIdle {
        behavior.nestedScrollConnection.onPostScroll(Offset(0f, delta), Offset.Zero, NestedScrollSource.UserInput)
    }

    @Test
    fun scrollingDownCollapsesTheTitle() {
        start()
        assertEquals(0f, behavior.collapsedFraction, 0f)
        scroll(collapseDistance / 2f)
        assertEquals(0.5f, behavior.collapsedFraction, 0.001f)
        scroll(collapseDistance / 2f)
        assertEquals(1f, behavior.collapsedFraction, 0.001f)
        scroll(1_000f)
        assertEquals("it never goes past collapsed", 1f, behavior.collapsedFraction, 0f)
    }

    @Test
    fun contentUnderTheBarIsReported() {
        start()
        assertFalse(behavior.scrolledUnder)
        scroll(1f)
        assertTrue(behavior.scrolledUnder)
        scroll(-1f)
        assertFalse(behavior.scrolledUnder)
    }

    /** A pinned large title reopens only when the content is back at the very top. */
    @Test
    fun theTitleExpandsOnlyAtTheTop() {
        start()
        scroll(collapseDistance)
        assertEquals(1f, behavior.collapsedFraction, 0.001f)
        scroll(-collapseDistance / 2f)
        assertEquals("half way up it stays collapsed", 1f, behavior.collapsedFraction, 0.001f)
        scroll(-collapseDistance)
        assertEquals("at the top it reopens", 0f, behavior.collapsedFraction, 0f)
    }

    @Test
    fun theBarHidesOverTheHideDistance() {
        start()
        assertEquals(0f, behavior.hiddenFraction, 0f)
        scroll(hideDistance / 2f)
        assertEquals(0.5f, behavior.hiddenFraction, 0.001f)
        scroll(hideDistance / 2f)
        assertEquals(1f, behavior.hiddenFraction, 0.001f)
        scroll(hideDistance)
        assertEquals("it never goes further than hidden", 1f, behavior.hiddenFraction, 0f)
    }

    @Test
    fun aBarThatIsOffNeverHidesAndATitleThatIsOffNeverCollapses() {
        start(collapsible = false, hideOnScroll = false)
        scroll(1_000f)
        assertEquals(0f, behavior.collapsedFraction, 0f)
        assertEquals(0f, behavior.hiddenFraction, 0f)
    }

    @Test
    fun theConnectionConsumesOnlyTheScrollThatRevealsTheBar() {
        start()
        scroll(hideDistance)
        assertEquals(1f, behavior.hiddenFraction, 0.001f)

        // Scrolling up first brings the bar back; that much is consumed and the content does not move.
        val first = compose.runOnIdle {
            behavior.nestedScrollConnection.onPreScroll(Offset(0f, -50f), NestedScrollSource.UserInput)
        }
        assertEquals(-50f, first.y, 0f)
        assertEquals(0.75f, behavior.hiddenFraction, 0.001f)

        // Never more than it was offered.
        val second = compose.runOnIdle {
            behavior.nestedScrollConnection.onPreScroll(Offset(0f, -500f), NestedScrollSource.UserInput)
        }
        assertEquals("it takes the rest of the reveal", -150f, second.y, 0f)
        assertEquals(0f, behavior.hiddenFraction, 0f)

        val third = compose.runOnIdle {
            behavior.nestedScrollConnection.onPreScroll(Offset(0f, -500f), NestedScrollSource.UserInput)
        }
        assertEquals("with the bar shown nothing more is taken", Offset.Zero, third)
    }

    @Test
    fun aFlingThatEndsHalfWaySettlesToTheNearerEnd() {
        var fling by mutableIntStateOf(0)
        start(content = {
            LaunchedEffect(fling) {
                if (fling > 0) behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero)
            }
        })
        scroll(hideDistance * 0.4f)
        assertEquals(0.4f, behavior.hiddenFraction, 0.001f)
        compose.runOnIdle { fling++ }
        compose.waitForIdle()
        assertEquals("less than half hidden goes back to shown", 0f, behavior.hiddenFraction, 0f)

        scroll(hideDistance * 0.6f)
        assertEquals(0.6f, behavior.hiddenFraction, 0.001f)
        compose.runOnIdle { fling++ }
        compose.waitForIdle()
        assertEquals("more than half hidden finishes hiding", 1f, behavior.hiddenFraction, 0f)
    }

    @Test
    fun reduceMotionSettlesWithoutAFrameOfTravel() {
        var fling by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        start(reduceMotion = true, content = {
            LaunchedEffect(fling) {
                if (fling > 0) behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero)
            }
        })
        compose.mainClock.advanceTimeByFrame()
        scroll(hideDistance * 0.3f)
        assertEquals(0.3f, behavior.hiddenFraction, 0.001f)
        compose.runOnIdle { fling++; Snapshot.sendApplyNotifications() }
        // Two frames: one to start the effect, one to land it. A spring is still travelling after both.
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("snapped, not slid", 0f, behavior.hiddenFraction, 0f)
    }

    /** The other half of the reduce-motion test: with motion on, the same fling is still on its way after one frame. */
    @Test
    fun withMotionOnASettleTakesMoreThanAFrame() {
        var fling by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        start(reduceMotion = false, content = {
            LaunchedEffect(fling) {
                if (fling > 0) behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero)
            }
        })
        compose.mainClock.advanceTimeByFrame()
        scroll(hideDistance * 0.3f)
        compose.runOnIdle { fling++; Snapshot.sendApplyNotifications() }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("a spring is still travelling after two frames", behavior.hiddenFraction > 0f)
    }

    /** A list too short to scroll never scrolls, so it never hides its bar; a half-hidden one comes back. */
    @Test
    fun aVeryShortListDoesNotGetStuckHidden() {
        var fling by mutableIntStateOf(0)
        start(content = {
            LaunchedEffect(fling) {
                if (fling > 0) behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero)
            }
        })
        // At the end of a short list the child consumes nothing and passes the pull on.
        compose.runOnIdle {
            behavior.nestedScrollConnection.onPostScroll(Offset.Zero, Offset(0f, 500f), NestedScrollSource.UserInput)
        }
        assertEquals(0f, behavior.hiddenFraction, 0f)

        scroll(hideDistance * 0.3f)
        compose.runOnIdle { fling++ }
        compose.waitForIdle()
        assertEquals("stuck half way is not a state", 0f, behavior.hiddenFraction, 0f)
    }

    /** The fractions are read while drawing, so a scroll pixel never recomposes the bar. */
    @Test
    fun readingTheFractionsInDrawDoesNotRecompose() {
        var compositions = 0
        start(content = {
            SideEffect { compositions++ }
            Box(
                Modifier.fillMaxSize().drawBehind {
                    // Read in the draw phase, as a bar does.
                    behavior.collapsedFraction.hashCode()
                    behavior.hiddenFraction.hashCode()
                },
            )
        })
        compose.waitForIdle()
        val before = compositions
        repeat(20) { scroll(5f) }
        compose.waitForIdle()
        assertEquals("a scroll pixel redraws, it does not recompose", before, compositions)
    }

    @Test
    fun theScrollStateSurvivesRecompositionAndRotation() {
        val tester = StateRestorationTester(compose)
        tester.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                behavior = rememberWeaveScrollBehavior(collapsible = true, hideOnScroll = true)
                behavior.collapseDistance = collapseDistance
                behavior.hideDistance = hideDistance
            }
        }
        compose.runOnIdle {
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, 50f), Offset.Zero, NestedScrollSource.UserInput)
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, 40f), Offset.Zero, NestedScrollSource.UserInput)
        }
        assertEquals(0.9f, behavior.collapsedFraction, 0.001f)
        assertEquals(0.45f, behavior.hiddenFraction, 0.001f)

        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertEquals("the collapse before the rotation", 0.9f, behavior.collapsedFraction, 0.001f)
            assertEquals("the hide before the rotation", 0.45f, behavior.hiddenFraction, 0.001f)
            assertTrue(behavior.scrolledUnder)
        }
    }
}
