package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The top bar, its slots and its title. */
@RunWith(RobolectricTestRunner::class)
class WeaveTopBarTest {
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
            WeaveTopBar("Today", largeTitle = true, search = { WeaveSearchField("", {}) })
            WeaveTabs(listOf("Open", "Done"), 1, {})
            WeaveNavBar(navItems, 0, {})
        }
    }
    @Test
    fun barSlotsAndBadges() = compose.weaveSnapshot("WeaveTopBarSlots", weaveVariants(TestThemes.all)) {
        val dot: @Composable () -> Unit = { WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {} }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTopBar("Garden", subtitle = "Home", onBack = {}, titleLeading = dot)
            WeaveTopBar("Ada", subtitle = "Online", onBack = {}, leading = { WeaveAvatar("Ada Lovelace", size = Weave.space.space10) })
            WeaveTopBar("Today", subtitle = "3 of 5 done", largeTitle = true, leading = { WeaveAvatar("Me") }, titleLeading = dot)
            WeaveNavBar(
                listOf(
                    WeaveNavItem(Weave.icons.mail, "Inbox", WeaveBadgeValue.Count(3)),
                    WeaveNavItem(Weave.icons.check, "Today", WeaveBadgeValue.Dot),
                    WeaveNavItem(Weave.icons.bell, "Alerts", WeaveBadgeValue.Count(128)),
                    WeaveNavItem(Weave.icons.search, "Search", WeaveBadgeValue.Count(0)),
                ),
                0, {},
            )
        }
    }
}
