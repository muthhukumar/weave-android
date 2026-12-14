package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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

/** The WeavePasswordField demo composes in every theme and toggles its first password. */
@RunWith(RobolectricTestRunner::class)
class WeavePasswordFieldDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeavePasswordFieldDemo() } }

    @Test
    fun showsTheStatesItClaims() {
        compose.setWeaveContent { ScrollableDemo { WeavePasswordFieldDemo() } }
        compose.onNodeWithText("That password is too short", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithContentDescription("Show password", useUnmergedTree = true)[0].performClick()
        compose.onNodeWithContentDescription("Hide password", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Use 8 or more characters", useUnmergedTree = true).assertExists()
    }
}
