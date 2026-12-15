package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The radio list demo composes in every theme, moves its choice and ignores the disabled option. */
@RunWith(RobolectricTestRunner::class)
class WeaveRadioListDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveRadioListDemo() }
    }

    @Test
    fun tappingMovesTheChoiceAndTheDisabledOptionIgnoresIt() {
        compose.setWeaveContent { Column(Modifier.verticalScroll(rememberScrollState())) { WeaveRadioListDemo() } }
        compose.onNodeWithText("Standard delivery").performScrollTo().assertIsSelected()
        compose.onNodeWithText("Pickup at the store").performTouchInput { click() }
        compose.onNodeWithText("Standard delivery").assertIsSelected()
        compose.onNodeWithText("Express delivery").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithText("Standard delivery").assertIsNotSelected()
    }
}
