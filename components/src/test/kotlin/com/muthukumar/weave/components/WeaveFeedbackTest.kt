package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
                WeaveProgressRing(0.42f)
                WeaveProgressRing(0.8f, size = Weave.size.iconLg, showNumber = false)
                WeaveSpinner()
            }
            WeaveSkeleton(loading = true) { WeaveText("A title that is still loading") }
            WeaveSkeleton(loading = false) { WeaveText("Loaded title") }
            WeaveThinking(verbs = listOf("Thinking"))
        }
    }

    @Test
    fun messages() = compose.weaveSnapshot("WeaveMessages", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBanner("You're offline. Changes sync later.", tone = WeaveTone.Warning, onDismiss = {})
            WeaveSnackbar("Task deleted", actionLabel = "Undo")
            WeaveSnackbarHost(remember { WeaveSnackbarHostState() })
            WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") }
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
}
