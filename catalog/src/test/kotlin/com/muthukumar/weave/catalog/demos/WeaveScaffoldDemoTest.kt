package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveScaffold demo composes in every theme with a bottom bar, a rail and a floating action. */
@RunWith(RobolectricTestRunner::class)
class WeaveScaffoldDemoTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun scroll(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { scroll { WeaveScaffoldDemo() } }

    @Test
    fun itsFloatingActionShowsASnackbar() {
        compose.setWeaveContent(reduceMotion = true) { scroll { WeaveScaffoldDemo() } }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Add").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Task added").assertExists()
    }
}
