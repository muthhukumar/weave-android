package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSwitch
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The settings template: its sections, search, Back, scroll restoration, insets, reading width and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeaveSettingsScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun default() = compose.weaveSnapshot("WeaveSettingsScreen", weaveVariants(TestThemes.all)) {
        SettingsVisual()
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveSettingsScreen_adaptive",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        SettingsVisual()
    }

    @Test
    fun narrow() = compose.weaveSnapshot(
        "WeaveSettingsScreen_narrow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        Box(Modifier.width(320.dp).height(608.dp)) {
            val firstTop = Weave.space.space0
            WeaveSettingsScreen(
                title = "அமைப்புகள்",
                onBack = {},
                query = "",
                onQueryChange = {},
            ) {
                weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                    weaveGroup(key = "account-rows", items = listOf("Ananya Iyer"), itemKey = { it }) { name ->
                        WeaveListRow(
                            name,
                            subtitle = "98765 43210 · ₹18,500",
                            leading = { WeaveAvatar(name) },
                            chevron = true,
                            onClick = {},
                        )
                    }
                }
                weaveSection(key = "notifications", title = "Notifications") {
                    weaveGroup(
                        key = "notification-rows",
                        items = listOf("Quiet hours", "दैनिक सारांश"),
                        itemKey = { it },
                    ) { title ->
                        WeaveListRow(
                            title,
                            subtitle = "22:00 – 07:00",
                            leading = { WeaveIconTile(Weave.icons.clock) },
                            trailing = { WeaveSwitch(title == "Quiet hours", {}) },
                        )
                    }
                }
            }
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveSettingsScreen_focus", "settings-row") {
        SettingsVisual(focusTag = "settings-row")
    }

    @Test
    fun searchKeepsFocusAcrossResultsClearsBeforeBackAndShowsEmptyState() {
        var query by mutableStateOf("")
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) {
            val rows = listOf("Ananya Iyer", "Quiet hours").filter {
                query.isBlank() || it.contains(query.trim(), ignoreCase = true)
            }
            WeaveSettingsScreen(
                title = "Settings",
                onBack = { backs++ },
                query = query,
                onQueryChange = { query = it },
            ) {
                if (rows.isEmpty()) {
                    item(key = "empty") {
                        WeaveEmptyState("No settings match", message = "Try another word.", icon = Weave.icons.search)
                    }
                } else {
                    weaveGroup(key = "rows", items = rows, itemKey = { it }) { title ->
                        WeaveListRow(title, onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("quiet")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("Quiet hours").assertExists()
        compose.onNodeWithText("Ananya Iyer").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("No settings match").assertExists()
        compose.assertWeaveA11y()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("", query)
        assertEquals("Back cleared the search, not the screen", 0, backs)
        compose.onNodeWithText("Quiet hours").assertExists()

        compose.onNode(hasSetTextAction()).performTextInput("quiet")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals("the Back button clears the search first too", "", query)
        assertEquals(0, backs)
        compose.onNodeWithText("Ananya Iyer").assertExists()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
    }

    @Test
    fun withoutOnQueryChangeThereIsNoSearchFieldAndBackGoesStraightBack() {
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSettingsScreen(onBack = { backs++ }, query = "ignored") {
                item(key = "row") { WeaveListRow("Account", onClick = {}) }
            }
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
        compose.assertWeaveA11y()
    }

    @Test
    fun scrollPositionSurvivesRotation() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveSettingsScreen(title = "Settings", onBack = {}) {
                    items((1..40).toList(), key = { it }) { i ->
                        WeaveListRow("Setting $i", subtitle = "Value $i", onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        compose.waitForIdle()
        val before = compose.onNodeWithText("Setting 21").getBoundsInRoot()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        val after = compose.onNodeWithText("Setting 21").getBoundsInRoot()
        assertEquals("the same row keeps its place", before.top.value, after.top.value, 1f)
    }

    @Test
    fun insetsKeepContentClearOfBarsCutoutAndKeyboardOnce() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeaveSettingsScreen(
                title = "Settings",
                modifier = Modifier.testTag("screen"),
                onBack = {},
            ) {
                items((1..40).toList(), key = { it }) { i ->
                    WeaveListRow(
                        if (i == 40) "Last setting" else "Setting $i",
                        modifier = Modifier.testTag("row-$i"),
                        onClick = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        fun dpPx(value: Int) = (value * density).toInt()
        val navigationBars = WindowInsets.Type.navigationBars()
        val systemBars = WindowInsets.Type.systemBars()
        val ime = WindowInsets.Type.ime()
        val cutout = WindowInsets.Type.displayCutout()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBars, Insets.of(0, dpPx(24), 0, dpPx(24))).setVisible(systemBars, true)
                .setInsets(cutout, Insets.of(dpPx(36), 0, 0, 0)).setVisible(cutout, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val back = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("the bar clears the status bar", back.top.value >= 24f)
        val row1 = compose.onNodeWithTag("row-1").getBoundsInRoot()
        assertTrue("content clears the cutout: " + row1.left.value, row1.left.value >= 36f - 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val last = compose.onNodeWithTag("row-40").getBoundsInRoot()
        assertTrue(
            "the last row clears the navigation bar: " + last.bottom.value + " / " + screen.bottom.value,
            last.bottom.value <= screen.bottom.value - 24f + 1.5f,
        )
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBars, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBars, true)
                .setInsets(ime, Insets.of(0, 0, 0, dpPx(280))).setVisible(ime, true)
                .build(),
        )
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        compose.waitForIdle()
        val lastAboveIme = compose.onNodeWithTag("row-40").getBoundsInRoot()
        assertTrue(
            "the last row scrolls above the keyboard: " + lastAboveIme.bottom.value + " / " + screen.bottom.value,
            lastAboveIme.bottom.value <= screen.bottom.value - 280f + 1.5f,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun wideWindowsCapTheReadingWidthAndCentreIt() {
        var maxContent = 0f
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            density = LocalDensity.current.density
            maxContent = Weave.size.contentMaxWidth.value
            WeaveSettingsScreen(
                title = "Settings",
                modifier = Modifier.testTag("screen"),
                onBack = {},
            ) {
                weaveGroup(key = "rows", items = listOf("Ananya Iyer"), itemKey = { it }) { title ->
                    WeaveListRow(title, modifier = Modifier.testTag("row"), onClick = {})
                }
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val screenWidthDp = screen.width / density
        val rowWidthDp = row.width / density
        assertTrue("the window is wide: $screenWidthDp dp", screenWidthDp > 1000f)
        assertTrue("row stays inside the reading width: $rowWidthDp vs $maxContent", rowWidthDp <= maxContent + 1f)
        assertEquals("row is centred in the window", screen.center.x, row.center.x, 3f)
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsTheTopBarAndContent() {
        var rtl by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveSettingsScreen(
                    title = "Settings",
                    modifier = Modifier.testTag("screen"),
                    onBack = {},
                    query = "",
                    onQueryChange = {},
                ) {
                    item(key = "row") { WeaveListRow("Ananya Iyer", chevron = true, onClick = {}) }
                }
            }
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("screen").getBoundsInRoot()
        val backLtr = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the left", backLtr.left < screen.left + screen.width / 2)
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val backRtl = compose.onNodeWithContentDescription("Back").getBoundsInRoot()
        assertTrue("Back starts at the right in RTL", backRtl.left > screen.left + screen.width / 2)
        compose.onNode(hasSetTextAction()).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun longTamilHindiAndRupeeTextAtDoubleFontOnNarrowPhone() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            val current = LocalDensity.current
            density = current.density
            CompositionLocalProvider(LocalDensity provides Density(current.density, 2f)) {
                Box(Modifier.width(320.dp).height(608.dp)) {
                    val firstTop = Weave.space.space0
                    WeaveSettingsScreen(
                        title = "அமைப்புகள்",
                        onBack = {},
                        query = "",
                        onQueryChange = {},
                    ) {
                        weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                            weaveGroup(
                                key = "rows",
                                items = listOf("அனன்யா ஐயர்", "अनन्या अय्यर"),
                                itemKey = { it },
                            ) { name ->
                                WeaveListRow(
                                    title = name,
                                    subtitle = "98765 43210 · ₹18,500",
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue(density > 0f)
        assertEquals(1, compose.onAllNodesWithText("அனன்யா ஐயர்").fetchSemanticsNodes().size)
        assertEquals(1, compose.onAllNodesWithText("अनन्या अय्यर").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun searchFieldAppearsWithMotionAndSnapsUnderReduceMotion() {
        var showSearch by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveSettingsScreen(
                title = "Settings",
                onBack = {},
                query = "",
                onQueryChange = if (showSearch) {
                    { }
                } else {
                    null
                },
            ) {
                item(key = "row") { WeaveListRow("Account", onClick = {}) }
            }
        }
        compose.weaveFrames(2) { }
        val start = compose.onNodeWithText("Account").getBoundsInRoot().top.value
        compose.runOnIdle { showSearch = true }
        val tops = compose.weaveFrames(30) { onNodeWithText("Account").getBoundsInRoot().top.value }
        assertTrue("the search field opens over more than four steps: $tops", tops.distinct().size > 4)
        assertTrue("and pushes the rows down", tops.last() > start)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun searchFieldSnapsUnderReduceMotion() {
        var showSearch by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSettingsScreen(
                title = "Settings",
                onBack = {},
                query = "",
                onQueryChange = if (showSearch) {
                    { }
                } else {
                    null
                },
            ) {
                item(key = "row") { WeaveListRow("Account", onClick = {}) }
            }
        }
        compose.weaveFrames(2) { }
        val start = compose.onNodeWithText("Account").getBoundsInRoot().top.value
        compose.runOnIdle { showSearch = true }
        compose.weaveFrames(2) { }
        val after = compose.onNodeWithText("Account").getBoundsInRoot().top.value
        assertTrue("the search field is open at once", after > start)
        val settled = compose.weaveFrames(10) { onNodeWithText("Account").getBoundsInRoot().top.value }
        assertEquals("no sliding frames under reduce motion", 1, settled.distinct().size)
        compose.mainClock.autoAdvance = true
    }

    @Composable
    private fun SettingsVisual(focusTag: String? = null) {
        val firstTop = Weave.space.space0
        WeaveSettingsScreen(
            title = "Settings",
            onBack = {},
            query = "",
            onQueryChange = {},
        ) {
            weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                weaveGroup(key = "account-rows", items = listOf("Ananya Iyer"), itemKey = { it }) { name ->
                    WeaveListRow(
                        title = name,
                        modifier = if (focusTag == null) Modifier else Modifier.testTag(focusTag),
                        subtitle = "98765 43210",
                        leading = { WeaveAvatar(name) },
                        chevron = true,
                        onClick = {},
                    )
                }
            }
            weaveSection(key = "appearance", title = "Appearance") {
                weaveGroup(key = "appearance-rows", items = listOf("Theme"), itemKey = { it }) {
                    WeaveListRow(
                        title = "Theme",
                        subtitle = "System, light or dark",
                        leading = { WeaveIconTile(Weave.icons.palette) },
                        chevron = true,
                        onClick = {},
                    )
                }
            }
            weaveSection(key = "notifications", title = "Notifications") {
                weaveGroup(
                    key = "notification-rows",
                    items = listOf("Notifications", "Quiet hours"),
                    itemKey = { it },
                ) { title ->
                    WeaveListRow(
                        title = title,
                        subtitle = if (title == "Notifications") "Order updates" else "22:00 – 07:00",
                        leading = { WeaveIconTile(if (title == "Notifications") Weave.icons.bell else Weave.icons.clock) },
                        trailing = { WeaveSwitch(title == "Notifications", {}) },
                    )
                }
            }
            weaveSection(key = "data", title = "Data") {
                weaveGroup(
                    key = "data-rows",
                    items = listOf("Import from file", "Export data"),
                    itemKey = { it },
                ) { title ->
                    WeaveListRow(
                        title = title,
                        leading = { WeaveIconTile(if (title == "Import from file") Weave.icons.upload else Weave.icons.download) },
                        chevron = true,
                        onClick = {},
                    )
                }
            }
        }
    }

    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }
}
