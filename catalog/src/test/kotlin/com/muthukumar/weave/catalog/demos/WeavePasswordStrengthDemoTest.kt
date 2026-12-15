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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun Scrollable(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeavePasswordStrength demo composes in every theme and shows its field, meter and hints. */
@RunWith(RobolectricTestRunner::class)
class WeavePasswordStrengthDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { Scrollable { WeavePasswordStrengthDemo() } }

    @Test
    fun showsTheMeterAndTheHintsStillToMeet() {
        compose.setWeaveContent { Scrollable { WeavePasswordStrengthDemo() } }
        compose.onNodeWithText("Use 8 or more characters", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Add a number", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Add a symbol", useUnmergedTree = true).assertExists()
        assertTrue(
            "the strength levels section is shown",
            compose.onAllNodesWithText("Strength levels", substring = true, ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
