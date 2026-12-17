package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.weaveTrackColor
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The progress bar and the track its components rest on. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressBarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun progress() = compose.weaveSnapshot("WeaveProgress", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressBar(0.6f)
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveSpinner()
            }
            WeaveSkeleton(loading = true) { WeaveText("A title that is still loading") }
            WeaveSkeleton(loading = false) { WeaveText("Loaded title") }
        }
    }

    /** Every state of the redesigned bar: empty, part, full, buffered, labelled, unknown and recoloured. */
    @Test
    fun bar() = compose.weaveSnapshot("WeaveProgressBar_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressBar(0f)
            WeaveProgressBar(0.4f)
            WeaveProgressBar(1f)
            WeaveProgressBar(0.4f, buffer = 0.75f, label = "Uploading photos", showValue = true)
            WeaveProgressBar(null, label = "Uploading photos")
            WeaveProgressBar(0.6f, color = Weave.colors.success, label = "Backup finished", showValue = true)
        }
    }

    /** Long and non-English labels beside the value: the label gives way, the value is never cut. */
    @Test
    fun barLabels() = compose.weaveSnapshot("WeaveProgressBar_labels", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressBar(0.994f, label = "Uploading a very long list of holiday photographs from August", showValue = true)
            WeaveProgressBar(0.4f, label = "புகைப்படங்களைப் பதிவேற்றுகிறது", showValue = true)
            WeaveProgressBar(0.4f, label = "Photos upload हो रही हैं", showValue = true)
            WeaveProgressBar(null, label = "Finding the size of this upload", showValue = true)
            WeaveProgressBar(0.25f, showValue = true)
        }
    }

    /** An empty track must be seen in every mode: on the page, on a card and on a sheet. */
    @Test
    fun restingTracksShowInEveryMode() {
        val cases = TestThemes.behaviour.flatMap { t -> t.modes.map { t to it } }
        assertEquals(4, cases.size)
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        var track = Color.Unspecified
        compose.setContent { WeaveTheme(case.first, mode = case.second, reduceMotion = true, animateColors = false) { track = weaveTrackColor() } }
        val failures = cases.flatMap { c ->
            case = c
            compose.waitForIdle()
            listOf("background" to c.second.colors.background, "surface" to c.second.colors.surface, "sheetGround" to c.second.colors.sheetGround)
                .map { (name, ground) -> Triple(c, name, contrast(track, ground)) }
                .filter { it.third < 1.25f }
                .map { (_, name, ratio) -> "${c.first.name}/${c.second.key}: track on $name is $ratio:1" }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    /** Unknown with a label: the platform node carries the label and says "In progress" — nothing else. */
    @Test
    fun indeterminateSaysLabelThenInProgress() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            Column {
                WeaveProgressBar(null, Modifier.testTag("bar"), label = "Uploading")
                WeaveProgressBar(null, Modifier.testTag("bare"))
            }
        }
        compose.waitForIdle()
        val labelled = nodeInfo("bar")
        assertEquals("Uploading", labelled.contentDescription)
        assertEquals("In progress", labelled.stateDescription)
        assertEquals(null, labelled.rangeInfo)
        assertEquals("android.widget.ProgressBar", labelled.className)
        val bare = nodeInfo("bare")
        assertEquals(null, bare.contentDescription)
        assertEquals("In progress", bare.stateDescription)
        compose.assertWeaveA11y()
    }

    /** Known with a label and a value: one node says the label and the percentage once, never both number and range. */
    @Test
    fun determinateSaysLabelAndPercentOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveProgressBar(0.4f, Modifier.testTag("bar"), label = "Uploading", showValue = true)
        }
        compose.waitForIdle()
        val info = nodeInfo("bar")
        assertEquals("Uploading", info.contentDescription)
        assertEquals("40 percent.", info.stateDescription)
        assertEquals(0.4f, info.rangeInfo.current)
        assertEquals("the visible value is not a second node", 0, compose.onAllNodesWithText("40%").fetchSemanticsNodes().size)
        assertEquals("the visible label is not a second node", 0, compose.onAllNodesWithText("Uploading").fetchSemanticsNodes().size)
        assertEquals("the words are still drawn", 1, compose.onAllNodesWithText("Uploading", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals("the value is still drawn", 1, compose.onAllNodesWithText("40%", useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    /** Real-life values: NaN is unknown, infinities and overshoots clamp — and none of them crashes. */
    @Test
    fun oddValuesDrawAndSaySomethingSensible() {
        var progress by mutableStateOf<Float?>(0.4f)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            view = LocalView.current
            WeaveProgressBar(progress, Modifier.testTag("bar"), label = "Uploading", showValue = true)
        }
        fun settled(value: Float?, state: String?, range: Float?) {
            progress = value
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(1_000)
            val info = nodeInfo("bar")
            assertEquals("progress $value state", state, info.stateDescription)
            assertEquals("progress $value range", range, info.rangeInfo?.current)
        }
        settled(Float.NaN, "In progress", null)
        settled(Float.POSITIVE_INFINITY, "100 percent.", 1f)
        settled(-0.2f, "0 percent.", 0f)
        settled(1.7f, "100 percent.", 1f)
        settled(Float.NEGATIVE_INFINITY, "0 percent.", 0f)
    }

    /** 99.4% and 99.9% are "99%", on screen and spoken; 100% is said only at the end. */
    @Test
    fun ninetyNinePointFourIs99Not100() {
        var progress by mutableStateOf<Float?>(0.994f)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveProgressBar(progress, Modifier.testTag("bar"), showValue = true)
        }
        compose.waitForIdle()
        assertEquals("99 percent.", nodeInfo("bar").stateDescription)
        assertEquals(1, compose.onAllNodesWithText("99%", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("100%", useUnmergedTree = true).fetchSemanticsNodes().size)
        progress = 0.999f
        compose.waitForIdle()
        assertEquals("99 percent.", nodeInfo("bar").stateDescription)
        progress = 1f
        compose.waitForIdle()
        assertEquals("100 percent.", nodeInfo("bar").stateDescription)
        assertEquals(1, compose.onAllNodesWithText("100%", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    /** The buffer fill sits behind the progress fill, and a buffer below progress draws nothing extra. */
    @Test
    fun bufferDrawsBehindProgressAndNotBeyondIt() {
        var fill = Color.Unspecified
        var buffered = Color.Unspecified
        var track = Color.Unspecified
        var progress by mutableStateOf(0.4f)
        var buffer by mutableStateOf<Float?>(0.75f)
        compose.setWeaveContent(reduceMotion = true) {
            fill = Weave.colors.accent
            buffered = Weave.colors.borderStrong
            track = weaveTrackColor()
            WeaveProgressBar(progress, Modifier.testTag("bar"), buffer = buffer)
        }
        compose.waitForIdle()
        val pixels = pixels("bar")
        val y = pixels.height / 2
        fun at(fraction: Float) = pixels[(pixels.width * fraction).toInt(), y]
        assertTrue("progress at 20%: ${at(0.2f)}", distance(at(0.2f), fill) < distance(at(0.2f), buffered))
        assertTrue("buffer at 60%: ${at(0.6f)}", distance(at(0.6f), buffered) < distance(at(0.6f), track) && distance(at(0.6f), buffered) < distance(at(0.6f), fill))
        assertTrue("track at 90%: ${at(0.9f)}", distance(at(0.9f), track) < distance(at(0.9f), buffered))
        buffer = 0.2f
        compose.waitForIdle()
        val below = pixels("bar")
        val at60 = below[(below.width * 0.6f).toInt(), below.height / 2]
        assertTrue("a buffer below progress adds nothing at 60%: $at60", distance(at60, track) < distance(at60, buffered))
    }

    /** First appearance fills from empty; under reduce motion the bar is at its value at once and then still. */
    @Test
    fun firstFrameFillsFromEmptyAndReduceMotionSnaps() {
        var fill = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            fill = Weave.colors.accent
            WeaveProgressBar(0.6f, Modifier.testTag("bar"))
        }
        compose.mainClock.advanceTimeByFrame()
        val first = filledFraction("bar", fill)
        assertTrue("the first frame is on its way from empty, not settled: $first", first < 0.5f)
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("settled at 60%: ${filledFraction("bar", fill)}", abs(filledFraction("bar", fill) - 0.6f) < 0.03f)
    }

    /** Reduce motion: a determinate bar rests at its value; an unknown bar is a still segment in the middle, which no share done can look like. */
    @Test
    fun reduceMotionHoldsStillWithTheSegmentInTheMiddle() {
        var fill = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            fill = Weave.colors.accent
            Column {
                WeaveProgressBar(0.4f, Modifier.testTag("known"))
                WeaveProgressBar(null, Modifier.testTag("unknown"))
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("known at 40%", abs(filledFraction("known", fill) - 0.4f) < 0.03f)
        val unknown = filledFraction("unknown", fill)
        assertTrue("unknown is a 30% segment: $unknown", abs(unknown - 0.3f) < 0.04f)
        val segment = pixels("unknown")
        val y = segment.height / 2
        fun filledAt(share: Float) = distance(segment[(segment.width * share).toInt(), y], fill) < 0.05f
        assertEquals("only the middle is filled", listOf(false, false, true, true, true, false, false), listOf(0.05f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f, 0.95f).map(::filledAt))
        val before = pixels("unknown")
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("nothing moves under reduce motion", 0, differing(pixels("unknown"), before))
    }

    /** Known ↔ unknown halfway: no frame is empty or full, and the bar ends where it was told. */
    @Test
    fun switchingKnownAndUnknownNeverEmptiesOrFills() {
        var fill = Color.Unspecified
        var progress by mutableStateOf<Float?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            fill = Weave.colors.accent
            WeaveProgressBar(progress, Modifier.testTag("bar"))
        }
        compose.mainClock.advanceTimeBy(1_200)
        // A capture draws the bar as the last frame did, with the segment well inside the track.
        val sweeping = filledFraction("bar", fill)
        assertTrue("the segment is sweeping inside the track: $sweeping", sweeping in 0.05f..0.95f)
        // Hand over to a known 40%.
        progress = 0.4f
        Snapshot.sendApplyNotifications()
        val seenToKnown = (0 until 24).map {
            compose.mainClock.advanceTimeByFrame()
            filledFraction("bar", fill)
        }
        assertTrue("no empty or full frame handing over: $seenToKnown", seenToKnown.all { it in 0.02f..0.98f })
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("ends at 40%", abs(filledFraction("bar", fill) - 0.4f) < 0.03f)
        // And back: the fill hands over to the moving segment without emptying or filling the bar.
        progress = null
        Snapshot.sendApplyNotifications()
        val seenToUnknown = (0 until 24).map {
            compose.mainClock.advanceTimeByFrame()
            filledFraction("bar", fill)
        }
        assertTrue("no empty or full frame handing back: $seenToUnknown", seenToUnknown.all { it in 0.02f..0.98f })
        compose.mainClock.advanceTimeBy(1_200)
        assertTrue("the segment is moving again", filledFraction("bar", fill) < 0.9f)
        // Interrupting the other way, halfway to a new value, still ends at the value that was asked for.
        progress = 0.9f
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(60)
        progress = 0.25f
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("ends at 25% after the interruption", abs(filledFraction("bar", fill) - 0.25f) < 0.03f)
    }

    /** At rest a known bar asks for no frames: its picture does not change and it does not recompose. */
    @Test
    fun knownBarAtRestAsksForNoFrames() {
        var compositions = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            compositions++
            WeaveProgressBar(0.4f, Modifier.testTag("bar"))
        }
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compositions
        val first = pixels("bar")
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("no frame of rest recomposes", settled, compositions)
        assertEquals("no frame of rest redraws", 0, differing(pixels("bar"), first))
    }

    /** An unknown bar in a lazy list that has scrolled away is not composed at all, so its loop costs nothing. */
    @Test
    fun unknownBarScrolledAwayInALazyListCostsNothing() {
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.testTag("list").height(Weave.space.space18 * 2)) {
                item { WeaveProgressBar(null, Modifier.testTag("lazybar")) }
                items(40) { WeaveText("Row $it") }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithTag("lazybar").fetchSemanticsNodes().size)
        compose.onNodeWithTag("list").performScrollToIndex(40)
        compose.waitForIdle()
        assertEquals("scrolled away, the bar is gone from the tree", 0, compose.onAllNodesWithTag("lazybar").fetchSemanticsNodes().size)
    }

    /** Adding the label opens it over several frames and removing it closes it the same way — no hard cut. */
    @Test
    fun labelOpensAndClosesWithMotion() {
        var label by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveProgressBar(0.4f, Modifier.testTag("bar"), label = label)
        }
        compose.mainClock.advanceTimeBy(1_000)
        val closed = heightOf("bar")
        label = "Uploading"
        val opening = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            heightOf("bar")
        }
        assertTrue("closed height is the bar alone", closed < opening.max())
        assertTrue("opening takes more than four heights: ${opening.distinct()}", opening.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        val open = heightOf("bar")
        label = null
        val closing = (0 until 40).map {
            compose.mainClock.advanceTimeByFrame()
            heightOf("bar")
        }
        assertTrue("closing takes more than four heights: ${closing.distinct()}", closing.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("back to the closed height", closed, heightOf("bar"))
        assertTrue("it was open in between", open > closed)
    }

    /** A long label yields the line to the value, which keeps its whole width at the end edge. */
    @Test
    fun longLabelGivesWayAndTheValueIsNeverCut() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProgressBar(
                0.4f,
                Modifier.testTag("bar"),
                label = "Uploading a very long list of holiday photographs from August to the family album",
                showValue = true,
            )
        }
        compose.waitForIdle()
        val bar = compose.onNodeWithTag("bar", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val value = compose.onNodeWithText("40%", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val label = compose.onNodeWithText("Uploading a very long list of holiday photographs from August to the family album", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals("the value ends where the bar ends", bar.right, value.right)
        assertTrue("the label stays inside the bar", label.left >= bar.left && label.right - value.left <= 0)
        assertTrue("the label is two lines at most, so it is shorter than the whole bar: ${label.height} of ${bar.height}", label.height < bar.height)
        compose.onNodeWithTag("bar").assertIsDisplayed()
    }

    /** The value's digits are equal-width, so the count does not tremble as it changes. */
    @Test
    fun valueDigitsAreEqualWidth() {
        var progress by mutableStateOf<Float?>(0.11f)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProgressBar(progress, Modifier.testTag("bar"), showValue = true)
        }
        compose.waitForIdle()
        val eleven = compose.onNodeWithText("11%", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width
        progress = 0.99f
        compose.waitForIdle()
        val ninetyNine = compose.onNodeWithText("99%", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width
        assertEquals("11% and 99% are the same width", eleven, ninetyNine)
    }

    /** Right to left the bar fills from the right, and the still unknown segment stays in the middle. */
    @Test
    fun fillsFromTheRightInRtl() {
        var fill = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            fill = Weave.colors.accent
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column {
                    WeaveProgressBar(0.4f, Modifier.testTag("known"))
                    WeaveProgressBar(null, Modifier.testTag("unknown"))
                }
            }
        }
        compose.waitForIdle()
        val known = pixels("known")
        val y = known.height / 2
        assertTrue("the right side is filled", distance(known[(known.width * 0.8f).toInt(), y], fill) < 0.05f)
        assertTrue("the left side is track", distance(known[(known.width * 0.2f).toInt(), y], fill) > 0.1f)
        val unknown = pixels("unknown")
        assertTrue("the unknown segment is in the middle", distance(unknown[unknown.width / 2, y], fill) < 0.05f)
        assertTrue("and not at the right", distance(unknown[(unknown.width * 0.95f).toInt(), y], fill) > 0.1f)
    }

    /** Changing the colour fades it: some frame in between is neither the old colour nor the new. */
    @Test
    fun colourChangeFades() {
        var fill = Color.Unspecified
        var other = Color.Unspecified
        var colour by mutableStateOf<Color?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            fill = Weave.colors.accent
            other = Weave.colors.success
            WeaveProgressBar(0.6f, Modifier.testTag("bar"), color = colour ?: Weave.colors.accent)
        }
        compose.mainClock.advanceTimeBy(1_000)
        colour = other
        var faded = false
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            val p = pixels("bar")
            val mid = p[(p.width * 0.3f).toInt(), p.height / 2]
            if (distance(mid, fill) > 0.04f && distance(mid, other) > 0.04f) faded = true
        }
        assertTrue("some frame is between the two colours", faded)
        compose.mainClock.advanceTimeBy(1_000)
        val settled = pixels("bar")
        assertTrue("and it settles on the new colour", distance(settled[(settled.width * 0.3f).toInt(), settled.height / 2], other) < 0.03f)
    }

    /** What the platform's own accessibility node says: the thing TalkBack reads. */
    private fun nodeInfo(tag: String): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the bar node is not in the tree" }
    }

    private var view: View? = null

    private fun pixels(tag: String) = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun heightOf(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height

    /** The share of the bar's middle row painted in [fill]. */
    private fun filledFraction(tag: String, fill: Color): Float {
        val pixels = pixels(tag)
        val y = pixels.height / 2
        var filled = 0
        for (x in 0 until pixels.width) {
            if (distance(pixels[x, y], fill) < 0.08f) filled++
        }
        return filled.toFloat() / pixels.width
    }

    private fun distance(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun differing(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                if (distance(a[x, y], b[x, y]) > 0.02f) count++
            }
        }
        return count
    }

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    /** A whole percent shows as itself: 0.53 is a hair below 53 hundredths in a Float, and must not read "52%". */
    @Test
    fun everyWholePercentShowsAsItself() {
        var progress by mutableStateOf(0f)
        compose.setWeaveContent(reduceMotion = true) { WeaveProgressBar(progress, showValue = true) }
        val wrong = (0..100).filter { percent ->
            progress = percent / 100f
            compose.waitForIdle()
            compose.onAllNodesWithText("$percent%", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
        assertEquals(emptyList<Int>(), wrong)
    }

    /** The value stands above the end of the bar, with a label beside it or without. */
    @Test
    fun theValueStandsAtTheEndWithoutALabel() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProgressBar(0.4f, Modifier.width(Weave.space.space18 * 3).testTag("bar"), showValue = true)
        }
        val value = compose.onNodeWithText("40%", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val bar = compose.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
        assertEquals(bar.right, value.right, 1f)
    }

    /** After a hand-over from a half-full bar the segment still crosses the whole track, not only its far part. */
    @Test
    fun theSegmentCrossesTheWholeTrackAfterAHandOver() {
        var fill = Color.Unspecified
        var progress by mutableStateOf<Float?>(0.8f)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            fill = Weave.colors.accent
            WeaveProgressBar(progress, Modifier.testTag("bar"))
        }
        compose.mainClock.advanceTimeBy(2_000)
        progress = null
        Snapshot.sendApplyNotifications()
        var start = false
        var end = false
        repeat(120) {
            compose.mainClock.advanceTimeBy(64)
            val pixels = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
            val y = pixels.height / 2
            if (pixels[pixels.width / 20, y] == fill) start = true
            if (pixels[pixels.width * 19 / 20, y] == fill) end = true
        }
        assertTrue("it reaches the end", end)
        assertTrue("it reaches the start", start)
    }
}
