package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The section header demo composes in every theme, and its closing headers close. */
@RunWith(RobolectricTestRunner::class)
class WeaveSectionHeaderDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveSectionHeaderDemo() }
    }

    @Test
    fun aClosingHeaderSaysWhenItIsClosed() {
        compose.setWeaveContent { Column(Modifier.verticalScroll(rememberScrollState())) { WeaveSectionHeaderDemo() } }
        val header = compose.onNodeWithText("THIS WEEK").performScrollTo()
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        header.performClick()
        compose.waitForIdle()
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }
}
