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

/** The WeaveConnectionRow demo composes in every theme and its live row connects and opens. */
@RunWith(RobolectricTestRunner::class)
class WeaveConnectionRowDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveConnectionRowDemo() } }

    @Test
    fun theActionTogglesTheConnectionAndATapOnTheRowOpensIt() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveConnectionRowDemo() } }
        compose.onNodeWithText("Row opens: 0").assertExists()
        compose.onNodeWithContentDescription("Connect Figma").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Disconnect Figma").assertExists()
        compose.onNodeWithText("Connected · Workspace: Northstar").assertExists()
        compose.onNodeWithText("Figma").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Row opens: 1").assertExists()
        // Right after the first tap this one would be its double tap, which the row ignores.
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Disconnect Figma").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Connect Figma").assertExists()
    }
}
