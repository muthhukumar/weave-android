package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The lazy group demo composes in every theme, and its selection mode works from a long press. */
@RunWith(RobolectricTestRunner::class)
class WeaveLazyGroupDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        // Taller than a phone: the page scrolls, exactly as the catalog shows it.
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveLazyGroupDemo() }
    }

    @Test
    fun aLongPressStartsSelectionAndTheVisibleRowsTick() {
        compose.setWeaveContent { Column(Modifier.verticalScroll(rememberScrollState())) { WeaveLazyGroupDemo() } }
        compose.onNodeWithText("Invoice 204").performScrollTo().performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Invoice 204")
            .performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        compose.onNodeWithText("Invoice 205").performScrollTo().performClick()
        compose.onNodeWithText("Invoice 205")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }
}
