package com.muthukumar.weave.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The scaffold: snapshots at window widths, insets, rail, bar switching, scrolling, snackbar and FAB. */
@RunWith(RobolectricTestRunner::class)
class WeaveScaffoldTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val navItems
        @Composable get() = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )

    @Test
    fun scaffold() = compose.weaveSnapshot("WeaveScaffold", weaveVariants(TestThemes.all)) {
        Box(Modifier.height(Weave.space.space18 * 4)) {
            WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, "today", {}) },
                floatingAction = { WeaveFab(WeaveIcons.Default.add, "New task", {}) },
            ) { WeaveText("Content", Modifier) }
        }
    }

    @Test
    fun widths() = compose.weaveSnapshot(
        "WeaveScaffold_widths",
        weaveVariants(TestThemes.all, fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Phone, WeaveTestWidth.PhoneLandscape, WeaveTestWidth.Tablet)),
    ) {
        AdaptiveScaffold()
    }

    @Composable
    private fun AdaptiveScaffold() {
        var selected by remember { mutableStateOf("today") }
        val wide = Weave.window.width != WeaveWidthClass.Compact
        val items = listOf(
            WeaveNavItem("today", "Today", WeaveIcons.Default.check),
            WeaveNavItem("upcoming", "Upcoming", WeaveIcons.Default.calendar, badge = WeaveBadgeValue.Count(3)),
            WeaveNavItem("search", "Search", WeaveIcons.Default.search),
        )
        Box(Modifier.fillMaxSize()) {
            WeaveScaffold(
                topBar = { WeaveTopBar("Library", subtitle = "Tasks and projects") },
                navRail = {
                    if (wide) {
                        WeaveNavRail(
                            items,
                            selected,
                            { selected = it },
                            header = { WeaveFab(WeaveIcons.Default.add, "New task", {}) },
                            footer = { WeaveIconButton(WeaveIcons.Default.settings, "Settings", {}) },
                        )
                    }
                },
                bottomBar = {
                    if (!wide) WeaveNavBar(items, selected, { selected = it })
                },
                floatingAction = { if (wide) {} else WeaveFab(WeaveIcons.Default.add, "New task", {}) },
            ) {
                Column(Modifier.padding(Weave.space.screenGutter)) {
                    WeaveText("Content", style = Weave.type.title)
                    WeaveText("The frame adapts to the window.", color = Weave.colors.textSecondary)
                }
            }
        }
    }

    /** Cutout and landscape insets: the ground reaches the edges, the content clears them once, top bar is not pushed in. */
    @Test
    fun cutoutAndLandscapeInsetsAreAppliedOnce() {
        var density = 1f
        var space4 = 0f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            space4 = Weave.space.space4.value
            Box(Modifier.fillMaxSize().testTag("screen")) {
                WeaveScaffold(
                    topBar = { WeaveTopBar("Today", Modifier.testTag("bar")) },
                    floatingAction = { WeaveFab(WeaveIcons.Default.add, "New task", {}, Modifier.testTag("fab")) },
                ) {
                    Box(Modifier.fillMaxSize().testTag("content")) {
                        Box(
                            Modifier.fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                                .testTag("child"),
                        ) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        fun dpPx(v: Int) = (v * density).toInt()
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(dpPx(40), dpPx(30), 0, 0))
                .setVisible(WindowInsetsCompat.Type.displayCutout(), true)
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, dpPx(24), dpPx(20), dpPx(24)))
                .setVisible(WindowInsetsCompat.Type.systemBars(), true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
        val content = compose.onNodeWithTag("content").getBoundsInRoot()
        val child = compose.onNodeWithTag("child").getBoundsInRoot()
        val fab = compose.onNodeWithTag("fab").getBoundsInRoot()
        assertEquals("the top bar ground starts at the screen edge", screen.left.value, bar.left.value, 1f)
        assertEquals("the top bar ground reaches the screen end", screen.right.value, bar.right.value, 1f)
        assertEquals("the content clears the start cutout", screen.left.value + 40f, content.left.value, 1.5f)
        assertEquals("the content clears the end inset", screen.right.value - 20f, content.right.value, 1.5f)
        assertEquals("the content starts below the top bar", bar.bottom.value, content.top.value, 1.5f)
        assertEquals("the content clears the bottom inset", screen.bottom.value - 24f, content.bottom.value, 1.5f)
        assertEquals("a child asking the same insets gets nothing more", content, child)
        assertTrue("the FAB clears the end inset and gutter: ${fab.right}", fab.right.value <= content.right.value - space4 + 1.5f)
        assertTrue("the FAB clears the bottom inset and gutter: ${fab.bottom}", fab.bottom.value <= content.bottom.value - space4 + 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun aRailPutsTheTopBarAndContentAfterItWithoutDoubleInsets() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            Box(Modifier.fillMaxSize().testTag("screen")) {
                WeaveScaffold(
                    topBar = { WeaveTopBar("Library", Modifier.testTag("bar")) },
                    navRail = { WeaveNavRail(navItems, "today", {}) },
                ) {
                    Box(Modifier.fillMaxSize().testTag("content"))
                }
            }
        }
        compose.waitForIdle()
        fun dpPx(v: Int) = (v * density).toInt()
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(dpPx(40), dpPx(24), dpPx(20), dpPx(24)))
                .setVisible(WindowInsetsCompat.Type.systemBars(), true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val rail = compose.onNodeWithTag(NAV_RAIL_TAG).getBoundsInRoot()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
        val content = compose.onNodeWithTag("content").getBoundsInRoot()
        assertEquals("the rail ground reaches the start edge", screen.left.value, rail.left.value, 1f)
        assertEquals("the rail ground reaches the end of its column", screen.left.value + 120f, rail.right.value, 1.5f)
        assertEquals("the top bar starts after the rail", rail.right.value, bar.left.value, 1.5f)
        assertEquals("the top bar reaches the screen end", screen.right.value, bar.right.value, 1f)
        assertEquals("the content starts after the rail, not after a second cutout", rail.right.value, content.left.value, 1.5f)
        assertEquals("the content clears the end inset", screen.right.value - 20f, content.right.value, 1.5f)
        assertEquals("the content clears the bottom inset", screen.bottom.value - 24f, content.bottom.value, 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun keyboardInsetsAndBarsKeepClearOfTheFloatingActionAndSnackbar() {
        var density = 1f
        var scope: kotlinx.coroutines.CoroutineScope? = null
        val host = WeaveSnackbarHostState()
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize().testTag("screen")) { WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, "today", {}, Modifier.testTag("bar")) },
                floatingAction = { WeaveFab(WeaveIcons.Default.add, "New task", {}, Modifier.testTag("fab")) },
                snackbarHostState = host,
            ) { Box(Modifier.fillMaxSize().testTag("content")) } }
        }
        compose.waitForIdle()
        fun dpPx(v: Int) = (v * density).toInt()
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, dpPx(24), dpPx(24), dpPx(20)))
                .setVisible(WindowInsetsCompat.Type.systemBars(), true)
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, dpPx(20)))
                .setVisible(WindowInsetsCompat.Type.navigationBars(), true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
        val fab = compose.onNodeWithTag("fab").getBoundsInRoot()
        assertEquals("the bar ground reaches the screen bottom", screen.bottom.value, bar.bottom.value, 1f)
        assertTrue("the FAB sits above the bar: ${fab.bottom} / ${bar.top}", fab.bottom.value <= bar.top.value)
        assertTrue("the FAB clears the end cutout: ${fab.right}", fab.right.value <= screen.right.value - 24f + 0.5f)
        compose.runOnIdle { scope!!.launch { host.show("Task added", duration = WeaveSnackbarDuration.Indefinite) } }
        compose.waitForIdle()
        compose.onNodeWithText("Task added").assertExists()
        val fabWithSnackbar = compose.onNodeWithTag("fab").getBoundsInRoot()
        val snackbar = compose.onNodeWithText("Task added").getBoundsInRoot()
        assertTrue("the snackbar lifts the FAB: ${fab.bottom} -> ${fabWithSnackbar.bottom}", fabWithSnackbar.bottom.value < fab.bottom.value - 1f)
        assertTrue("the snackbar stands below the FAB", snackbar.top.value >= fabWithSnackbar.bottom.value - 1f)
    }

    @Test
    fun switchingBarToRailKeepsContentState() {
        var wide by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveScaffold(
                topBar = {
                    WeaveTopBar(
                        "Today",
                        actions = { WeaveIconButton(WeaveIcons.Default.settings, "Switch layout", { wide = !wide }) },
                    )
                },
                navRail = { if (wide) WeaveNavRail(navItems, "today", {}) },
                bottomBar = { if (!wide) WeaveNavBar(navItems, "today", {}) },
            ) {
                var count by remember { mutableStateOf(0) }
                Column {
                    WeaveText("Count ${count}", Modifier.testTag("count"))
                    WeaveButton("Increment", { count++ }, modifier = Modifier.testTag("inc"))
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("inc").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Count 1").assertExists()
        compose.onNodeWithContentDescription("Switch layout").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Count 1").assertExists()
        compose.onNodeWithTag(NAV_RAIL_TAG).assertExists()
        compose.onNodeWithTag(NAV_BAR_TAG).assertDoesNotExist()
        compose.onNodeWithTag("inc").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Count 2").assertExists()
        compose.onNodeWithContentDescription("Switch layout").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Count 2").assertExists()
        compose.onNodeWithTag(NAV_BAR_TAG).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun scrollBehaviorInstallsNestedScrollOnTheContent() {
        lateinit var behavior: WeaveScrollBehavior
        compose.setWeaveContent(reduceMotion = true) {
            behavior = rememberWeaveScrollBehavior(collapsible = false, hideOnScroll = true)
            val listState = rememberLazyListState()
            WeaveScaffold(
                topBar = { WeaveTopBar("Today") },
                bottomBar = { WeaveNavBar(navItems, "today", {}, scrollBehavior = behavior) },
                scrollBehavior = behavior,
            ) {
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    items((1..40).toList(), key = { it }) { i -> WeaveListRow("Row ${i}") }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("the scaffold gave the scroll to the bar: ${behavior.hiddenFraction}", behavior.hiddenFraction > 0.1f)
    }

    @Test
    fun railLayoutMirrorsInRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().testTag("screen")) {
                    WeaveScaffold(
                        topBar = { WeaveTopBar("Library", Modifier.testTag("bar")) },
                        navRail = { WeaveNavRail(navItems, "today", {}) },
                    ) { Box(Modifier.fillMaxSize().testTag("content")) }
                }
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val rail = compose.onNodeWithTag(NAV_RAIL_TAG).getBoundsInRoot()
        val bar = compose.onNodeWithTag("bar").getBoundsInRoot()
        val content = compose.onNodeWithTag("content").getBoundsInRoot()
        assertEquals("the rail stands on the right in RTL", screen.right.value, rail.right.value, 1f)
        assertEquals("the top bar starts after the rail on its left", rail.left.value, bar.right.value, 1.5f)
        assertEquals("the content starts after the rail", rail.left.value, content.right.value, 1.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun scaffoldKeepsItsHeightInAnIntrinsicParent() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.width(300.dp).verticalScroll(rememberScrollState())) {
                    Box(Modifier.testTag("plain")) { WeaveScaffold { WeaveText("Content", Modifier.testTag("content")) } }
                    Row(Modifier.height(IntrinsicSize.Min).testTag("row")) { WeaveScaffold { WeaveText("Content") } }
                }
            }
        }
        compose.waitForIdle()
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().size.height
        assertTrue("plain ${plain} px", plain > 0)
        assertEquals(plain, row)
    }

    private fun dispatchInsets(insets: WindowInsetsCompat) {
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets) }
        compose.waitForIdle()
    }
}
