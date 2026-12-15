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

/** The demo in the catalog's own scrolling column, which is what the page gives it. */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveTextField demo composes in every theme, and its clear and read-only fields behave as shown. */
@RunWith(RobolectricTestRunner::class)
class WeaveTextFieldDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveTextFieldDemo() } }

    @Test
    fun showsTheStatesItClaims() {
        compose.setWeaveContent { ScrollableDemo { WeaveTextFieldDemo() } }
        compose.onNodeWithText("At least 3 letters", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("₹", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("kg", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("31/80", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Clear Search terms", useUnmergedTree = true).performClick()
        compose.onNodeWithText("Locked value", useUnmergedTree = true).assertExists()
        // The clear button cleared the search terms: the field is empty now, so the clear button is gone.
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Clear Search terms").assertDoesNotExist()
    }
}
