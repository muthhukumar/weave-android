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

/** The WeaveFullScreenSheet demo composes in every theme and both its task states open. */
@RunWith(RobolectricTestRunner::class)
class WeaveFullScreenSheetDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveFullScreenSheetDemo() } }

    @Test
    fun opensTheTaskAndSavingStates() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveFullScreenSheetDemo() } }
        compose.onNodeWithText("New task").performClick()
        compose.onNodeWithText("What needs doing?").assertExists()
        compose.onNodeWithText("Create").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("What needs doing?").assertDoesNotExist()

        compose.onNodeWithText("Saving task").performClick()
        compose.onNodeWithText("Changes are saved when you finish.").assertExists()
        compose.onNodeWithText("Save").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Changes are saved when you finish.").assertDoesNotExist()
    }
}
