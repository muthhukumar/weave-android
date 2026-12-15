package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The theme reveal applies the change once and cleans up. */
@RunWith(RobolectricTestRunner::class)
class WeaveThemeRevealTest {
    @get:Rule val compose = createComposeRule()

    /** The reveal captures the old look, applies the change once, and ends with nothing drawn over the new one. */
    @Test
    fun themeRevealAppliesTheChangeAndCleansUp() {
        val state = WeaveThemeRevealState()
        var label by mutableStateOf("Light")
        var changes = 0
        lateinit var scope: CoroutineScope
        compose.setContent {
            scope = rememberCoroutineScope()
            NorthstarTheme { WeaveThemeReveal(state) { WeaveText(label) } }
        }
        compose.waitForIdle()
        val done = compose.runOnUiThread { scope.async { state.reveal(Offset.Zero) { label = "Dark"; changes++ } } }
        compose.waitUntil(5_000) { done.isCompleted }
        assertEquals(1, changes)
        compose.onNodeWithText("Dark").assertExists()
        assertEquals(null, state.snapshot)
        assertEquals(false, state.capturing)
    }
}
