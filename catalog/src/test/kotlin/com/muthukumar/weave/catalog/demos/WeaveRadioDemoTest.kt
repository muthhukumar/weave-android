package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The radio demo composes in every theme and a tap moves the chosen radio. */
@RunWith(RobolectricTestRunner::class)
class WeaveRadioDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveRadioDemo() }
    }

    @Test
    fun tappingARadioSelectsIt() {
        compose.setWeaveContent { Box(Modifier.testTag("page").verticalScroll(rememberScrollState())) { WeaveRadioDemo() } }
        val express = compose.onNodeWithContentDescription("Express delivery")
        express.performScrollTo().assertIsNotSelected().performClick()
        express.assertIsSelected()
        compose.onNodeWithContentDescription("Standard delivery").assertIsNotSelected()
    }
}
