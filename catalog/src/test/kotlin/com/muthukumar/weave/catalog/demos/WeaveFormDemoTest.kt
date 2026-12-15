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
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun ScrollableFormDemo() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { WeaveFormDemo() }
}

/** The WeaveForm demo: sign-up, conditional company field, errors, and fixing them until the summary closes. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableFormDemo() }

    @Test
    fun theConditionalFieldAppearsInTheMiddle() {
        compose.setWeaveContent { ScrollableFormDemo() }
        assertTrue(compose.onAllNodesWithText("Company name", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithContentDescription("Signing up for work").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Company name", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithContentDescription("Signing up for work").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Company name", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun submittingEmptyShowsTheSummaryAndFixingEveryFieldClosesIt() {
        compose.setWeaveContent { ScrollableFormDemo() }
        compose.onNodeWithText("Create account").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fix these to continue").assertExists()
        for (message in listOf(
            "Enter your full name",
            "Enter a 10-digit mobile number",
            "Enter a valid email address",
            "Use at least 8 characters",
        )) {
            assertTrue("$message shows on the field and in the summary", compose.onAllNodesWithText(message).fetchSemanticsNodes().size >= 2)
        }
        val texts = listOf("Aarav", "98765 43210", "aarav@example.com", "weavepass", "weavepass")
        for ((index, text) in texts.withIndex()) {
            compose.onAllNodes(hasSetTextAction())[index].performScrollTo().performTextInput(text)
            compose.waitForIdle()
        }
        compose.onNodeWithText("Fix these to continue").assertDoesNotExist()
        compose.onNodeWithText("Enter your full name").assertDoesNotExist()
        compose.onNodeWithText("Passwords don't match").assertDoesNotExist()
    }
}
