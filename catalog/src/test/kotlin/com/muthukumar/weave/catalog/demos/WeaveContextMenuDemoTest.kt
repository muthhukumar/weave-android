package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveContextMenu demo composes in every theme, in both modes, and passes the accessibility check. */
@RunWith(RobolectricTestRunner::class)
class WeaveContextMenuDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveContextMenuDemo() }
}
