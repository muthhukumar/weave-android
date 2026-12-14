package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The WeaveTopBar demo composes in every theme: the collapsing list and the selection flow included. */
@RunWith(RobolectricTestRunner::class)
class WeaveTopBarDemoTest {
    @get:Rule val compose = createComposeRule()

    /** The demo is taller than a phone screen, so the test gives it the scroll the catalog page would. */
    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck {
        Column(Modifier.verticalScroll(rememberScrollState())) { WeaveTopBarDemo() }
    }
}
