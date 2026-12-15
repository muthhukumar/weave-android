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
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's own scrolling column, which is what the page gives it. */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveSearchField demo composes in every theme, opens calm and runs the onSearch result count. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchFieldDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveSearchFieldDemo() } }

    @Test
    fun opensCalmAndCountsResultsOnSearch() {
        compose.setWeaveContent { ScrollableDemo { WeaveSearchFieldDemo() } }
        compose.waitForIdle()
        val fields = compose.onAllNodes(hasSetTextAction(), useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("no field takes focus on open", fields.none { it.config.getOrNull(SemanticsProperties.Focused) == true })
        compose.onNodeWithText("Press Search to see matching tasks").assertExists()
        val search = compose.onNode(hasSetTextAction() and hasAnyAncestor(hasTestTag(SEARCH_DEMO_FIELD_TAG)), useUnmergedTree = true)
        search.requestFocus()
        search.performTextInput("water")
        search.performImeAction()
        compose.waitForIdle()
        compose.onNodeWithText("2 of 5 tasks match \"water\"").assertExists()
    }
}
