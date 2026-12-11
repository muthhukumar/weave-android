package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlin.math.abs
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

    private companion object {
        /** One 8-bit step either way, for colour-space rounding. */
        const val TOLERANCE = 1.5f / 255f
    }
}
