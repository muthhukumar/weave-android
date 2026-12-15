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
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** The WeaveKeypad demo: keys enter and delete digits, the left key answers, and disabled keys do nothing. */
@RunWith(RobolectricTestRunner::class)
class WeaveKeypadDemoTest {
    @get:Rule val compose = createComposeRule()

    private fun key(tag: String, keypad: String) =
        compose.onNode(hasTestTag(tag) and hasAnyAncestor(hasTestTag(keypad)), useUnmergedTree = true)

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveKeypadDemo() } }

    @Test
    fun noDemoTakesFocusWhenThePageOpens() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveKeypadDemo() } }
        compose.waitForIdle()
        val focused = compose.onAllNodes(
            SemanticsMatcher("focused") { it.config.getOrNull(SemanticsProperties.Focused) == true },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assert(focused.isEmpty()) { "the demo opened with ${focused.size} focused node(s)" }
    }

    @Test
    fun keysEnterDeleteAndTheLeftKeyAnswerWhileDisabledKeysStaySilent() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveKeypadDemo() } }
        compose.onNodeWithText("Entered: —").assertExists()
        key("weave-keypad-key-5", "demo-keypad-main").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Entered: 5").assertExists()
        key("weave-keypad-key-1", "demo-keypad-disabled").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Entered: 5").assertExists()
        key("weave-keypad-key-delete", "demo-keypad-main").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Entered: —").assertExists()
        compose.onNodeWithContentDescription("Use fingerprint").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Fingerprint requested").assertExists()
    }
}
