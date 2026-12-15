package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveDurationStyle
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/** WeaveCountdownText: seconds on the edge, finish exactly on time, lifecycle, restarts and announcements. */
@RunWith(RobolectricTestRunner::class)
class WeaveCountdownTextTest {
    @get:Rule val compose = createComposeRule()

    private val base: Instant = Instant.parse("2026-12-15T10:00:00Z")

    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: LifecycleRegistry get() = registry
    }

    private val countdownText = SemanticsMatcher("countdown text") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { "Resend in" in it.text } == true ||
            node.config.getOrNull(SemanticsProperties.Text)?.any { "1:30" in it.text } == true
    }

    // region snapshots

    @Test
    fun running() = compose.weaveSnapshot("WeaveCountdownText", weaveVariants(TestThemes.all)) {
        CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
            WeaveCountdownText(
                until = base.plusSeconds(30),
                finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
            )
        }
    }

    @Test
    fun finishedSnapshot() = compose.weaveSnapshot("WeaveCountdownText_finished", weaveVariants(TestThemes.all)) {
        CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
            WeaveCountdownText(
                until = base.minusSeconds(1),
                finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
            )
        }
    }
    // endregion

    // region ticking

    @Test
    fun ticksOnTheSecondsEdgeRoundsUpAndShowsEachSecondOnce() {
        var now = base.plusMillis(200)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = base.plusSeconds(30),
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        // 29.8 s left rounds up to 30.
        compose.onNodeWithText("Resend in 0:30").assertExists()

        fun advance(millis: Long) {
            now = now.plusMillis(millis)
            compose.mainClock.advanceTimeBy(millis)
            compose.mainClock.advanceTimeByFrame()
        }
        fun shown(): String = compose.onNode(countdownText).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }
        // Seven tenths of a second later it has not reached the second edge yet.
        advance(700)
        assertEquals("Resend in 0:30", shown())
        // At the edge it drops by one, once.
        advance(100)
        assertEquals("Resend in 0:29", shown())
        val seen = mutableListOf(shown())
        repeat(5) {
            advance(1_000)
            seen += shown()
        }
        assertEquals(
            listOf("Resend in 0:29", "Resend in 0:28", "Resend in 0:27", "Resend in 0:26", "Resend in 0:25", "Resend in 0:24"),
            seen,
        )
    }

    @Test
    fun finishedArrivesExactlyWhenTheTimeIsOverNotASecondEarly() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = base.plusSeconds(2),
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:02").assertExists()
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:01").assertExists()
        // One millisecond before the end it still shows the last second, not finished.
        now = base.plusMillis(1_999)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:01").assertExists()
        compose.onAllNodesWithText("Resend code", useUnmergedTree = true).assertCountEquals(0)
        // At the instant itself finished is shown.
        now = base.plusSeconds(2)
        compose.mainClock.advanceTimeBy(20)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onAllNodes(countdownText).assertCountEquals(0)
    }

    @Test
    fun untilInThePastShowsFinishedAtOnceWithoutMotionOrAnnouncement() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
                WeaveCountdownText(
                    until = base.minusSeconds(5),
                    finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
        compose.onAllNodes(countdownText).assertCountEquals(0)
        // It was already over when it appeared, so nothing is a live region and nothing is announced.
        assertEquals(
            0,
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true)
                .fetchSemanticsNodes().size,
        )
    }

    @Test
    fun tenMinutesInTheBackgroundIsRightAtOnceOnReturnAndNothingTicksMeanwhile() {
        var clock = base
        var reads = 0
        val owner = TestLifecycleOwner()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(
                LocalWeaveCountdownNow provides { reads++; clock },
                LocalLifecycleOwner provides owner,
            ) {
                WeaveCountdownText(
                    until = base.plusSeconds(3_600),
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 1:00:00").assertExists()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        compose.mainClock.advanceTimeBy(100)
        val before = reads
        clock = base.plusSeconds(600)
        compose.mainClock.advanceTimeBy(600_000)
        assertEquals("no tick while not in front", before, reads)
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        // Ten minutes passed while away, so it reads 50:00 immediately, not 59:59 or a count from the old tick.
        compose.onNodeWithText("Resend in 50:00").assertExists()
    }

    @Test
    fun aCountdownThatRanOutWhileAwayShowsFinishedAtOnceOnReturn() {
        var clock = base
        val owner = TestLifecycleOwner()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(
                LocalWeaveCountdownNow provides { clock },
                LocalLifecycleOwner provides owner,
            ) {
                WeaveCountdownText(
                    until = base.plusSeconds(300),
                    finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 5:00").assertExists()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        compose.mainClock.advanceTimeBy(100)
        clock = base.plusSeconds(600)
        compose.mainClock.advanceTimeBy(600_000)
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
        val live = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals("finished arrived from running, so it is announced once", 1, live.size)
    }

    @Test
    fun aNewUntilStartsOverAlsoFromFinished() {
        var now = base
        var until by mutableStateOf(base.plusSeconds(30))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = until,
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:30").assertExists()
        // A new until while running replaces the time at once.
        until = base.plusSeconds(60)
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 1:00").assertExists()
        // Run out, then send the code again: it starts over from the new until.
        now = base.plusSeconds(60)
        compose.mainClock.advanceTimeBy(60_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
        now = base.plusSeconds(70)
        until = base.plusSeconds(85)
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Resend in 0:15").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onAllNodesWithText("Resend code", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun changingUntilInTheMiddleOfTheFinishFadeEndsOnTheNewRunningText() {
        var now = base
        var until by mutableStateOf(base.plusSeconds(1))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = until,
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:01").assertExists()
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // Mid-fade, a new until arrives.
        now = base.plusSeconds(3)
        until = base.plusSeconds(13)
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Resend in 0:10").assertExists()
        compose.onAllNodesWithText("Resend code", useUnmergedTree = true).assertCountEquals(0)
    }
    // endregion

    // region layout and motion

    @Test
    fun digitsAreTabularAndTheTextDoesNotShakeWhileCounting() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = base.plusSeconds(30),
                    finished = { WeaveText("Resend code") },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun textNode(): SemanticsNode = compose.onNode(countdownText).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        textNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val style = layouts.first().layoutInput.style
        assertTrue("tabular figures are on: " + style.fontFeatureSettings, style.fontFeatureSettings?.contains("tnum") == true)
        val width30 = textNode().size.width
        val height = textNode().size.height
        now = base.plusSeconds(11)
        compose.mainClock.advanceTimeBy(11_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:19").assertExists()
        val width19 = textNode().size.width
        assertEquals("the text keeps its width while counting", width30, width19)
        assertEquals("the line keeps its height while counting", height, textNode().size.height)
    }

    @Test
    fun theLineKeepsItsHeightWhenFinishedIsTheSameLine() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box(Modifier.testTag("host")) {
                CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                    WeaveCountdownText(
                        until = base.plusSeconds(1),
                        finished = { WeaveText("Resend code", style = Weave.type.body.withTabularFigures()) },
                    )
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun height(): Float = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        val running = height()
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
        assertEquals("a same-line finished keeps the line height", running, height(), 0.5f)
    }

    @Test
    fun aTallerFinishedButtonOpensWithMotion() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Box(Modifier.testTag("host")) {
                CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                    WeaveCountdownText(
                        until = base.plusSeconds(1),
                        finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                    )
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun height(): Float = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        val running = height()
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        val heights = compose.weaveFrames(90) { height() }
        assertTrue("a taller button opens through more than four heights: $heights", heights.distinct().size > 4)
        val finalHeight = heights.last()
        assertTrue("the finished button is taller: running=$running final=$finalHeight", finalHeight > running)
    }

    @Test
    fun aTallerFinishedButtonReachesFullHeightAtOnceUnderReduceMotion() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.testTag("host")) {
                CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                    WeaveCountdownText(
                        until = base.plusSeconds(1),
                        finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                    )
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val running = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        val heights = compose.weaveFrames(20) {
            compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.height
        }
        val full = heights.max()
        assertTrue("height snaps under reduce motion: $heights", heights.indexOf(full) <= 2)
        assertTrue("it reaches the taller height: running=$running full=$full", full > running)
        compose.onNodeWithText("Resend code", useUnmergedTree = true).assertExists()
    }
    // endregion

    // region semantics and accessibility

    @Test
    fun runningIsNotALiveRegionAndFinishedArrivingIsOnePoliteAnnouncement() {
        var now = base
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { now }) {
                WeaveCountdownText(
                    until = base.plusSeconds(2),
                    finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun live(): Int = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertEquals("the running text is not a live region", 0, live())
        now = base.plusSeconds(1)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Resend in 0:01").assertExists()
        assertEquals("a tick is not announced", 0, live())
        now = base.plusSeconds(2)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        // While the old words are still fading out they are not offered to TalkBack.
        val probe = compose.weaveProbe()
        if (probe.lines().any { "Resend in" in it }) {
            val old = probe.lines().first { "Resend in" in it }
            assertTrue("the outgoing running words are hidden:\n$probe", "NOT OFFERED" in old)
        }
        compose.mainClock.advanceTimeBy(2_000)
        val regions = compose.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite),
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertEquals("finished is one polite live region", 1, regions.size)
        compose.onAllNodes(countdownText).assertCountEquals(0)
    }

    @Test
    fun theAccessibilityServiceHearsTheRunningWordsOnce() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
                WeaveCountdownText(
                    until = base.plusSeconds(30),
                    finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                )
            }
        }
        val node = compose.onNode(countdownText).fetchSemanticsNode()
        lateinit var info: AccessibilityNodeInfo
        compose.runOnIdle {
            val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
            info = requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "node not in the platform tree" }
        }
        assertEquals("Resend in 0:30", info.text?.toString())
        assertTrue("the running text is visible to TalkBack", info.isVisibleToUser)
    }

    @Test
    fun answersForItsIntrinsicHeightInARow() {
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
                    Column(Modifier.width(Weave.space.space18 * 5)) {
                        WeaveCountdownText(
                            until = base.plusSeconds(30),
                            modifier = Modifier.testTag("plain"),
                            finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                        )
                        Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                            WeaveCountdownText(
                                until = base.plusSeconds(30),
                                finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("plain height $plain", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
    }

    @Test
    fun allStatesPassTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalWeaveCountdownNow provides { base }) {
                WeaveCountdownText(
                    until = base.plusSeconds(30),
                    finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                )
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun aLongWrappedFormatRightToLeftAtDoubleTextIsNotClipped() {
        val formatText = "மீண்டும் அனுப்ப இன்னும் நேரம்"
        compose.setContent {
            val density = LocalDensity.current
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                CompositionLocalProvider(
                    LocalWeaveCountdownNow provides { base },
                    LocalDensity provides Density(density.density, 2f),
                    LocalLayoutDirection provides LayoutDirection.Rtl,
                ) {
                    Box(Modifier.testTag("host")) {
                        WeaveCountdownText(
                            until = base.plusSeconds(90),
                            format = { d -> formatText + " " + WeaveFormat.duration(d, WeaveDurationStyle.Clock) },
                            finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.assertWeaveA11y()
        compose.onNodeWithText(formatText + " 1:30", useUnmergedTree = true).assertExists()
    }
    // endregion
}
