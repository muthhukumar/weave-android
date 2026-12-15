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

/** The WeaveDetailRow demo composes in every theme, and a blank value shows no second line. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailRowDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveDetailRowDemo() } }

    @Test
    fun aBlankValueShowsOnlyTheLabel() {
        compose.setWeaveContent { ScrollableDemo { WeaveDetailRowDemo() } }
        compose.onNodeWithText("Branch").assertExists()
        compose.onNodeWithText("").assertDoesNotExist()
    }
}
