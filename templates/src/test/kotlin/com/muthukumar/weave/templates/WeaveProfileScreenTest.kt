package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveHeroStat
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveMetaChip
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveToggleButton
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The profile screen: states, collapsing header, pinned tabs, per-tab scroll, gestures, insets and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveProfileScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun content() = compose.weaveSnapshot("WeaveProfileScreen", weaveVariants(TestThemes.all)) {
        ProfileVisual(WeaveScreenStatus.Content)
    }

    @Test
    fun loading() = compose.weaveSnapshot("WeaveProfileScreen_loading", weaveVariants(TestThemes.all)) {
        ProfileVisual(WeaveScreenStatus.Loading)
    }

    @Test
    fun empty() = compose.weaveSnapshot("WeaveProfileScreen_empty", weaveVariants(TestThemes.all)) {
        ProfileVisual(WeaveScreenStatus.Empty)
    }

    @Test
    fun error() = compose.weaveSnapshot("WeaveProfileScreen_error", weaveVariants(TestThemes.all)) {
        ProfileVisual(WeaveScreenStatus.Error)
    }

    @Test
    fun offline() = compose.weaveSnapshot("WeaveProfileScreen_offline", weaveVariants(TestThemes.all)) {
        ProfileVisual(WeaveScreenStatus.Offline)
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveProfileScreen_adaptive",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        ProfileVisual(WeaveScreenStatus.Content)
    }

    @Test
    fun narrow() = compose.weaveSnapshot(
        "WeaveProfileScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        Box(Modifier.width(320.dp).height(608.dp)) { ProfileVisual(WeaveScreenStatus.Content) }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveProfileScreen_focus", "profile-action") {
        ProfileVisual(WeaveScreenStatus.Content, actionTag = "profile-action")
    }

    @Test
    fun changingStatusCrossFadesAndKeepsPageScroll() {
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.setWeaveContent(reduceMotion = false) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                modifier = Modifier.testTag("profile-screen"),
                onBack = {},
                status = status,
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf("Posts", "Likes"),
                selectedTab = "Posts",
                onTabSelect = {},
                page = { label ->
                    if (label == "Posts") {
                        LazyColumn(Modifier.fillMaxSize().testTag("posts-list")) {
                            items((1..50).toList(), key = { it }) { i ->
                                Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.CenterStart) {
                                    WeaveText("Post " + i, Modifier.padding(horizontal = Weave.space.space4))
                                }
                            }
                        }
                    } else {
                        LazyColumn(Modifier.fillMaxSize().testTag("likes-list")) {
                            items((1..10).toList(), key = { it }) { i ->
                                WeaveListRow("Liker " + i, subtitle = "Liked Post " + i)
                            }
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("posts-list").performScrollToIndex(20)
        compose.waitForIdle()
        val before = compose.onNodeWithText("Post 21").getBoundsInRoot()
        compose.runOnIdle { status = WeaveScreenStatus.Offline }
        compose.waitForIdle()
        compose.onNodeWithText("Offline").assertExists()
        compose.onNodeWithText("Post 21").assertExists()
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        compose.waitForIdle()
        val after = compose.onNodeWithText("Post 21").getBoundsInRoot()
        assertEquals("the same row keeps its place", before.top.value, after.top.value, 1f)
        assertEquals(before.left.value, after.left.value, 1f)

        // During the cross-fade the outgoing page is hidden from a screen reader.
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { status = WeaveScreenStatus.Empty }
        val oldVisible = compose.weaveFrames(3) { visibleNodes("Post 21").size }
        assertEquals("the old page is hidden at once", listOf(0, 0, 0), oldVisible)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Nothing here yet").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun topBarStaysTheSameNodeAndBackWorksInEveryStatus() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var backs by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = { backs++ },
                header = { WeaveText("Writer in Chennai") },
                tabs = listOf("Posts"),
                selectedTab = "Posts",
                onTabSelect = {},
                page = { WeaveText("Page " + it) },
                status = status,
                actions = { WeaveIconButton(Weave.icons.settings, "Profile settings", {}) },
            )
        }
        compose.waitForIdle()
        val titleId = compose.onNodeWithText("Ananya Iyer").fetchSemanticsNode().id
        val backId = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().id
        val settingsId = compose.onNodeWithContentDescription("Profile settings").fetchSemanticsNode().id
        for (s in WeaveScreenStatus.entries) {
            compose.runOnIdle { status = s }
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Back").performClick()
            compose.waitForIdle()
            assertEquals("Back is the same node in " + s, backId, compose.onNodeWithContentDescription("Back").fetchSemanticsNode().id)
            assertEquals("the title is the same node in " + s, titleId, compose.onNodeWithText("Ananya Iyer").fetchSemanticsNode().id)
            assertEquals("settings is the same node in " + s, settingsId, compose.onNodeWithContentDescription("Profile settings").fetchSemanticsNode().id)
            compose.assertWeaveA11y()
        }
        assertEquals("Back works in every status", WeaveScreenStatus.entries.size, backs)
    }

    @Test
    fun loadingShowsTheHeaderSkeletonAnnouncesOnceAndKeepsBarTitleAndBack() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var backs by mutableIntStateOf(0)
        var pageCalls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = { backs++ },
                header = { WeaveText("Writer in Chennai") },
                tabs = listOf("Posts", "Likes"),
                selectedTab = "Posts",
                onTabSelect = {},
                status = status,
                page = { pageCalls++; WeaveText("Page " + it) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Ananya Iyer").assertExists()
        assertEquals("Loading is announced once", 1, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        assertEquals("the header is not reachable while loading", 0, visibleNodes("Writer in Chennai").size)
        assertEquals("no tab or page is composed while loading", 0, pageCalls)
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        compose.waitForIdle()
        assertEquals("Loading is gone", 0, compose.onAllNodesWithContentDescription("Loading").fetchSemanticsNodes().size)
        assertEquals("the header is back", 1, visibleNodes("Writer in Chennai").size)
        assertTrue("the page is composed", pageCalls > 0)
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyAndErrorShowTheirStatesAndRetryAndBackWork() {
        var status by mutableStateOf(WeaveScreenStatus.Empty)
        var retries by mutableIntStateOf(0)
        var backs by mutableIntStateOf(0)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen<String>(
                name = "Ananya Iyer",
                onBack = { backs++ },
                header = { WeaveText("Writer in Chennai") },
                status = status,
                onRetry = { retries++ },
                page = { WeaveText("Page") },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Nothing here yet").assertExists()
        compose.onNodeWithText("This profile has nothing to show yet.").assertExists()
        assertEquals("the empty state replaces the header", 0, visibleNodes("Writer in Chennai").size)
        compose.assertWeaveA11y()
        compose.runOnIdle { status = WeaveScreenStatus.Error }
        compose.waitForIdle()
        compose.onNodeWithText("Couldn't load this profile").assertExists()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        assertEquals(1, retries)
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
    }

    @Test
    fun headerCollapsesUnderPinnedTabsAndPageScrollsOnInOneFingerMovement() {
        compose.setWeaveContent(reduceMotion = true) {
            ProfileScrolling(headerHeight = 300)
        }
        compose.waitForIdle()
        assertEquals("the header starts visible", 1, visibleNodes("Writer in Chennai").size)
        val tabBefore = compose.onNodeWithText("Posts").getBoundsInRoot()
        val rowBefore = compose.onNodeWithText("Post 1").getBoundsInRoot()
        // One drag: the header collapses first and the leftover distance scrolls the page.
        compose.onNodeWithTag("profile-screen").performTouchInput {
            swipe(Offset(centerX, bottom - 40f), Offset(centerX, top + 100f), durationMillis = 300)
        }
        compose.waitForIdle()
        assertEquals("the header has scrolled away", 0, visibleNodes("Writer in Chennai").size)
        val tabAfter = compose.onNodeWithText("Posts").getBoundsInRoot()
        assertTrue("the tab row moved up under the top bar: " + tabBefore.top + " -> " + tabAfter.top, tabAfter.top < tabBefore.top)
        assertTrue("the tab row sits under the top bar", tabAfter.top.value <= 56f + 1f)
        val post1 = compose.onAllNodesWithText("Post 1").fetchSemanticsNodes()
        assertTrue(
            "the page scrolled in the same movement",
            post1.isEmpty() || compose.onNodeWithText("Post 1").getBoundsInRoot().bottom < rowBefore.bottom - 100.dp,
        )

        // A second drag on the page scrolls the page on while the tab row stays pinned.
        val tabPinned = compose.onNodeWithText("Posts").getBoundsInRoot()
        compose.onNodeWithTag("posts-list").performTouchInput {
            swipe(Offset(centerX, bottom - 40f), Offset(centerX, top + 40f), durationMillis = 300)
        }
        compose.waitForIdle()
        assertEquals("the tab row does not move again", tabPinned.top.value, compose.onNodeWithText("Posts").getBoundsInRoot().top.value, 0.5f)
        compose.onNodeWithText("Post 1").assertDoesNotExist()
        assertTrue("a later row is now visible", (2..40).any { visibleNodes("Post " + it).isNotEmpty() })
        compose.assertWeaveA11y()
    }

    @Test
    fun theBarShowsTheNameOnlyOnceTheHeadersOwnNameHasScrolledAway() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Meera Nair",
                onBack = {},
                header = { Column { WeaveHeroHeader("Meera Nair"); Box(Modifier.height(200.dp)) } },
                tabs = listOf("Posts"),
                selectedTab = "Posts",
                status = status,
                page = { LazyColumn(Modifier.fillMaxSize().testTag("list")) { items((1..40).toList()) { WeaveText("Post $it", Modifier.height(60.dp)) } } },
            )
        }
        compose.waitForIdle()
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        fun names() = compose.onAllNodesWithText("Meera Nair", useUnmergedTree = true).fetchSemanticsNodes()
            .filter { it.layoutInfo.isPlaced && !it.boundsInRoot.isEmpty }.map { it.boundsInRoot.top < back.bottom }
        assertTrue("the bar says it while loading", names().contains(true))
        compose.runOnIdle { status = WeaveScreenStatus.Content }
        compose.waitForIdle()
        assertEquals("only the header at the top", listOf(false), names())
        compose.onNodeWithTag("list").performTouchInput { swipe(Offset(centerX, bottom - 20f), Offset(centerX, top + 10f), durationMillis = 300) }
        compose.waitForIdle()
        assertEquals("only the bar after scrolling", listOf(true), names())
        repeat(3) { compose.onNodeWithTag("list").performTouchInput { swipe(Offset(centerX, top + 10f), Offset(centerX, bottom - 20f), durationMillis = 300) } }
        compose.waitForIdle()
        assertEquals("and the header again at the top", listOf(false), names())
    }

    @Test
    fun aDragOnTheHeaderScrollsItAwayAndBack() {
        compose.setWeaveContent(reduceMotion = true) { ProfileScrolling(headerHeight = 300) }
        compose.waitForIdle()
        val before = compose.onNodeWithText("Posts").getBoundsInRoot().top
        val header = compose.onNodeWithText("Writer in Chennai").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("profile-screen").performTouchInput {
            swipe(header.center, Offset(header.center.x, header.center.y - 60f), durationMillis = 400)
        }
        compose.waitForIdle()
        val after = compose.onNodeWithText("Posts").getBoundsInRoot().top
        assertTrue("the header follows a finger that started on it: $before -> $after", after < before - 20.dp)
        repeat(3) {
            compose.onNodeWithTag("posts-list").performTouchInput { swipe(Offset(centerX, top + 20f), Offset(centerX, bottom - 20f), durationMillis = 300) }
        }
        compose.waitForIdle()
        assertEquals("and comes back", before.value, compose.onNodeWithText("Posts").getBoundsInRoot().top.value, 1f)
    }

    @Test
    fun aHeaderTallerThanTheWindowScrollsToTheTabsAndThePage() {
        compose.setWeaveContent(reduceMotion = true) { ProfileScrolling(headerHeight = 1400) }
        compose.waitForIdle()
        repeat(4) {
            compose.onNodeWithTag("profile-screen").performTouchInput {
                swipe(Offset(centerX, bottom - 60f), Offset(centerX, top + 100f), durationMillis = 300)
            }
            compose.waitForIdle()
        }
        val tab = compose.onNodeWithText("Posts").getBoundsInRoot()
        assertTrue("the tab row is under the top bar: ${tab.top}", tab.top < 80.dp)
        assertTrue("and whole", tab.height > 12.dp)
        assertTrue("a post can be read", (1..60).any { visibleNodes("Post " + it).isNotEmpty() })
    }

    @Test
    fun eachTabKeepsItsScrollAndSwitchingDoesNotMoveTheHeader() {
        var selected by mutableStateOf("Posts")
        compose.setWeaveContent(reduceMotion = true) {
            ProfileScrolling(headerHeight = 300, selected = selected, onSelect = { selected = it })
        }
        compose.waitForIdle()
        compose.onNodeWithTag("profile-screen").performTouchInput {
            swipe(Offset(centerX, bottom - 40f), Offset(centerX, top + 100f), durationMillis = 300)
        }
        compose.waitForIdle()
        val pinned = compose.onNodeWithText("Posts").getBoundsInRoot()
        compose.onNodeWithTag("posts-list").performScrollToIndex(20)
        compose.waitForIdle()
        val post21 = compose.onNodeWithText("Post 21").getBoundsInRoot()
        compose.onNodeWithText("Likes").performClick()
        compose.waitForIdle()
        assertEquals("Likes is open", "Likes", selected)
        assertEquals("the header stays collapsed", pinned.top.value, compose.onNodeWithText("Posts").getBoundsInRoot().top.value, 0.5f)
        assertEquals(0, visibleNodes("Writer in Chennai").size)
        compose.onNodeWithTag("likes-list").performScrollToIndex(12)
        compose.waitForIdle()
        val like13 = compose.onNodeWithText("Liker 13").getBoundsInRoot()
        compose.onNodeWithText("Posts").performClick()
        compose.waitForIdle()
        assertEquals("Posts kept its row", post21.top.value, compose.onNodeWithText("Post 21").getBoundsInRoot().top.value, 1f)
        compose.onNodeWithText("Likes").performClick()
        compose.waitForIdle()
        assertEquals("Likes kept its row", like13.top.value, compose.onNodeWithText("Liker 13").getBoundsInRoot().top.value, 1f)
        compose.assertWeaveA11y()
    }

    @Test
    fun swipingTabsHorizontalContentAndSystemBackDoNotFight() {
        var selected by mutableStateOf("Posts")
        val selections = mutableListOf<String>()
        var scrollState: androidx.compose.foundation.ScrollState? = null
        var backPresses = 0
        compose.activity.onBackPressedDispatcher.addCallback(
            compose.activity,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() { backPresses++ }
            },
        )
        compose.setWeaveContent(reduceMotion = true) {
            val scroll = rememberScrollState()
            scrollState = scroll
            WeaveProfileScreen(
                name = "Ananya Iyer",
                modifier = Modifier.testTag("profile-screen"),
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf("Posts", "Likes"),
                selectedTab = selected,
                onTabSelect = { selected = it; selections += it },
                page = { label ->
                    if (label == "Posts") {
                        Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier.fillMaxWidth().testTag("h-scroll").horizontalScroll(scroll)
                                    .padding(horizontal = Weave.space.space4),
                                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                            ) {
                                for (i in 1..20) WeaveText("Chip " + i, Modifier.padding(vertical = Weave.space.space2))
                            }
                            Box(Modifier.fillMaxSize().testTag("page-area-Posts"), contentAlignment = Alignment.Center) {
                                WeaveText("Post page")
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxSize().testTag("page-area-Likes"), contentAlignment = Alignment.Center) {
                            WeaveText("Likes page")
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("h-scroll").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        val hScroll = scrollState!!.value
        assertTrue("the horizontal row scrolled: " + hScroll, hScroll > 0)
        assertEquals("horizontal content does not switch tabs", "Posts", selected)
        compose.onNodeWithTag("page-area-Posts").performTouchInput {
            swipe(Offset(right - 20f, centerY), Offset(left + 20f, centerY), durationMillis = 250)
        }
        compose.waitForIdle()
        assertEquals("a horizontal swipe switches to Likes", "Likes", selected)
        assertEquals(listOf("Likes"), selections)
        compose.onNodeWithText("Likes page").assertExists()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("the system Back press reaches the activity, not a gesture handler", 1, backPresses)
        compose.assertWeaveA11y()
    }

    @Test
    fun pageMayHoldItsOwnLazyColumnWithBoundedHeight() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                modifier = Modifier.testTag("profile-screen"),
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf("Posts"),
                selectedTab = "Posts",
                onTabSelect = {},
                page = {
                    LazyColumn(Modifier.fillMaxSize().testTag("page-list")) {
                        items((1..60).toList(), key = { it }) { i -> WeaveListRow("Entry " + i) }
                    }
                },
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("profile-screen").getBoundsInRoot()
        val list = compose.onNodeWithTag("page-list").getBoundsInRoot()
        assertTrue("the LazyColumn has a real bounded height", list.height.value > 0f && list.height.value < screen.height.value)
        compose.onNodeWithTag("page-list").performScrollToIndex(30)
        compose.waitForIdle()
        compose.onNodeWithText("Entry 31").assertExists()
        compose.assertWeaveA11y()
    }

    /** While loading with no tabs there is no tab or row skeleton below the header, exactly like the loaded empty-tab page. */
    @Test
    fun loadingWithEmptyTabsShowsOnlyTheHeaderLikeTheLoadedPage() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        var pageCalls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                header = { WeaveText("Writer in Chennai") },
                tabs = emptyList<String>(),
                selectedTab = null,
                onTabSelect = {},
                status = status,
                page = { pageCalls++; WeaveText("Page " + it) },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag("weave-profile-skeleton-row-0", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("weave-profile-tabs-skeleton", useUnmergedTree = true).assertDoesNotExist()
        assertEquals("no page is composed while loading", 0, pageCalls)
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        assertEquals("the loaded empty-tab page shows its header", 1, visibleNodes("Writer in Chennai").size)
        compose.onNodeWithTag("weave-profile-tabs-skeleton", useUnmergedTree = true).assertDoesNotExist()
        assertEquals("the page is never composed without tabs", 0, pageCalls)
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyTabsShowTheHeaderOnlyAndNeverCallPage() {
        var pageCalls = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = emptyList<String>(),
                selectedTab = null,
                onTabSelect = {},
                page = { pageCalls++; WeaveText("Page " + it) },
            )
        }
        compose.waitForIdle()
        assertEquals("the header is shown", 1, visibleNodes("Writer in Chennai").size)
        assertEquals("the page is never composed", 0, pageCalls)
        compose.onNodeWithText("Page").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun awkwardTabListsAndSelectionsDoNotCrash() {
        var tabs by mutableStateOf(listOf("Posts", "Likes"))
        var selected by mutableStateOf<String?>(null)
        val selections = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                modifier = Modifier.testTag("profile-screen"),
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = tabs,
                selectedTab = selected,
                onTabSelect = { selected = it; selections += it },
                page = { t -> WeaveText("Page " + t, Modifier.testTag("page")) },
            )
        }
        compose.waitForIdle()
        assertEquals("selectedTab null shows the first page", 1, visibleNodes("Page Posts").size)
        assertFalse(
            "selectedTab null marks no tab",
            compose.onNodeWithText("Posts").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true,
        )
        val screen = compose.onNodeWithTag("profile-screen").getBoundsInRoot()
        compose.onNodeWithTag("profile-screen").performTouchInput {
            swipe(Offset(right - 20f, centerY), Offset(left + 20f, centerY), durationMillis = 200)
        }
        compose.waitForIdle()
        assertTrue("a swipe is reported once", selections.size <= 1)

        // One tab: nothing to swipe to.
        selections.clear()
        compose.runOnIdle { tabs = listOf("Posts"); selected = "Posts" }
        compose.waitForIdle()
        assertEquals(1, visibleNodes("Page Posts").size)
        compose.onNodeWithTag("profile-screen").performTouchInput {
            swipe(Offset(right - 20f, centerY), Offset(left + 20f, centerY), durationMillis = 200)
        }
        compose.waitForIdle()
        assertEquals("one tab cannot be swiped away", 0, selections.size)
        assertEquals("Posts", selected)

        // Reordering keeps the selected page.
        compose.runOnIdle { tabs = listOf("Likes", "Posts"); selected = "Likes" }
        compose.waitForIdle()
        assertEquals(1, visibleNodes("Page Likes").size)

        // Removing the selected tab marks nothing and shows the first page.
        compose.runOnIdle { tabs = listOf("Posts") }
        compose.waitForIdle()
        assertEquals(1, visibleNodes("Page Posts").size)

        // Empty tabs leave the header alone.
        compose.runOnIdle { tabs = emptyList() }
        compose.waitForIdle()
        assertEquals(1, visibleNodes("Writer in Chennai").size)
        compose.onNodeWithText("Page Posts").assertDoesNotExist()
        compose.assertWeaveA11y()

        // Coming back to a valid selection works.
        compose.runOnIdle { tabs = listOf("Posts", "Likes"); selected = "Likes" }
        compose.waitForIdle()
        assertEquals(1, visibleNodes("Page Likes").size)
        compose.assertWeaveA11y()
    }

    @Test
    fun nullTabValueIsNotConfusedWithNoSelection() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf<String?>("About", null),
                selectedTab = null,
                onTabSelect = {},
                tab = { WeaveTab(it ?: "Hidden") },
                page = { t -> WeaveText("Page " + (t ?: "null")) },
            )
        }
        compose.waitForIdle()
        assertEquals("null selectedTab still shows the first page", 1, visibleNodes("Page About").size)
        assertEquals("the tab whose own value is null stays unselected", 0, visibleNodes("Page null").size)
        compose.assertWeaveA11y()
    }

    @Test
    fun insetsKeepClearOfCutoutNavigationAndKeyboardOnce() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveProfileScreen(
                name = "Ananya Iyer",
                modifier = Modifier.testTag("profile-screen"),
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf("Posts", "Likes"),
                selectedTab = "Likes",
                onTabSelect = {},
                page = { label ->
                    if (label == "Likes") {
                        LazyColumn(Modifier.fillMaxSize().testTag("likes-list")) {
                            items((1..20).toList(), key = { it }) { i ->
                                Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Weave.space.space4), contentAlignment = Alignment.CenterStart) {
                                    WeaveText("Liker " + i)
                                }
                            }
                        }
                    } else {
                        WeaveText("Posts page")
                    }
                },
            )
        }
        compose.waitForIdle()
        fun dpPx(value: Int) = (value * density).toInt()
        val navigationBarsType = WindowInsets.Type.navigationBars()
        val systemBarsType = WindowInsets.Type.systemBars()
        val imeType = WindowInsets.Type.ime()
        val cutoutType = WindowInsets.Type.displayCutout()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBarsType, Insets.of(0, dpPx(24), 0, dpPx(24))).setVisible(systemBarsType, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("profile-screen").getBoundsInRoot()
        val listNav = compose.onNodeWithTag("likes-list").getBoundsInRoot()
        assertEquals("the page clears the navigation bar", screen.bottom.value - 24f, listNav.bottom.value, 1.5f)
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("the bar clears the status bar", back.top.value >= 24f)

        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBarsType, Insets.of(0, dpPx(24), 0, dpPx(24))).setVisible(systemBarsType, true)
                .setInsets(cutoutType, Insets.of(dpPx(36), 0, 0, 0)).setVisible(cutoutType, true)
                .setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true)
                .setInsets(imeType, Insets.of(0, 0, 0, dpPx(280))).setVisible(imeType, true)
                .build(),
        )
        val listIme = compose.onNodeWithTag("likes-list").getBoundsInRoot()
        assertEquals("the keyboard and navigation bar do not add up", screen.bottom.value - 280f, listIme.bottom.value, 1.5f)
        val likesTab = compose.onNodeWithText("Likes").getBoundsInRoot()
        assertTrue("content clears the cutout: " + likesTab.left.value, likesTab.left.value >= 36f - 1f)
        compose.onNodeWithTag("likes-list").performScrollToIndex(19)
        compose.waitForIdle()
        val last = compose.onNodeWithText("Liker 20").getBoundsInRoot()
        assertTrue("the last row can scroll clear of the keyboard", last.bottom.value <= listIme.bottom.value + 1f)
        compose.assertWeaveA11y()
    }

    @Test
    fun theBarMirrorsRightToLeft() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveProfileScreen(
                    name = "Ananya Iyer",
                    onBack = {},
                    header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                    tabs = listOf("Posts", "Likes"),
                    selectedTab = "Posts",
                    onTabSelect = {},
                    actions = { WeaveIconButton(Weave.icons.settings, "Profile settings", {}) },
                    page = { WeaveText("Page " + it) },
                )
            }
        }
        compose.waitForIdle()
        val backLtr = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val settingsLtr = compose.onNodeWithContentDescription("Profile settings").getBoundsInRoot()
        assertTrue("Back starts at the left", backLtr.left < settingsLtr.left)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val backRtl = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        val settingsRtl = compose.onNodeWithContentDescription("Profile settings").getBoundsInRoot()
        assertTrue("Back starts at the right in RTL", backRtl.left > settingsRtl.left)
        compose.assertWeaveA11y()
    }

    @Test
    fun tamilHindiAndRupeeTextAtDoubleFontOnNarrowPhone() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            density = current.density
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Box(Modifier.width(320.dp).height(600.dp)) {
                    WeaveProfileScreen(
                        name = "அனன்யா ஐயர்",
                        onBack = {},
                        header = {
                            WeaveHeroHeader(
                                title = "अनन्या अय्यर",
                                subtitle = "चेन्नई · ₹1,20,000",
                                leading = { WeaveAvatar("அனன்யா ஐயர்", size = WeaveAvatarSize.Lg) },
                                stats = listOf(WeaveHeroStat("Posts", "128"), WeaveHeroStat("Followers", "12.4K")),
                            )
                        },
                        tabs = listOf("Posts", "Likes"),
                        selectedTab = "Posts",
                        onTabSelect = {},
                        page = {
                            Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4)) {
                                WeaveText("கொடைக்கானல் பயணம்: மொத்த செலவு ₹18,500.")
                                WeaveText("दिवाली की तैयारी: सजावट ₹2,500 और मिठाई ₹800.")
                            }
                        },
                    )
                }
            }
        }
        compose.waitForIdle()
        assertTrue(density > 0f)
        assertEquals(1, visibleNodes("கொடைக்கானல் பயணம்: மொத்த செலவு ₹18,500.").size)
        assertEquals(1, visibleNodes("दिवाली की तैयारी: सजावट ₹2,500 और मिठाई ₹800.").size)
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionHidesTheOutgoingPageAtOnce() {
        var status by mutableStateOf(WeaveScreenStatus.Content)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                header = { WeaveText("Writer in Chennai") },
                tabs = listOf("Posts"),
                selectedTab = "Posts",
                onTabSelect = {},
                status = status,
                page = { WeaveText("Posts page") },
            )
        }
        compose.weaveFrames(2) { }
        compose.runOnIdle { status = WeaveScreenStatus.Empty }
        val oldVisible = compose.weaveFrames(10) { visibleNodes("Posts page").size }
        assertEquals("the outgoing page is never reachable", List(10) { 0 }, oldVisible)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Nothing here yet").assertExists()
    }

    @Test
    fun androidAccessibilitySaysTitleOnceAndTabsSelected() {
        var view: android.view.View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                header = { WeaveText("Writer in Chennai", Modifier.padding(horizontal = Weave.space.space4)) },
                tabs = listOf("Posts", "Likes"),
                selectedTab = "Posts",
                onTabSelect = {},
                actions = { WeaveIconButton(Weave.icons.settings, "Profile settings", {}) },
                page = { WeaveText("Page " + it) },
            )
        }
        compose.waitForIdle()
        val titleNode = compose.onNodeWithText("Ananya Iyer").fetchSemanticsNode()
        val titleInfo = nodeInfo(view, titleNode)
        assertEquals("Ananya Iyer", titleInfo.text?.toString())
        val backInfo = nodeInfo(view, compose.onNodeWithContentDescription("Back").fetchSemanticsNode())
        assertTrue("Back is clickable on Android", backInfo.isClickable)
        assertTrue("Back is enabled", backInfo.isEnabled)
        val settingsInfo = nodeInfo(view, compose.onNodeWithContentDescription("Profile settings").fetchSemanticsNode())
        assertTrue(settingsInfo.isClickable)
        val selectedNode = compose.onNode(androidx.compose.ui.test.isSelectable() and androidx.compose.ui.test.hasText("Posts")).fetchSemanticsNode()
        assertTrue("the selected tab is marked selected on Android", nodeInfo(view, selectedNode).isSelected)
        val otherNode = compose.onNode(androidx.compose.ui.test.isSelectable() and androidx.compose.ui.test.hasText("Likes")).fetchSemanticsNode()
        assertFalse("the other tab is not selected", nodeInfo(view, otherNode).isSelected)
        compose.assertWeaveA11y()
    }

    @Composable
    private fun ProfileScrolling(headerHeight: Int, selected: String = "Posts", onSelect: (String) -> Unit = {}) {
        WeaveProfileScreen(
            name = "Ananya Iyer",
            modifier = Modifier.testTag("profile-screen"),
            onBack = {},
            header = {
                Column(Modifier.fillMaxWidth().height(headerHeight.dp).padding(Weave.space.space4)) {
                    WeaveText("Writer in Chennai")
                    WeaveText("Cook · Chennai")
                }
            },
            tabs = listOf("Posts", "Likes"),
            selectedTab = selected,
            onTabSelect = onSelect,
            page = { label ->
                if (label == "Posts") {
                    LazyColumn(Modifier.fillMaxSize().testTag("posts-list")) {
                        items((1..40).toList(), key = { it }) { i ->
                            Box(Modifier.fillMaxWidth().height(80.dp).padding(horizontal = Weave.space.space4), contentAlignment = Alignment.CenterStart) {
                                WeaveText("Post " + i)
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().testTag("likes-list")) {
                        items((1..40).toList(), key = { it }) { i ->
                            Box(Modifier.fillMaxWidth().height(80.dp).padding(horizontal = Weave.space.space4), contentAlignment = Alignment.CenterStart) {
                                WeaveText("Liker " + i)
                            }
                        }
                    }
                }
            },
        )
    }

    @Composable
    private fun ProfileVisual(status: WeaveScreenStatus, actionTag: String? = null) {
        val loaded = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
        val postsTab = WeaveTab("Posts", icon = Weave.icons.grid)
        val likesTab = WeaveTab("Likes", icon = Weave.icons.heart)
        WeaveProfileScreen(
            name = "Ananya Iyer",
            onBack = {},
            status = status,
            header = {
                WeaveHeroHeader(
                    title = "Ananya Iyer",
                    subtitle = "Food writer · Chennai · ₹120 chai",
                    leading = { WeaveAvatar("Ananya Iyer", size = WeaveAvatarSize.Lg) },
                    stats = listOf(
                        WeaveHeroStat("Posts", "128"),
                        WeaveHeroStat("Followers", "12.4K"),
                        WeaveHeroStat("Following", "312"),
                    ),
                    actions = {
                        WeaveToggleButton("Follow", false, {})
                        WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                    },
                )
            },
            tabs = listOf("Posts", "Likes"),
            selectedTab = "Posts",
            onTabSelect = {},
            tab = { label -> if (label == "Posts") postsTab else likesTab },
            actions = {
                WeaveIconButton(
                    Weave.icons.settings,
                    "Profile settings",
                    {},
                    modifier = if (actionTag == null) Modifier else Modifier.testTag(actionTag),
                )
            },
            page = { label ->
                if (label == "Posts") {
                    LazyColumn(
                        Modifier.fillMaxSize().testTag("posts-list"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = Weave.space.space4, bottom = Weave.space.sectionGap),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        if (loaded) {
                            item(key = "post1") {
                                WeaveCard(Modifier.padding(horizontal = Weave.space.screenGutter).fillMaxWidth()) {
                                    WeaveText("Tried the new filter coffee at Mylapore — ₹120 well spent.", style = Weave.type.body)
                                    WeaveText("2h · Chennai · 128 likes", style = Weave.type.caption, color = Weave.colors.textSecondary)
                                }
                            }
                            item(key = "post2") {
                                WeaveCard(Modifier.padding(horizontal = Weave.space.screenGutter).fillMaxWidth()) {
                                    WeaveText("கொடைக்கானல் பயணம்: மலைகள், மூடுபனி, நல்ல சூப்.", style = Weave.type.body)
                                    WeaveText("நேற்று · 204 likes", style = Weave.type.caption, color = Weave.colors.textSecondary)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize().testTag("likes-list"),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = Weave.space.space4, bottom = Weave.space.sectionGap),
                    ) {
                        items((1..3).toList(), key = { it }) { i ->
                            WeaveListRow("Divya Ramesh " + i, subtitle = "Liked “கொடைக்கானல் பயணம்”")
                        }
                    }
                }
            },
        )
    }

    private fun visibleNodes(text: String): List<SemanticsNode> =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().filter { !it.hiddenFromA11y() }

    private fun SemanticsNode.hiddenFromA11y(): Boolean {
        var node: SemanticsNode? = this
        while (node != null) {
            val config = node.config
            if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
                config.getOrNull(SemanticsProperties.InvisibleToUser) != null
            ) return true
            node = node.parent
        }
        return false
    }

    private fun nodeInfo(view: android.view.View?, node: SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }

    /** The profile skeleton's rows keep the height of page rows with a leading avatar, at 200% text. */
    @Test
    fun loadingSkeletonRowsMatchLoadedRowsWithLeadingAvatar() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                WeaveProfileScreen(
                    name = "Ananya Iyer",
                    header = { WeaveText("Writer in Chennai") },
                    tabs = listOf("Posts"),
                    selectedTab = "Posts",
                    onTabSelect = {},
                    status = status,
                    page = {
                        WeaveListRow(
                            "Loaded row",
                            Modifier.testTag("loaded-row"),
                            subtitle = "Today",
                            leading = { WeaveAvatar("Loaded row", size = WeaveAvatarSize.Md) },
                            onClick = {},
                        )
                    },
                )
            }
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-profile-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded-row").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the leading-avatar row's height", loaded, skeleton, 0.5f)
    }

    /** The loading skeleton's rows are the height of the page rows that replace them. */
    @Test
    fun loadingSkeletonRowsMatchLoadedRows() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                header = { WeaveText("Writer in Chennai") },
                tabs = listOf("Posts"),
                selectedTab = "Posts",
                onTabSelect = {},
                status = status,
                page = {
                    WeaveListRow(
                        "Loaded row",
                        Modifier.testTag("loaded-row"),
                        subtitle = "Today",
                        onClick = {},
                    )
                },
            )
        }
        compose.waitForIdle()
        val skeleton = compose.onNodeWithTag("weave-profile-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().height.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loaded = compose.onNodeWithTag("loaded-row").getBoundsInRoot().height.value
        assertEquals("the skeleton row is the loaded row's height", loaded, skeleton, 0.5f)
    }

    /** The skeleton's page rows start where the loaded page's rows will, after the hero and pinned tabs. */
    @Test
    fun loadingSkeletonPageRowsAlignWithLoadedPageRows() {
        var status by mutableStateOf(WeaveScreenStatus.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveProfileScreen(
                name = "Ananya Iyer",
                onBack = {},
                status = status,
                header = {
                    WeaveHeroHeader(
                        title = "Ananya Iyer",
                        subtitle = "Food writer · Chennai",
                        leading = { WeaveAvatar("Ananya Iyer", size = WeaveAvatarSize.Xl) },
                        media = { WeaveSurface(Modifier.fillMaxSize(), ground = Weave.colors.accentSubtle) {} },
                        meta = { WeaveMetaChip("Chennai, Tamil Nadu", icon = Weave.icons.mapPin) },
                        stats = listOf(
                            WeaveHeroStat("Posts", "128"),
                            WeaveHeroStat("Followers", "12.4K"),
                            WeaveHeroStat("Following", "312"),
                        ),
                        actions = {
                            WeaveButton("Follow", {}, kind = WeaveButtonKind.Secondary)
                            WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                        },
                    )
                },
                tabs = listOf("Posts", "Likes"),
                selectedTab = "Posts",
                onTabSelect = {},
                tab = { WeaveTab(it) },
                page = {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
                    ) {
                        WeaveGroup {
                            item { WeaveListRow("Loaded row 0", Modifier.testTag("loaded-page-row-0"), subtitle = "Today") }
                            item { WeaveListRow("Loaded row 1", subtitle = "Today") }
                        }
                        WeaveText("First line\nSecond line\nThird line", style = Weave.type.body)
                        WeaveGroup {
                            item { WeaveListRow("Loaded row 2", Modifier.testTag("loaded-page-row-2"), subtitle = "Today") }
                            item { WeaveListRow("Loaded row 3", subtitle = "Today") }
                        }
                    }
                },
            )
        }
        compose.waitForIdle()
        val skeletonTabs = compose.onNodeWithTag("weave-profile-tabs-skeleton", useUnmergedTree = true).getBoundsInRoot()
        val skeleton0 = compose.onNodeWithTag("weave-profile-skeleton-row-0", useUnmergedTree = true).getBoundsInRoot().top.value
        val skeleton2 = compose.onNodeWithTag("weave-profile-skeleton-row-2", useUnmergedTree = true).getBoundsInRoot().top.value
        status = WeaveScreenStatus.Content
        compose.waitForIdle()
        val loadedTabs = compose.onNodeWithText("Posts").getBoundsInRoot()
        val loaded0 = compose.onNodeWithTag("loaded-page-row-0").getBoundsInRoot().top.value
        val loaded2 = compose.onNodeWithTag("loaded-page-row-2").getBoundsInRoot().top.value
        assertEquals("the tab-row skeleton starts where the real tab row does", loadedTabs.top.value, skeletonTabs.top.value, 4f)
        assertEquals("the tab-row skeleton is as tall as the real tab row", loadedTabs.height.value, skeletonTabs.height.value, 4f)
        assertEquals("the first skeleton row starts where the loaded row will", loaded0, skeleton0, 1f)
        assertEquals("the row after the paragraph starts where the loaded row will", loaded2, skeleton2, 1f)
    }
}
