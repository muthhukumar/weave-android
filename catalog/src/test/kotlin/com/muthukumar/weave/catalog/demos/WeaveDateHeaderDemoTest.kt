package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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

/** The WeaveDateHeader demo composes in every theme and says today in words, with its total beside it. */
@RunWith(RobolectricTestRunner::class)
class WeaveDateHeaderDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveDateHeaderDemo() } }

    /** The catalog's own day reads like a day ("Today", not a date) and the total is there to read beside it. */
    @Test
    fun todayIsSaidInWords() {
        compose.setWeaveContent { ScrollableDemo { WeaveDateHeaderDemo() } }
        compose.onAllNodesWithText("Today", useUnmergedTree = true)[0].assertIsDisplayed()
        compose.onAllNodesWithText("₹1,200.50", useUnmergedTree = true)[0].assertIsDisplayed()
    }
}
