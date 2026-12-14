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

/** The list row demo composes in every theme and works: a long press starts selection, a tap ticks a row. */
@RunWith(RobolectricTestRunner::class)
class WeaveListRowDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        // Taller than a phone: the page scrolls, exactly as the catalog shows it.
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveListRowDemo() }
    }

    @Test
    fun aLongPressStartsSelectionAndATapTicksTheRow() {
        compose.setWeaveContent { Column(Modifier.verticalScroll(rememberScrollState())) { WeaveListRowDemo() } }
        // Outside selection mode the row is no checkbox at all.
        compose.onNodeWithText("Invoice 204").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
        compose.onNodeWithText("Invoice 204").performScrollTo().performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Invoice 204")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        // The whole list is in selection mode now, and a tap is the tick.
        compose.onNodeWithText("Invoice 205")
            .performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()
        compose.onNodeWithText("Invoice 205")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
    }
}