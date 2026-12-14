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

/** The WeaveSheet demo composes in every theme; its sheets open over the page and its persistent panel stays put. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSheetDemo() } }

    @Test
    fun opensEachSheetOverThePage() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveSheetDemo() } }
        compose.onNodeWithText("Content sheet").performClick()
        compose.onNodeWithText("Sort by").assertExists()
        compose.onNodeWithText("Apply").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sort by").assertDoesNotExist()

        compose.onNodeWithText("Half and Full sheet").performClick()
        compose.onNodeWithText("Filters").assertExists()
        compose.onNodeWithText("Reset").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Filters").assertDoesNotExist()

        compose.onNodeWithText("Sheet on this window").performClick()
        compose.onNodeWithText("Show results").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Show results").assertDoesNotExist()
    }
}
