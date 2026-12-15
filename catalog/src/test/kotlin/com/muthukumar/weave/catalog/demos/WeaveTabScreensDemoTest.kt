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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveTabScreens demo composes in every theme and switches tabs. */
@RunWith(RobolectricTestRunner::class)
class WeaveTabScreensDemoTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun scroll(content: @Composable () -> Unit) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { scroll { WeaveTabScreensDemo() } }

    @Test
    fun tappingASearchTabShowsItsContent() {
        compose.setWeaveContent { scroll { WeaveTabScreensDemo() } }
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Search keeps its own scroll and text while Inbox is open.").assertExists()
    }
}
