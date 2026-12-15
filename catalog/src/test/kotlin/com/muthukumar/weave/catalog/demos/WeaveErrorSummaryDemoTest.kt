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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveErrorSummary demo composes in every theme and its interactive section removes a row. */
@RunWith(RobolectricTestRunner::class)
class WeaveErrorSummaryDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveErrorSummaryDemo() } }

    @Test
    fun showsOneSeveralAndLongErrorsAndRemovesOne() {
        compose.setWeaveContent { ScrollableDemo { WeaveErrorSummaryDemo() } }
        for (text in listOf("Enter your email address", "Enter your full name", "Enter a 10-digit mobile number", "Use at least 8 characters")) {
            assertTrue("$text is in the demo", compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        }
        compose.onNodeWithText("Enter your full name").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Enter your full name").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Enter a 10-digit mobile number").fetchSemanticsNodes().isNotEmpty())
    }
}
