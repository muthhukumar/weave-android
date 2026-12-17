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

@Composable
private fun ScrollableEntryDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSearchEntry demo renders in every theme and reports taps. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchEntryDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableEntryDemo { WeaveSearchEntryDemo() } }

    @Test
    fun tappingTheEntryCallsOnClick() {
        compose.setWeaveContent { ScrollableEntryDemo { WeaveSearchEntryDemo() } }
        compose.onNodeWithText("Search tasks and projects").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("opened:1").assertExists()
    }
}
