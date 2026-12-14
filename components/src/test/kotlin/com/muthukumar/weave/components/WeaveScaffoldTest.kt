package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A screen's frame in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveScaffoldTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @androidx.compose.runtime.Composable get() = listOf(
            WeaveNavItem(Weave.icons.check, "Today"),
            WeaveNavItem(Weave.icons.calendar, "Upcoming"),
            WeaveNavItem(Weave.icons.search, "Search"),
        )

    @Test
    fun scaffold() = compose.weaveSnapshot("WeaveScaffold", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, 0, {}) },
                floatingAction = { WeaveFab(Weave.icons.add, "New task", {}) },
            ) { WeaveText("Content", Modifier) }
        }
    }
}
