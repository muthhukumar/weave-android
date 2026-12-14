package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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

/** The WeaveOptionSheet demo composes in every theme, opens with its far-down choice visible and filters with search. */
@RunWith(RobolectricTestRunner::class)
class WeaveOptionSheetDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveOptionSheetDemo() } }

    @Test
    fun searchesAndPicksAnOption() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveOptionSheetDemo() } }
        compose.onNodeWithText("Choose language").performClick()
        compose.onNodeWithText("Swahili").assertExists()
        val search = compose.onNode(hasSetTextAction())
        search.performClick()
        search.performTextInput("tam")
        compose.waitForIdle()
        compose.onNodeWithText("Tamil").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Selected: Tamil").assertExists()
    }
}
