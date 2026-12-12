package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.weaveTrackColor
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Progress, loading, empty and message components. */
@RunWith(RobolectricTestRunner::class)
class WeaveFeedbackTest {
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

    @Test
    fun messages() = compose.weaveSnapshot("WeaveMessages", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBanner("You're offline. Changes sync later.", tone = WeaveTone.Warning, onDismiss = {})
            WeaveSnackbar("Task deleted", actionLabel = "Undo")
            WeaveSnackbarHost(remember { WeaveSnackbarHostState() })
        }
    }

    @Test
    fun emptyState() = compose.weaveSnapshot("WeaveEmptyState", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {})
    }

    @Test
    fun snackbarActionIsReported() {
        val state = WeaveSnackbarHostState()
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveSnackbarHost(state) } }
        val result = CoroutineScope(Dispatchers.Main).async { state.show("Task deleted", "Undo") }
        compose.waitForIdle()
        compose.onNodeWithText("Task deleted").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(WeaveSnackbarResult.ActionPerformed, runBlocking { result.await() })
    }

    /** An empty track must be seen in every mode: on the page, on a card and on a sheet. */
    @Test
    fun restingTracksShowInEveryMode() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        assertEquals(8, cases.size)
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

    /** Two deletes in a row: the second message takes the first one's place, with its own working action. */
    @Test
    fun aNewSnackbarReplacesTheOneShowing() {
        val state = WeaveSnackbarHostState()
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveSnackbarHost(state) } }
        val scope = CoroutineScope(Dispatchers.Main)
        val first = scope.async { state.show("Deleted A", "Undo") }
        compose.waitForIdle()
        val second = scope.async { state.show("Deleted B", "Undo") }
        compose.waitForIdle()
        assertEquals(WeaveSnackbarResult.Dismissed, runBlocking { first.await() })
        compose.onNodeWithText("Deleted A").assertDoesNotExist()
        compose.onNodeWithText("Deleted B").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(WeaveSnackbarResult.ActionPerformed, runBlocking { second.await() })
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
