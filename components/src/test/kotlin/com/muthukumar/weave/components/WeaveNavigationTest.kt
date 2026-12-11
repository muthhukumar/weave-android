package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Top bars, the nav bar, tabs, the drawer and the scaffold. */
@RunWith(RobolectricTestRunner::class)
class WeaveNavigationTest {
    @get:Rule val compose = createComposeRule()

    private val navItems
        @androidx.compose.runtime.Composable get() = listOf(
            WeaveNavItem(Weave.icons.check, "Today"),
            WeaveNavItem(Weave.icons.calendar, "Upcoming"),
            WeaveNavItem(Weave.icons.search, "Search"),
        )

    @Test
    fun bars() = compose.weaveSnapshot("WeaveTopBar", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
            WeaveTopBar("Today", state = rememberWeaveTopBarState(), search = { WeaveSearchField("", {}) })
            WeaveTabs(listOf("Open", "Done"), 1, {})
            WeaveNavBar(navItems, 0, {})
        }
    }

    @Test
    fun scaffoldAndDrawer() = compose.weaveSnapshot("WeaveScaffold", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDrawer(open = false, onOpenChange = {}, drawerContent = { WeaveText("Projects") }, modifier = Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, 0, {}) },
                floatingAction = { WeaveFab(Weave.icons.add, "New task", {}) },
            ) { WeaveText("Content", Modifier) }
        }
    }

    @Test
    fun navBarReportsTheTappedTab() {
        var selected = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveNavBar(navItems, selected, { selected = it }) }
        }
        compose.onNodeWithText("Search").performClick()
        assertEquals(2, selected)
    }
}
