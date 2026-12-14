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

/** The WeaveSheetPages demo composes in every theme and steps through its stack with Back. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetPagesDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSheetPagesDemo() } }

    @Test
    fun opensPagesAndStepsBack() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSheetPagesDemo() } }
        compose.onNodeWithText("Open settings pages").performClick()
        compose.onNodeWithText("Choose theme").assertExists()
        compose.onNodeWithText("Choose theme").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Theme").assertExists()
        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Choose theme").assertExists()
        compose.onNodeWithContentDescription("Close").assertExists()
    }
}
