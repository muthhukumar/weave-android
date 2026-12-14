package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveAvatarStack demo composes in every theme, and its stack really opens. */
@RunWith(RobolectricTestRunner::class)
class WeaveAvatarStackDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() =
        compose.weaveRenderCheck {
            Column(Modifier.verticalScroll(rememberScrollState())) { WeaveAvatarStackDemo() }
        }

    /** The demo's own state follows its stack: nothing says "Stack opened" until the stack is tapped. */
    @Test
    fun itsStackReallyOpens() {
        compose.weaveRenderCheck {
            Column(Modifier.verticalScroll(rememberScrollState())) { WeaveAvatarStackDemo() }
        }
        compose.onNodeWithText("Stack opened").assertDoesNotExist()
        compose.onNode(hasContentDescription("Priya Raman, முத்து குமார் and 1 other") and hasClickAction()).performScrollTo().performClick()
        compose.onNodeWithText("Stack opened").assertExists()
    }
}
