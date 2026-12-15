package com.muthukumar.weave

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Velocity
import com.muthukumar.weave.preview.TemplateTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The scroll behaviour: first on a real [LazyColumn] with real swipes (the only way to be sure of the sign of
 * a scroll delta), then with a faithful fake for the exact numbers.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveScrollBehaviorTest {
    @get:Rule val compose = createComposeRule()

    private lateinit var behavior: WeaveScrollBehavior
    private val collapsePx = 200f
    private var hidePx = 200f

    // region a real list

    /**
     * A real list, so Compose's own sign for a scroll delta is what the behaviour sees. The hide distance is a
     * quarter of the title's, so one drag collapses the title and then hides the bar.
     */
    private fun startList(rows: Int = 100, reduceMotion: Boolean = false) {
        hidePx = collapsePx / 4f
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = reduceMotion) {
                behavior = rememberWeaveScrollBehavior(collapsible = true, hideOnScroll = true)
                behavior.collapseDistance = collapsePx
                behavior.hideDistance = hidePx
                LazyColumn(Modifier.fillMaxSize().nestedScroll(behavior.nestedScrollConnection).testTag(LIST)) {
                    items(rows) {
                        Box(Modifier.fillMaxWidth().height(Weave.space.space6))
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    /** A slow drag (a second long) so no fling carries on after the finger leaves. */
    private fun drag(up: Boolean) = compose.onNodeWithTag(LIST).performTouchInput {
        val travel = height / 4f
        val from = Offset(centerX, if (up) centerY + travel else centerY - travel)
        val to = Offset(centerX, if (up) centerY - travel else centerY + travel)
        swipe(from, to, durationMillis = 1_000)
    }

    private fun fractions(): Pair<Float, Float> = compose.runOnIdle { behavior.collapsedFraction to behavior.hiddenFraction }
    private fun isUnder(): Boolean = compose.runOnIdle { behavior.scrolledUnder }

    @Test
    fun aRealListCollapsesAndHidesWhenScrolledDown() {
        startList()
        drag(up = true)
        compose.waitForIdle()
        assertEquals("the title is collapsed", 1f, fractions().first, 0.001f)
        assertTrue("the bar hid as the content moved", fractions().second > 0f)
        assertTrue("the content left its top", isUnder())
    }

    /** Coming back, the content moves first and the title expands only with what is left over at the top. */
    @Test
    fun aRealListExpandsOnlyAtTheTop() {
        startList()
        drag(up = true)
        compose.waitForIdle()
        assertEquals(1f, fractions().first, 0.001f)
        assertTrue(isUnder())

        drag(up = false)
        compose.waitForIdle()
        assertTrue("coming back, the title starts to expand only at the top: ${fractions().first}", fractions().first < 1f)
        assertEquals("the bar is back", 0f, fractions().second, 0.001f)
        assertFalse("the content is back at its top", isUnder())

        drag(up = false)
        compose.waitForIdle()
        assertEquals("back at the top the title is shown again", 0f, fractions().first, 0.001f)
    }

    /** A finger that stops but stays on the screen still owns the title: it settles only when the finger leaves. */
    @Test
    fun aFingerRestingOnTheListHoldsTheTitleWhereItIs() {
        startList()
        val list = compose.onNodeWithTag(LIST)
        list.performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(0f, -10f)) }
        }
        val held = fractions().first
        assertTrue("part way: $held", held > 0f && held < 1f)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("the title moved under a resting finger", held, fractions().first, 0.001f)

        list.performTouchInput { up() }
        compose.waitForIdle()
        val settled = fractions().first
        assertTrue("released, it goes to an end: $settled", settled == 0f || settled == 1f)
    }

    @Test
    fun aVeryShortListNeverHidesTheBarOrCollapsesTheTitle() {
        startList(rows = 3)
        drag(up = true)
        compose.waitForIdle()
        assertEquals("a screen that cannot scroll keeps its title", 0f, fractions().first, 0f)
        assertEquals(0f, fractions().second, 0f)
        assertFalse(isUnder())
    }

    // endregion
    // region the exact numbers, through the same pipeline Compose uses

    private fun startFake(collapsible: Boolean = true, hideOnScroll: Boolean = true, reduceMotion: Boolean = false) {
        val reduced = reduceMotion
        // A half-way fraction settles a couple of frames after the last scroll; the exact-number tests step the
        // clock themselves so nothing settles between two steps.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = reduced) {
                behavior = rememberWeaveScrollBehavior(collapsible, hideOnScroll)
                behavior.collapseDistance = collapsePx
                behavior.hideDistance = hidePx
                Box(Modifier.fillMaxSize())
            }
        }
    }

    /**
     * One step of a real scroll: Compose offers the delta to the bars first, the list takes what it can (a long
     * list takes everything), and the rest is reported back. Negative [deltaY] scrolls down, as Compose does.
     */
    private fun scroll(deltaY: Float) = compose.runOnIdle {
        val taken = behavior.nestedScrollConnection.onPreScroll(Offset(0f, deltaY), NestedScrollSource.UserInput)
        behavior.nestedScrollConnection.onPostScroll(Offset(0f, deltaY - taken.y), Offset.Zero, NestedScrollSource.UserInput)
    }

    /** The same, but the list is at its top and cannot take anything: the delta is left over. */
    private fun scrollAtTop(deltaY: Float) = compose.runOnIdle {
        val taken = behavior.nestedScrollConnection.onPreScroll(Offset(0f, deltaY), NestedScrollSource.UserInput)
        // An upward delta the content cannot take: it consumed nothing, and all of it is left over.
        behavior.nestedScrollConnection.onPostScroll(Offset.Zero, Offset(0f, deltaY - taken.y), NestedScrollSource.UserInput)
    }

    @Test
    fun theTitleTakesTheFirstScrollAndThenTheContentMoves() {
        startFake()
        scroll(-40f)
        assertEquals("scroll down 40 of 200: a fifth collapsed", 0.2f, behavior.collapsedFraction, 0.001f)
        assertEquals("the content has not moved yet", 0f, behavior.hiddenFraction, 0f)
        assertFalse(behavior.scrolledUnder)

        scroll(-160f)
        assertEquals("all 200 taken: fully collapsed", 1f, behavior.collapsedFraction, 1e-4f)
        assertEquals("and the content has still not moved", 0f, behavior.hiddenFraction, 0f)

        scroll(-100f)
        assertEquals("now the content moves", 0.5f, behavior.hiddenFraction, 0.001f)
        assertTrue(behavior.scrolledUnder)
    }

    @Test
    fun theTitleExpandsWithTheFingerAtTheTop() {
        startFake()
        scroll(-collapsePx)
        assertEquals(1f, behavior.collapsedFraction, 1e-4f)

        // Scrolling up while the content is away from its top belongs to the content, not the title.
        scroll(-100f)
        assertEquals("the content moved", 1f, behavior.collapsedFraction, 1e-4f)
        scroll(50f)
        assertEquals("still collapsed while the content moves", 1f, behavior.collapsedFraction, 1e-4f)

        // At the top the leftover expands it, pixel for pixel — no jump from 1 to 0.
        scrollAtTop(30f)
        assertEquals(0.85f, behavior.collapsedFraction, 0.001f)
        scrollAtTop(170f)
        assertEquals(0f, behavior.collapsedFraction, 0f)
        assertFalse(behavior.scrolledUnder)
    }

    @Test
    fun theConnectionTakesOnlyWhatCollapsesTheTitle() {
        startFake()
        // The first delta is the content's, to learn that it can scroll; the title takes it back in the same event.
        scroll(-1f)
        assertEquals("the first pixel became the title's", 0.005f, behavior.collapsedFraction, 1e-4f)
        val first = compose.runOnIdle { behavior.nestedScrollConnection.onPreScroll(Offset(0f, -80f), NestedScrollSource.UserInput) }
        assertEquals("it takes what it needs to collapse", -80f, first.y, 0f)
        val second = compose.runOnIdle { behavior.nestedScrollConnection.onPreScroll(Offset(0f, -300f), NestedScrollSource.UserInput) }
        assertEquals("never more than the title still needs", -119f, second.y, 0f)
        val third = compose.runOnIdle { behavior.nestedScrollConnection.onPreScroll(Offset(0f, -300f), NestedScrollSource.UserInput) }
        assertEquals("and nothing once it is collapsed", Offset.Zero, third)
        val up = compose.runOnIdle { behavior.nestedScrollConnection.onPreScroll(Offset(0f, 300f), NestedScrollSource.UserInput) }
        assertEquals("scrolling up is the content's", Offset.Zero, up)
    }

    /** A hiding bar floats over the content: it takes no scroll, and follows the content both ways. */
    @Test
    fun theBarHidesWithTheContentAndTakesNoScroll() {
        startFake(collapsible = false)
        val taken = compose.runOnIdle { behavior.nestedScrollConnection.onPreScroll(Offset(0f, -40f), NestedScrollSource.UserInput) }
        assertEquals(Offset.Zero, taken)
        scroll(-40f)
        assertEquals(0.2f, behavior.hiddenFraction, 0.001f)
        scroll(20f)
        assertEquals("scrolling up reveals it", 0.1f, behavior.hiddenFraction, 0.001f)
    }

    @Test
    fun aLeftoverUpwardScrollRevealsTheBar() {
        startFake(collapsible = false)
        scroll(-hidePx)
        assertEquals(1f, behavior.hiddenFraction, 1e-4f)
        scrollAtTop(40f)
        assertEquals("a list that got shorter cannot leave it hidden", 0.8f, behavior.hiddenFraction, 0.001f)
        assertFalse(behavior.scrolledUnder)
    }

    @Test
    fun aHalfWayFlingSettlesToTheNearerEnd() {
        startFake(collapsible = false)
        scroll(-120f)
        assertEquals(0.6f, behavior.hiddenFraction, 0.001f)
        fling()
        letSettle()
        assertEquals("more than half hidden finishes hiding", 1f, behavior.hiddenFraction, 0f)

        // The list is 120 px from its top, so an upward 120 returns it there and reveals 0.6 of the bar.
        scroll(120f)
        assertEquals(0.4f, behavior.hiddenFraction, 0.001f)
        fling()
        letSettle()
        assertEquals("less than half hidden comes back", 0f, behavior.hiddenFraction, 0f)
    }

    /** `onPostFling` is suspend; it only schedules the settle, so it returns at once. */
    private fun fling() = compose.runOnIdle {
        kotlinx.coroutines.runBlocking { behavior.nestedScrollConnection.onPostFling(Velocity.Zero, Velocity.Zero) }
    }

    /** Lets the settle run to its end: the spring. */
    private fun letSettle() = compose.mainClock.advanceTimeBy(2_000)

    @Test
    fun theTitleSettlesToo() {
        startFake()
        scroll(-120f)
        assertEquals(0.6f, behavior.collapsedFraction, 0.001f)
        fling()
        letSettle()
        assertEquals(1f, behavior.collapsedFraction, 0f)
    }

    @Test
    fun aNewDragStopsTheSettlingAtOnce() {
        startFake(collapsible = false)
        compose.mainClock.autoAdvance = false
        scroll(-120f)
        fling()
        repeat(6) { compose.mainClock.advanceTimeByFrame() }
        val before = compose.runOnIdle { behavior.hiddenFraction }
        assertTrue("it was on its way", before > 0.6f)

        compose.runOnIdle {
            // The finger comes back down 30px: the settling must stop where it is and follow the finger.
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, 30f), Offset.Zero, NestedScrollSource.UserInput)
        }
        val afterDrag = compose.runOnIdle { behavior.hiddenFraction }
        assertEquals(before - 0.15f, afterDrag, 0.02f)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("no animation while the finger is on the screen", afterDrag, compose.runOnIdle { behavior.hiddenFraction }, 0.001f)
    }

    @Test
    fun reduceMotionSettlesAtOnce() {
        startFake(collapsible = false, reduceMotion = true)
        compose.mainClock.autoAdvance = false
        scroll(-120f)
        fling()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a snap, not a slide", 1f, compose.runOnIdle { behavior.hiddenFraction }, 0f)
    }

    @Test
    fun withMotionOnASettleTakesLongerThanAFewFrames() {
        startFake(collapsible = false, reduceMotion = false)
        compose.mainClock.autoAdvance = false
        scroll(-120f)
        fling()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val early = compose.runOnIdle { behavior.hiddenFraction }
        assertTrue("still travelling after four frames: $early", early > 0.6f && early < 1f)
    }

    /** A theme change while the screen is open reaches the next settle: it is read then, not at creation. */
    @Test
    fun reduceMotionTurnedOnWhileTheScreenIsOpenIsUsed() {
        var reduced by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight, reduceMotion = reduced) {
                behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
                behavior.collapseDistance = collapsePx
                behavior.hideDistance = hidePx
                Box(Modifier.fillMaxSize())
            }
        }
        scroll(-120f)
        compose.runOnIdle { reduced = true }
        // The clock is stopped, so the change is announced by hand; one frame then hands the new motion over.
        compose.runOnIdle { Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeByFrame()
        fling()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the snap the user asked for", 1f, compose.runOnIdle { behavior.hiddenFraction }, 0f)
    }

    @Test
    fun theScrollStateSurvivesRecompositionAndRotation() {
        compose.mainClock.autoAdvance = false
        val tester = StateRestorationTester(compose)
        tester.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                behavior = rememberWeaveScrollBehavior(collapsible = true, hideOnScroll = true)
                behavior.collapseDistance = collapsePx
                behavior.hideDistance = hidePx
            }
        }
        compose.runOnIdle {
            // The first delta teaches the behaviour that this content scrolls; the title takes it in one event.
            behavior.nestedScrollConnection.onPreScroll(Offset(0f, -120f), NestedScrollSource.UserInput)
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, -120f), Offset.Zero, NestedScrollSource.UserInput)
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, -60f), Offset.Zero, NestedScrollSource.UserInput)
        }
        assertEquals(0.6f, behavior.collapsedFraction, 0.001f)
        assertEquals(0.3f, behavior.hiddenFraction, 0.001f)

        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle {
            assertEquals("the collapse before the rotation", 0.6f, behavior.collapsedFraction, 0.001f)
            assertEquals("the hide before the rotation", 0.3f, behavior.hiddenFraction, 0.001f)
            assertTrue(behavior.scrolledUnder)
        }
    }

    @Test
    fun aBarThatHasNotMeasuredItselfStillWorks() {
        startFake(collapsible = false)
        compose.runOnIdle {
            behavior.hideDistance = 0f
            behavior.nestedScrollConnection.onPostScroll(Offset(0f, -100f), Offset.Zero, NestedScrollSource.UserInput)
        }
        assertEquals("a zero distance is a pixel, not a crash or a division by zero", 1f, compose.runOnIdle { behavior.hiddenFraction }, 0f)
    }

    // endregion
    // region returning to the top from code

    private lateinit var listState: LazyListState
    private lateinit var scope: CoroutineScope
    private var rows by mutableStateOf(100)

    /** A real list wired to a behaviour that is told where the list is: what a tab tap or a filter needs. */
    private fun startWatchedList() {
        rows = 100
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                listState = rememberLazyListState()
                scope = rememberCoroutineScope()
                behavior = rememberWeaveScrollBehavior(collapsible = true, atTop = { !listState.canScrollBackward })
                behavior.collapseDistance = collapsePx
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize().nestedScroll(behavior.nestedScrollConnection).testTag(LIST)) {
                    items(rows) { Box(Modifier.fillMaxWidth().height(Weave.space.space6)) }
                }
            }
        }
        compose.waitForIdle()
    }

    /** A drag longer than the title's travel, so the list itself really scrolls. */
    private fun longDrag() = compose.onNodeWithTag(LIST).performTouchInput {
        swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.1f), durationMillis = 1_000)
    }

    @Test
    fun aRealListExpandsWhenCodeBringsItBackToTheTop() {
        startWatchedList()
        longDrag()
        compose.waitForIdle()
        assertTrue("the list really scrolled", compose.runOnIdle { listState.firstVisibleItemIndex > 0 })
        assertEquals("the drags collapsed it", 1f, fractions().first, 0.001f)

        // From code to the middle: the content is not at its top, so nothing expands.
        compose.runOnIdle { scope.launch { listState.scrollToItem(60) } }
        compose.waitForIdle()
        assertEquals("a jump away from the top expands nothing", 1f, fractions().first, 0.001f)

        // From code to the top: no nested scroll reports it, only atTop does.
        compose.runOnIdle { scope.launch { listState.scrollToItem(0) } }
        compose.waitForIdle()
        assertEquals("a jump to the top expands it", 0f, fractions().first, 0f)
        assertFalse("the content is at its top again", isUnder())
    }

    @Test
    fun aListThatGetsShorterExpandsTheTitle() {
        startWatchedList()
        longDrag()
        compose.waitForIdle()
        assertEquals(1f, fractions().first, 0.001f)

        compose.runOnIdle { rows = 0 }
        compose.waitForIdle()
        assertEquals("nothing is left, so the content is at its top", 0f, fractions().first, 0f)
    }

    private var atTop by mutableStateOf(false)

    /** The fake behaviour with the app's at-top word. */
    private fun startWatchedFake(atTopNow: Boolean = false) {
        atTop = atTopNow
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, mode = TemplateTheme.definition.defaultLight) {
                behavior = rememberWeaveScrollBehavior(collapsible = true, atTop = { atTop })
                behavior.collapseDistance = collapsePx
                behavior.hideDistance = hidePx
                Box(Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun aJumpToTheTopExpandsTheTitle() {
        startWatchedFake()
        scroll(-120f)
        fling()
        compose.waitForIdle()
        assertEquals("the gesture settled it", 1f, fractions().first, 0.001f)

        compose.runOnIdle { atTop = true }
        compose.waitForIdle()
        assertEquals("the title came back without a scroll", 0f, fractions().first, 0f)
        assertFalse("and it is not under the bar any more", isUnder())
    }

    @Test
    fun theStartOfAScrollFromTheTopExpandsNothing() {
        startWatchedFake(atTopNow = true)
        scroll(-40f)
        compose.waitForIdle()
        assertEquals("the title took the first pixels; atTop is still true but nothing expanded", 0.2f, fractions().first, 0.001f)
    }

    @Test
    fun aFingerAtTheTopKeepsTheTitleUntilItLeaves() {
        startWatchedFake()
        scroll(-120f)
        compose.runOnIdle { atTop = true }
        compose.waitForIdle()
        assertEquals("the finger owns the title", 0.6f, fractions().first, 0.001f)

        fling()
        compose.waitForIdle()
        assertEquals("released at the top, it expands", 0f, fractions().first, 0f)
    }

    // endregion
    private companion object {
        const val LIST = "list"
    }
}
