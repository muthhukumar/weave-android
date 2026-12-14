package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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

/** Messages and the snackbar host: what shows, what replaces what. */
@RunWith(RobolectricTestRunner::class)
class WeaveSnackbarHostTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun messages() = compose.weaveSnapshot("WeaveMessages", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBanner("You're offline. Changes sync later.", tone = WeaveTone.Warning, onDismiss = {})
            WeaveSnackbar("Task deleted", actionLabel = "Undo")
            WeaveSnackbarHost(remember { WeaveSnackbarHostState() })
        }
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
}
