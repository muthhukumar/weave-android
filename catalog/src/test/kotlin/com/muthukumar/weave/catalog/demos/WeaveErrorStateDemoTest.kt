package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.performClick
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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

/** The WeaveErrorState demo composes in every theme and its details button really opens the details. */
@RunWith(RobolectricTestRunner::class)
class WeaveErrorStateDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveErrorStateDemo() } }

    @Test
    fun itsShowDetailsOpensTheDetails() {
        compose.setWeaveContent { ScrollableDemo { WeaveErrorStateDemo() } }
        compose.onNodeWithText("java.net.UnknownHostException: api.example.com").assertDoesNotExist()
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("java.net.UnknownHostException: api.example.com").assertExists()
        compose.onNodeWithText("Hide details").assertExists()
    }
}
