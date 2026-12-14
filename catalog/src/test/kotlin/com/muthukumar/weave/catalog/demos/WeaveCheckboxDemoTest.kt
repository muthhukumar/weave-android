package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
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

/** The checkbox demo composes in every theme and its interactive checkbox stays usable. */
@RunWith(RobolectricTestRunner::class)
class WeaveCheckboxDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveCheckboxDemo() }
    }

    @Test
    fun tickingTheCheckboxChangesIt() {
        compose.setWeaveContent { Column(Modifier.verticalScroll(rememberScrollState())) { WeaveCheckboxDemo() } }
        compose.onNodeWithText("Remember this device").performScrollTo().assertIsOn().performClick()
        compose.onNodeWithText("Remember this device").assertIsOff()
    }
}
