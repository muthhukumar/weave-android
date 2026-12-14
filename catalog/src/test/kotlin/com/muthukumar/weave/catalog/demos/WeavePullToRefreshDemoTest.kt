package com.muthukumar.weave.catalog.demos

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeavePullToRefresh demo composes in every theme with nothing clipped. */
@RunWith(RobolectricTestRunner::class)
class WeavePullToRefreshDemoTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeavePullToRefreshDemo() }
}
