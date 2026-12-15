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

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The search scopes demo renders in every theme and picks a new scope with its count. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchScopesDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSearchScopesDemo() } }

    @Test
    fun tappingAScopeChoosesItAndShowsItsCount() {
        compose.setWeaveContent { ScrollableDemo { WeaveSearchScopesDemo() } }
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Tasks").assertExists()
        compose.onNodeWithContentDescription("Notes, 3").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Notes").assertExists()
    }
}
