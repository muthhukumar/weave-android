package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSyncIndicator demo composes in every theme and its retry button advances the live indicator. */
@RunWith(RobolectricTestRunner::class)
class WeaveSyncIndicatorDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSyncIndicatorDemo() } }

    @Test
    fun retryAdvancesTheInteractiveIndicatorAndAResetFailureCanRetryAgain() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSyncIndicatorDemo() } }
        compose.onNodeWithText("Retry presses: 0").assertExists()
        compose.onNodeWithText("Sync failed · Retry").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Retry presses: 1").assertExists()
        compose.onNodeWithText("Reset to failed").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed · Retry").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Retry presses: 2").assertExists()
        compose.onNodeWithText("Finish sync").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed · Retry").assertDoesNotExist()
    }
}
