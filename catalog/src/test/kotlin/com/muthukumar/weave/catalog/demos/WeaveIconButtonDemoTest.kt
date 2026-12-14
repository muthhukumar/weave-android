package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveIconButton demo composes in every theme, and shows the loading state and a badge it claims to. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconButtonDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveIconButtonDemo() }

    /** The demo's loading button really is loading, and its badged one really says the count. */
    @Test
    fun showsTheStatesItClaims() {
        compose.setWeaveContent { WeaveIconButtonDemo() }
        compose.onNodeWithContentDescription("Sync, loading").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Inbox with three new").assert(
            SemanticsMatcher("the badge says three new") { node ->
                node.config[SemanticsProperties.ContentDescription].contains("3 new")
            },
        )
        compose.onNodeWithContentDescription("Delete unavailable").assertIsNotEnabled()
    }
}