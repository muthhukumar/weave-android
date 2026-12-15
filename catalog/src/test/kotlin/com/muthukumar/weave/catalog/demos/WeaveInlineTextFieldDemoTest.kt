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
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The demo in the catalog's scrolling column. */
@Composable
private fun ScrollableDemo(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Weave.space.screenGutter)) { content() }
}

/** The WeaveInlineTextField demo composes in every theme, opens calm and shows a disabled field. */
@RunWith(RobolectricTestRunner::class)
class WeaveInlineTextFieldDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { ScrollableDemo { WeaveInlineTextFieldDemo() } }

    @Test
    fun opensCalmAndHasDisabledFields() {
        compose.setWeaveContent { ScrollableDemo { WeaveInlineTextFieldDemo() } }
        compose.waitForIdle()
        val editable = SemanticsMatcher("has editable text") { it.config.contains(SemanticsProperties.EditableText) }
        val fields = compose.onAllNodes(editable, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("no field takes focus on open", fields.none { it.config.getOrNull(SemanticsProperties.Focused) == true })
        assertTrue("a disabled field is shown", fields.any { it.config.contains(SemanticsProperties.Disabled) })
    }
}
