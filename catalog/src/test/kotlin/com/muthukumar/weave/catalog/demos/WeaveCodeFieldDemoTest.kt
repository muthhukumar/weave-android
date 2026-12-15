package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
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

/** The WeaveCodeField demo: 123456 verifies, another code shows an error, and nothing takes focus at the start. */
@RunWith(RobolectricTestRunner::class)
class WeaveCodeFieldDemoTest {
    @get:Rule val compose = createComposeRule()

    private val mainField = hasSetTextAction() and SemanticsMatcher("verification code field") { node ->
        node.config.getOrNull(SemanticsProperties.HintText)?.contains("Verification code") == true
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveCodeFieldDemo() } }

    @Test
    fun noDemoTakesFocusWhenThePageOpens() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveCodeFieldDemo() } }
        compose.waitForIdle()
        val focused = compose.onAllNodes(
            SemanticsMatcher("focused") { it.config.getOrNull(SemanticsProperties.Focused) == true },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assert(focused.isEmpty()) { "the demo opened with ${focused.size} focused node(s)" }
    }

    @Test
    fun acceptsTheRightCodeAndShowsAnErrorForAnother() {
        compose.setWeaveContent(reduceMotion = true) { ScrollableDemo { WeaveCodeFieldDemo() } }
        compose.onNode(mainField, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        compose.onNode(mainField, useUnmergedTree = true).performTextInput("000000")
        compose.waitForIdle()
        compose.onNodeWithText("Incorrect code").assertExists()
        compose.onNode(mainField, useUnmergedTree = true).performKeyInput {
            repeat(6) { pressKey(Key.Backspace) }
        }
        compose.waitForIdle()
        compose.onNode(mainField, useUnmergedTree = true).performTextInput("123456")
        compose.waitForIdle()
        compose.onNodeWithText("Verified").assertExists()
    }
}
