package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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

/** The WeavePinDots demo: a wrong PIN shakes and clears, Reset clears the error, and 2468 unlocks. */
@RunWith(RobolectricTestRunner::class)
class WeavePinDotsDemoTest {
    @get:Rule val compose = createComposeRule()

    private fun digit(d: Char) {
        compose.onNodeWithTag("weave-keypad-key-$d", useUnmergedTree = true).performClick()
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeavePinDotsDemo() } }

    @Test
    fun noDemoTakesFocusWhenThePageOpens() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeavePinDotsDemo() } }
        compose.waitForIdle()
        val focused = compose.onAllNodes(
            SemanticsMatcher("focused") { it.config.getOrNull(SemanticsProperties.Focused) == true },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assert(focused.isEmpty()) { "the demo opened with ${focused.size} focused node(s)" }
    }

    @Test
    fun aWrongPinShakesAndClearsResetClearsTheErrorAndTheRightPinUnlocks() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeavePinDotsDemo() } }
        compose.onNodeWithContentDescription("PIN, 0 of 4 entered").assertExists()
        repeat(4) { digit('1') }
        compose.onNodeWithText("Wrong PIN. Try again.").assertExists()
        compose.onNodeWithContentDescription("PIN, 0 of 4 entered, error").assertExists()
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Enter your PIN").assertExists()
        compose.onNodeWithContentDescription("PIN, 0 of 4 entered").assertExists()
        for (d in "2468") digit(d)
        compose.onNodeWithText("Unlocked").assertExists()
        compose.onNodeWithContentDescription("PIN, 4 of 4 entered").assertExists()
    }
}
