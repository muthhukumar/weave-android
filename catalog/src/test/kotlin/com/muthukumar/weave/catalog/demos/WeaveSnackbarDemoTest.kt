package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it (see `ComponentPage`). */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSnackbar demo composes in every theme, every tone included. */
@RunWith(RobolectricTestRunner::class)
class WeaveSnackbarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSnackbarDemo() } }

    @Test
    fun everyToneIsShown() {
        compose.setWeaveContent { ScrollableDemo { WeaveSnackbarDemo() } }
        for (message in listOf("Task deleted", "Upload finished", "Link copied", "Backup finished", "Working offline", "Couldn't send")) {
            assertTrue(
                "$message is in the demo",
                compose.onAllNodesWithText(message, substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
            )
        }
    }
}
