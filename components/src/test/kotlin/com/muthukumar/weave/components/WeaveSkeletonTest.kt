package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import kotlin.math.abs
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
}
