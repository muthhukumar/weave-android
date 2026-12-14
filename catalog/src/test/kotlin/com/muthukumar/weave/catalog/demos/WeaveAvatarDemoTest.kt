package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveAvatar demo composes in every theme, and its camera button really changes a photo. */
@RunWith(RobolectricTestRunner::class)
class WeaveAvatarDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveAvatarDemo() }

    /** The demo's own state follows its button: nothing says "Photo updated" until a camera is tapped. */
    @Test
    fun itsCameraButtonsChangeAPhoto() {
        compose.weaveRenderCheck { WeaveAvatarDemo() }
        compose.onNodeWithText("Photo updated").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Change photo")[0].performClick()
        compose.onNodeWithText("Photo updated").assertExists()
    }
}