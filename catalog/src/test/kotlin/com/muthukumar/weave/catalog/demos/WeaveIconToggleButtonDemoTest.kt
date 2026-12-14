package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveIconToggleButton demo composes in every theme, and its favourite really turns on and off. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconToggleButtonDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveIconToggleButtonDemo() }

    /** The demo keeps its own state: the favourite starts on and a tap turns it off, then on again. */
    @Test
    fun itsFavouriteTurnsOnAndOff() {
        compose.setWeaveContent { WeaveIconToggleButtonDemo() }
        val favourite = compose.onNodeWithContentDescription("Favourite")
        favourite.assertIsOn().performClick().assertIsOff()
        favourite.performClick().assertIsOn()
    }
}