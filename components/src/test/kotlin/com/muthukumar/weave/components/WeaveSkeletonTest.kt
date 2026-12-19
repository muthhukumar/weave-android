package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The loading placeholder: its ground and its shimmer. */
@RunWith(RobolectricTestRunner::class)
class WeaveSkeletonTest {
    @get:Rule val compose = createComposeRule()

    /** A loading skeleton paints exactly the theme's `skeleton` role: one fill, never a tint drawn twice. */
    @Test
    fun skeletonPaintsTheSkeletonRole() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        compose.setContent {
            WeaveTheme(case.first, mode = case.second, reduceMotion = true) {
                WeaveSkeleton(loading = true, modifier = Modifier.testTag("skeleton")) {
                    Box(Modifier.size(Weave.size.touchMin))
                }
            }
        }
        for (c in cases) {
            case = c
            compose.waitForIdle()
            val expected = c.second.colors.skeleton
            val pixels = compose.onNodeWithTag("skeleton").captureToImage().toPixelMap()
            val centre = pixels[pixels.width / 2, pixels.height / 2]
            val close = abs(centre.red - expected.red) <= TOLERANCE &&
                abs(centre.green - expected.green) <= TOLERANCE &&
                abs(centre.blue - expected.blue) <= TOLERANCE
            assertTrue("${c.first.name}/${c.second.key}: centre $centre, skeleton $expected", close)
        }
    }
    /**
     * The shimmer must be seen: in every mode the sweep changes the middle of the placeholder by a visible contrast,
     * and the highlight is somewhere on the row in every frame (no pause between two sweeps).
     * And it must be clean: inside a group the block fills its row to the corners, so nothing of the group's surface
     * shows beside it in any frame.
     */
    @Test
    fun skeletonShimmerIsVisibleAndFillsItsRow() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(case.first, mode = case.second, reduceMotion = false, animateColors = false) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveGroup(Modifier.width(Weave.space.space18 * 2).testTag("group")) {
                        repeat(3) { i ->
                            item { WeaveSkeleton(loading = true, Modifier.testTag("row$i").fillMaxWidth()) { WeaveListRow("Plan the week", subtitle = "Today") } }
                        }
                    }
                }
            }
        }
        for (c in cases) {
            case = c
            Snapshot.sendApplyNotifications()
            compose.mainClock.advanceTimeBy(1_000)
            val colors = c.second.colors
            val name = "${c.first.name}/${c.second.key}"
            var strongest = 1f
            var weakestFrame = Float.MAX_VALUE
            repeat(SHIMMER_SAMPLES) {
                compose.mainClock.advanceTimeBy(SHIMMER_STEP_MS)
                val middle = compose.onNodeWithTag("row1").captureToImage().toPixelMap()
                strongest = maxOf(strongest, contrast(middle[middle.width / 2, middle.height / 2], colors.skeleton))
                weakestFrame = minOf(weakestFrame, (0 until middle.width).maxOf { contrast(middle[it, middle.height / 2], colors.skeleton) })
                // The middle row is square: its very corners are placeholder, not surface.
                for (x in listOf(0, middle.width - 1)) for (y in listOf(1, middle.height - 2)) {
                    assertSkeletonOver(colors, middle[x, y], "$name row corner $x,$y")
                }
                // The group's round corner fades from the placeholder straight to the page, with no light rim.
                val group = compose.onNodeWithTag("group").captureToImage().toPixelMap()
                for (x in 0 until CORNER) for (y in 0 until CORNER) assertSkeletonOver(colors, group[x, y], "$name group corner $x,$y")
            }
            assertTrue("$name: the shimmer's contrast over the skeleton is $strongest", strongest >= SHIMMER_MIN)
            assertTrue("$name: between two sweeps the contrast drops to $weakestFrame", weakestFrame >= SHIMMER_MIN)
        }
    }
    /** The placeholder at rest, and the loaded content it gives way to. */
    @Test
    fun skeleton() = compose.weaveSnapshot("WeaveSkeleton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSkeleton(loading = true) { WeaveText("A title that is still loading") }
            WeaveSkeleton(loading = false) { WeaveText("Loaded title") }
            WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.size.touchMin)) }
        }
    }

    /**
     * While covered, the content is out of the accessibility tree a reader or keyboard travels, a tap on it does
     * nothing, and it comes back in the first frame the cover starts to fade.
     */
    @Test
    fun coveredContentIsHiddenUntappableAndReturnsAsTheCoverFades() {
        var loading by mutableStateOf(true)
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading, Modifier.testTag("skeleton")) {
                WeaveButton("HiddenButton", { clicks++ }, Modifier.testTag("button"))
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertTrue("covered content is hidden from accessibility", isHidden("button"))
        assertEquals("the cover says it is loading", 1, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        compose.onNodeWithTag("button", useUnmergedTree = true).performTouchInput { click(center) }
        assertEquals("a tap while covered does nothing", 0, clicks)
        compose.assertWeaveA11y()
        loading = false
        Snapshot.sendApplyNotifications()
        // The first frame starts the fade (the target changes); within the next few the cover is
        // below opaque, the content is back and the announcement is gone, while it is still fading.
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("back as the cover starts to fade", !isHidden("button"))
        assertEquals(0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("button").performTouchInput { click(center) }
        assertEquals("uncovered, the tap lands", 1, clicks)
    }

    /** Nested skeletons: the outermost loading skeleton alone announces its label. */
    @Test
    fun onlyTheOutermostSkeletonAnnounces() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading = true, modifier = Modifier.testTag("outer"), loadingLabel = "Loading photos") {
                Column {
                    WeaveText("Behind the cover")
                    WeaveSkeleton(loading = true, modifier = Modifier.testTag("inner")) { WeaveText("Inner content") }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithContentDescription("Loading photos").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        val inner = compose.onNodeWithTag("inner", useUnmergedTree = true).fetchSemanticsNode().config
        assertNull("the inner skeleton is silent", inner.getOrNull(SemanticsProperties.ContentDescription))
        val outer = compose.onNodeWithTag("outer").fetchSemanticsNode().config
        assertEquals(listOf("Loading photos"), outer[SemanticsProperties.ContentDescription])
    }

    /** Ten sibling skeletons each say "Loading" — the behaviour the KDoc tells callers to group around. */
    @Test
    fun tenSiblingSkeletonsSayLoadingTenTimes() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                repeat(10) {
                    WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.space.space8)) }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(10, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
    }

    /** The grouped form the KDoc recommends: one outer skeleton over the rows says "Loading" once. */
    @Test
    fun oneSkeletonAroundTenRowsSaysLoadingOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSkeleton(loading = true) {
                Column {
                    repeat(10) {
                        WeaveSkeleton(loading = true) { Box(Modifier.size(Weave.space.space8)) }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
    }

    /** True when the tagged node or a semantics ancestor of it is hidden from accessibility. */
    private fun isHidden(tag: String): Boolean {
        var node: androidx.compose.ui.semantics.SemanticsNode? =
            compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        while (node != null) {
            if (node.config.contains(SemanticsProperties.HideFromAccessibility)) return true
            node = node.parent
        }
        return false
    }

    /** [pixel] is the placeholder (anywhere in its sweep), the page, or an anti-aliased mix of the two. */
    private fun assertSkeletonOver(colors: WeaveColors, pixel: Color, where: String) {
        val closest = (0..10).minOf { sweep ->
            val fill = lerp(colors.skeleton, colors.text, 0.017f * sweep)
            (0..20).minOf { mix -> distance(lerp(colors.background, fill, mix / 20f), pixel) }
        }
        assertTrue("$where shows $pixel", closest <= 0.02f)
    }

    private fun distance(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }
    private companion object {
        /** One 8-bit step either way, for colour-space rounding. */
        const val TOLERANCE = 1.5f / 255f

        /** The least contrast between the sweep and the placeholder that reads as movement at a glance. */
        const val SHIMMER_MIN = 1.15f
        const val SHIMMER_SAMPLES = 24
        const val SHIMMER_STEP_MS = 96L
        const val CORNER = 12
    }

    /** Tab and a focus request both pass over what the cover hides, and focus that was inside leaves it. */
    @Test
    fun theKeyboardCannotReachCoveredContent() {
        var loading by mutableStateOf(false)
        val requester = FocusRequester()
        var focused = false
        compose.setContent {
            CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                NorthstarTheme(reduceMotion = true) {
                    WeaveSkeleton(loading) {
                        WeaveButton("Open", {}, Modifier.focusRequester(requester).onFocusChanged { focused = it.hasFocus })
                    }
                }
            }
        }
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("reachable while it shows", focused)
        loading = true
        compose.waitForIdle()
        assertTrue("focus leaves as it is covered", !focused)
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("not reachable while covered", !focused)
        loading = false
        compose.waitForIdle()
        compose.runOnIdle { requester.requestFocus() }
        compose.waitForIdle()
        assertTrue("reachable again", focused)
    }

    private object KeyboardMode : InputModeManager {
        override val inputMode: InputMode = InputMode.Keyboard
        override fun requestInputMode(inputMode: InputMode): Boolean = true
    }

    @Test
    fun skeletonShapesSnapshot() = compose.weaveSnapshot("WeaveSkeleton_shapes", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSkeletonGroup {
            Column(Modifier.fillMaxWidth()) {
                WeaveSkeletonHeader()
                WeaveGroup {
                    item { WeaveSkeletonRow(index = 0) }
                    item { WeaveSkeletonRow(index = 1) }
                }
                WeaveSkeletonText(
                    Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                    lines = 3,
                )
            }
        }
    }

    /** The row skeleton has exactly the height of the loaded row it stands in for. */
    @Test
    fun rowSkeletonHeightMatchesTheLoadedRow() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.fillMaxWidth()) {
                    WeaveListRow("Plan the week", Modifier.testTag("loaded"), subtitle = "Today", onClick = {})
                    WeaveSkeletonGroup {
                        WeaveSkeletonRow(Modifier.testTag("skeleton"), index = 0)
                    }
                }
            }
        }
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded").getBoundsInRoot().height.value
        val skeleton = compose.onNodeWithTag("skeleton").getBoundsInRoot().height.value
        assertEquals("skeleton row is the loaded row's height", loaded, skeleton, 0.5f)
    }

    /** Every shape in one group shows the highlight at the same screen x. */
    @Test
    fun sharedClockPutsTheHighlightAtTheSameXInEveryShape() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.background(Weave.colors.background)) {
                    WeaveSkeletonGroup {
                        Column(Modifier.fillMaxWidth()) {
                            WeaveSkeletonRow(Modifier.testTag("sk-row"), index = 0, leading = false)
                            WeaveSkeletonRow(Modifier.testTag("sk-text"), index = 3, leading = false)
                        }
                    }
                }
            }
        }
        fun peakX(tag: String): Float {
            val map = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            var best = 0f
            for (y in 0 until map.height) for (x in 0 until map.width) best = maxOf(best, map[x, y].luminance())
            var sum = 0f; var count = 0
            for (y in 0 until map.height) for (x in 0 until map.width) {
                if (map[x, y].luminance() >= best - 0.004f) { sum += x; count++ }
            }
            return if (count == 0) -1f else sum / count
        }
        var text = -1f
        var row = -1f
        for (frame in 0 until 80) {
            compose.mainClock.advanceTimeByFrame()
            val p = peakX("sk-text")
            if (p in 150f..210f) {
                text = p
                row = peakX("sk-row")
                break
            }
        }
        assertTrue("a highlight passed through the middle: $text", text in 150f..210f)
        assertEquals("the highlight sits at the same screen x in both: $row vs $text", text, row, 4f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    /** Under reduce motion the shapes stay still, with no sweep and no pulse. */
    @Test
    fun skeletonShapesHoldStillUnderReduceMotion() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSkeletonGroup {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveSkeletonRow(Modifier.testTag("sk-still"), index = 0)
                        WeaveSkeletonText(lines = 2)
                    }
                }
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        fun pixels() = compose.onNodeWithTag("sk-still").captureToImage().toPixelMap().let { m ->
            List(m.height) { y -> List(m.width) { x -> m[x, y] } }
        }
        val first = pixels()
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the skeleton does not move under reduce motion", first, pixels())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
