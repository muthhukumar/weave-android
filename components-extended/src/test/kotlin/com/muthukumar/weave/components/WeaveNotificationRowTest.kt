package com.muthukumar.weave.components

import android.graphics.Rect
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Notification rows: unread, times, actions, dismiss, wrapping, RTL and a11y. */
@RunWith(RobolectricTestRunner::class)
class WeaveNotificationRowTest {
    @get:Rule val compose = createComposeRule()

    private val base = Instant.parse("2026-12-15T10:05:00Z")

    @Composable
    private fun Fixed(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalWeaveNow provides { base }, content = content)
    }

    @Test
    fun notificationRow() = compose.weaveSnapshot("WeaveNotificationRow", weaveVariants(TestThemes.all)) {
        Fixed {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveNotificationRow(
                    "Priya shared the October budget",
                    base.minus(Duration.ofMinutes(5)),
                    unread = true,
                    body = "Please check the supplier invoices before Friday.",
                    leading = { WeaveAvatar("Priya Nair") },
                    onClick = {},
                    onDismiss = {},
                )
                WeaveNotificationRow(
                    "Team meeting moved to 4:00",
                    base.minus(Duration.ofHours(2)),
                    body = "Can you still make it?",
                    leading = { WeaveIconTile(Weave.icons.calendar) },
                    onClick = {},
                    actions = {
                        WeaveButton("Accept", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                        WeaveButton("Decline", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                    },
                )
                WeaveNotificationRow(
                    "Backup finished",
                    base.minus(Duration.ofHours(6)),
                    body = "All 128 photos are safely backed up.",
                )
            }
        }
    }

    @Test
    fun longText() = compose.weaveSnapshot("WeaveNotificationRow_long", weaveVariants(TestThemes.all)) {
        Fixed {
            WeaveNotificationRow(
                "Reconcile the quarterly supplier invoices for the north region",
                base.minus(Duration.ofMinutes(5)),
                unread = true,
                body = "Priya asked for the revised totals, the GST breakdown and the payment reference before Friday afternoon.",
                leading = { WeaveAvatar("Priya Nair") },
                actions = {
                    WeaveButton("Accept", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                    WeaveButton("Decline", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                },
                onDismiss = {},
            )
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveNotificationRow_focus", "row") {
        Fixed {
            WeaveNotificationRow(
                "Priya shared the October budget",
                base.minus(Duration.ofMinutes(5)),
                Modifier.testTag("row"),
                unread = true,
                body = "Please check the supplier invoices before Friday.",
                leading = { WeaveAvatar("Priya Nair") },
                onClick = {},
            )
        }
    }

    @Test
    fun everyPartShowsAndBlankBodyTakesNoRoom() {
        var body by mutableStateOf<String?>("Please check the supplier invoices before Friday.")
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveNotificationRow(
                    "Priya shared the October budget",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    body = body,
                    leading = { WeaveAvatar("Priya Nair") },
                    onClick = {},
                    actions = { WeaveButton("Accept", {}, size = WeaveButtonSize.Small) },
                )
            }
        }
        compose.onNodeWithText("Priya shared the October budget").assertExists()
        compose.onNodeWithText("Please check the supplier invoices before Friday.").assertExists()
        compose.onNodeWithText("5m ago").assertExists()
        compose.onNodeWithText("Accept").assertExists()
        val withBody = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        body = ""
        compose.waitForIdle()
        compose.onNodeWithText("Please check the supplier invoices before Friday.").assertDoesNotExist()
        val withoutBody = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        assertTrue("a blank body takes no room: $withBody -> $withoutBody", withoutBody < withBody)
        body = "   "
        compose.waitForIdle()
        val blank = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        assertEquals(withoutBody, blank, 0.5f)
    }

    @Test
    fun unreadIsSaidFirstAndTheTitleDoesNotMoveWhenRead() {
        var unread by mutableStateOf(true)
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveNotificationRow(
                    "Daily standup notes",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    body = "Agenda attached",
                    unread = unread,
                    leading = { WeaveAvatar("Ana Ruiz") },
                    onClick = {},
                )
            }
        }
        compose.waitForIdle()
        val before = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        val firstWords = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertEquals("Unread", firstWords.first())
        unread = false
        compose.waitForIdle()
        val after = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        assertEquals("the title does not move", before, after, 0.5f)
        val readWords = compose.onNodeWithTag("row").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertFalse("a read row does not say Unread", readWords.contains("Unread"))
    }

    @Test
    fun readingARowFadesTheDotAndLeavesTheTitleInPlace() {
        var unread by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Fixed {
                WeaveNotificationRow(
                    "Daily standup notes",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    body = "Agenda attached",
                    unread = unread,
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val before = pixels("row")
        val titleBefore = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        unread = false
        compose.mainClock.advanceTimeByFrame()
        val first = pixels("row")
        compose.mainClock.advanceTimeByFrame()
        val next = pixels("row")
        compose.mainClock.advanceTimeBy(1_000)
        val end = pixels("row")
        assertTrue("the dot fades over frames rather than cutting", differing(first, next) > 0)
        assertTrue("the fade ends somewhere else", differing(first, end) > 0)
        assertTrue("something changed from unread", differing(before, end) > 0)
        val titleAfter = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        assertEquals(titleBefore, titleAfter, 0.5f)
    }

    @Test
    fun relativeTimeShowsFiveMinutesAgoYesterdayAndLastYear() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.of(2026, 12, 15)
        val fixed = today.atTime(12, 0).atZone(zone).toInstant()
        val fiveAgo = fixed.minus(Duration.ofMinutes(5))
        val yesterday = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant()
        val lastYear = LocalDate.of(2025, 12, 15).atTime(12, 0).atZone(zone).toInstant()
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalWeaveNow provides { fixed }) {
                Column {
                    WeaveNotificationRow("A", fiveAgo)
                    WeaveNotificationRow("B", yesterday)
                    WeaveNotificationRow("C", lastYear)
                }
            }
        }
        compose.onNodeWithText("5m ago").assertExists()
        compose.onNodeWithText("Yesterday").assertExists()
        compose.onNodeWithText("15 Dec 2025").assertExists()
    }

    @Test
    fun aTimeInTheFutureSaysJustNowNotInTheFuture() {
        compose.setWeaveContent(reduceMotion = true) {
            Fixed { WeaveNotificationRow("Wrong clock", base.plus(Duration.ofMinutes(3))) }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Just now").assertExists()
        assertTrue(compose.onAllNodesWithText("in ", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("−", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("-", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun relativeTimeTicksOnceAMinuteWithTheTestClockAndStopsWhenTheRowLeaves() {
        val fixed = base
        var clock = fixed
        var reads = 0
        var shown by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { reads++; clock }) {
                if (shown) {
                    WeaveNotificationRow("Daily standup notes", fixed.minus(Duration.ofMinutes(5)), Modifier.testTag("row"))
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("5m ago").assertExists()
        clock = fixed.plusSeconds(60)
        compose.mainClock.advanceTimeBy(60_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("6m ago").assertExists()
        compose.runOnIdle { shown = false }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val stopped = reads
        compose.mainClock.advanceTimeBy(120_000)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the clock is not read after the row leaves", stopped, reads)
    }

    @Test
    fun relativeTimeUsesTheDeviceClockWhenNoTestClockIsPinned() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveNotificationRow("Daily standup notes", Instant.now().minus(Duration.ofMinutes(5)))
        }
        compose.onNodeWithText("5m ago").assertExists()
    }

    @Test
    fun dismissActionExistsOnlyWithOnDismissAndActsOnce() {
        var dismiss by mutableStateOf<(() -> Unit)?>(null)
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            Fixed { WeaveNotificationRow("Backup finished", base, Modifier.testTag("row"), onDismiss = dismiss) }
        }
        compose.waitForIdle()
        fun dismissAction() = compose.onNodeWithTag("row").fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions).orEmpty().firstOrNull { it.label == "Dismiss" }
        assertEquals(null, dismissAction())
        dismiss = { calls++ }
        compose.waitForIdle()
        val action = requireNotNull(dismissAction()) { "Dismiss action missing" }
        assertTrue(action.action())
        assertTrue("a second quick Dismiss does nothing", action.action())
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    @Test
    fun tapsWhileTheRowLeavesDoNothing() {
        var rowClicks = 0
        var acceptClicks = 0
        var dismissCalls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Fixed {
                WeaveNotificationRow(
                    "Team meeting moved to 4:00",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    onClick = { rowClicks++ },
                    actions = { WeaveButton("Accept", { acceptClicks++ }, size = WeaveButtonSize.Small) },
                    onDismiss = { dismissCalls++ },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val accept = compose.onNodeWithText("Accept").fetchSemanticsNode().boundsInRoot.center -
            compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot.topLeft
        val dismiss = compose.onNodeWithTag("row").fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == "Dismiss" }
        assertTrue(dismiss.action())
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("row").performClick()
        compose.onNodeWithTag("row").performTouchInput { click() }
        // By position: a dismissed row's actions are gone for semantics, so no node is left to find.
        compose.onNodeWithTag("row").performTouchInput { click(accept) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("row taps do nothing while it leaves", 0, rowClicks)
        assertEquals("action taps do nothing while it leaves", 0, acceptClicks)
        assertTrue("Dismiss does not run twice", dismiss.action())
        assertEquals(1, dismissCalls)
    }

    @Test
    fun aCallerThatKeepsTheRowAfterDismissDoesNotLeaveItStuck() {
        var rowClicks = 0
        var acceptClicks = 0
        var dismissCalls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Fixed {
                WeaveNotificationRow(
                    "Team meeting moved to 4:00",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    onClick = { rowClicks++ },
                    actions = { WeaveButton("Accept", { acceptClicks++ }, size = WeaveButtonSize.Small) },
                    onDismiss = { dismissCalls++ },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val dismiss = compose.onNodeWithTag("row").fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == "Dismiss" }
        assertTrue(dismiss.action())
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("row").performClick()
        compose.onNodeWithText("Accept").performTouchInput { click() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a refused dismissal leaves the row usable again", 1, rowClicks)
        assertEquals(1, acceptClicks)
        val again = compose.onNodeWithTag("row").fetchSemanticsNode()
            .config.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == "Dismiss" }
        assertTrue(again.action())
        assertEquals(2, dismissCalls)
    }

    @Test
    fun tappingAnActionNeverOpensTheRow() {
        var rowClicks = 0
        var acceptClicks = 0
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveNotificationRow(
                    "Team meeting moved to 4:00",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    onClick = { rowClicks++ },
                    actions = { WeaveButton("Accept", { acceptClicks++ }, size = WeaveButtonSize.Small) },
                )
            }
        }
        compose.onNodeWithText("Accept").performTouchInput { click() }
        compose.waitForIdle()
        assertEquals(1, acceptClicks)
        assertEquals("Accept is its own stop", 0, rowClicks)
        compose.onNodeWithTag("row").performClick()
        compose.waitForIdle()
        assertEquals(1, rowClicks)
        assertEquals(1, acceptClicks)
    }

    @Test
    fun twoActionsWrapWholeAt200PercentOn320dpInsteadOfSqueezing() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8)) {
                        WeaveNotificationRow(
                            "Team meeting moved to 4:00",
                            base.minus(Duration.ofMinutes(5)),
                            Modifier.testTag("row"),
                            body = "Can you still make it?",
                            leading = { WeaveAvatar("Priya Nair") },
                            actions = {
                                WeaveButton("Accept invite", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                                WeaveButton("Decline invite", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                            },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val acceptText = textLayout("Accept invite")
        val declineText = textLayout("Decline invite")
        assertFalse("Accept stays whole", acceptText.isLineEllipsized(0))
        assertFalse("Decline stays whole", declineText.isLineEllipsized(0))
        val buttons = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)).fetchSemanticsNodes()
        assertEquals(2, buttons.size)
        val sorted = buttons.sortedBy { it.boundsInRoot.top }
        assertTrue(
            "the second action wraps under the first: ${sorted[0].boundsInRoot} / ${sorted[1].boundsInRoot}",
            sorted[1].boundsInRoot.top >= sorted[0].boundsInRoot.bottom - 1f,
        )
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        for (button in buttons) assertTrue("inside the row", button.boundsInRoot.right <= row.right.value + 1f)
    }

    @Test
    fun longBodyIsTwoLinesAndTitleWrapsWithoutClipping() {
        val longTitle = "Reconcile the quarterly supplier invoices for the north region"
        val longBody = "Priya asked for the revised totals, the GST breakdown and the payment reference before Friday afternoon, and a copy for the auditor."
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8)) {
                        WeaveNotificationRow(longTitle, base.minus(Duration.ofMinutes(5)), Modifier.testTag("row"), body = longBody)
                    }
                }
            }
        }
        compose.waitForIdle()
        val body = textLayout(longBody)
        assertEquals("body is two lines", 2, body.lineCount)
        assertTrue("the second line ellipsizes", body.isLineEllipsized(1))
        val title = textLayout(longTitle)
        assertTrue("the title wraps", title.lineCount > 2)
        assertFalse("the title is not cut short", title.didOverflowHeight)
        assertFalse("the title ends without an ellipsis", title.isLineEllipsized(title.lineCount - 1))
        compose.assertWeaveA11y()
    }

    @Test
    fun platformNodeOffersDismissOnlyWhenGiven() {
        var view: View? = null
        var dismiss by mutableStateOf<(() -> Unit)?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            Fixed {
                WeaveNotificationRow(
                    "Team meeting moved to 4:00",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    onClick = {},
                    onDismiss = dismiss,
                )
            }
        }
        compose.waitForIdle()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        val node = compose.onNodeWithTag("row").fetchSemanticsNode()
        val without = requireNotNull(provider.createAccessibilityNodeInfo(node.id))
        assertFalse(without.actionList.any { it.label == "Dismiss" })
        dismiss = {}
        compose.waitForIdle()
        val info = requireNotNull(provider.createAccessibilityNodeInfo(node.id))
        assertTrue("Dismiss is offered on the platform node", info.actionList.any { it.label == "Dismiss" })
        val density = node.layoutInfo.density.density
        val rect = Rect()
        info.getBoundsInScreen(rect)
        assertTrue("row height is at least 48dp: ${rect.height()}", rect.height() >= 48 * density - 1)
    }

    private fun rowBounds(tag: String) = compose.onNodeWithTag(tag).getBoundsInRoot()

    @Test
    fun rightToLeftMirrorsTheRowAndKeepsTheTimeInOrder() {
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                Column {
                    WeaveNotificationRow(
                        "Daily standup notes",
                        base.minus(Duration.ofMinutes(5)),
                        Modifier.testTag("ltr"),
                        leading = { Box(Modifier.testTag("avatar-ltr").width(Weave.space.space10).height(Weave.space.space10)) },
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        WeaveNotificationRow(
                            "Daily standup notes",
                            base.minus(Duration.ofMinutes(5)),
                            Modifier.testTag("rtl"),
                            leading = { Box(Modifier.testTag("avatar-rtl").width(Weave.space.space10).height(Weave.space.space10)) },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val ltrAvatar = compose.onNodeWithTag("avatar-ltr", useUnmergedTree = true).getBoundsInRoot()
        val ltrRow = rowBounds("ltr")
        val rtlAvatar = compose.onNodeWithTag("avatar-rtl", useUnmergedTree = true).getBoundsInRoot()
        val rtlRow = rowBounds("rtl")
        assertTrue("LTR avatar leads from the start", (ltrAvatar.left - ltrRow.left).value < ltrRow.width.value / 2)
        assertTrue("RTL avatar mirrors to the end", (rtlAvatar.left - rtlRow.left).value > rtlRow.width.value / 2)
        assertEquals(2, compose.onAllNodesWithText("5m ago").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun aParentAsTallAsItsTallestChildGetsTheSameHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Fixed {
                    Column(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8).verticalScroll(rememberScrollState())) {
                        WeaveNotificationRow(
                            "Daily standup notes",
                            base.minus(Duration.ofMinutes(5)),
                            Modifier.testTag("plain"),
                            body = "Agenda attached",
                        )
                        Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                            WeaveNotificationRow(
                                "Daily standup notes",
                                base.minus(Duration.ofMinutes(5)),
                                body = "Agenda attached",
                            )
                        }
                    }
                }
            }
        }
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("$plain px", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
    }

    @Test
    fun everyStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveNotificationRow(
                        "Priya shared the October budget",
                        base.minus(Duration.ofMinutes(5)),
                        body = "Please check the supplier invoices before Friday.",
                        unread = true,
                        leading = { WeaveAvatar("Priya Nair") },
                        onClick = {},
                        onDismiss = {},
                    )
                    WeaveNotificationRow(
                        "Team meeting moved to 4:00",
                        base.minus(Duration.ofHours(2)),
                        body = "Can you still make it?",
                        leading = { WeaveIconTile(Weave.icons.calendar) },
                        actions = {
                            WeaveButton("Accept", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small)
                            WeaveButton("Decline", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small)
                        },
                        onClick = {},
                    )
                    WeaveNotificationRow("Backup finished", base.minus(Duration.ofHours(6)))
                    WeaveNotificationRow("Backup finished", base.minus(Duration.ofHours(6)), body = "   ")
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun leadingOpensAndClosesSidewaysWithMotion() {
        var showLeading by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Fixed {
                WeaveNotificationRow(
                    "Daily standup notes",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    leading = if (showLeading) {
                        { Box(Modifier.width(Weave.space.space10).height(Weave.space.space10)) }
                    } else {
                        null
                    },
                )
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun titleLeft(): Float = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        val start = titleLeft()
        compose.runOnIdle { showLeading = true }
        Snapshot.sendApplyNotifications()
        val opening = List(50) {
            compose.mainClock.advanceTimeByFrame()
            titleLeft()
        }
        assertTrue("the title glides over many frames: ${opening.distinct().size}", opening.distinct().size > 4)
        assertEquals("the leading slot and its gap take their room", start + 52f, opening.last(), 1.5f)
        compose.runOnIdle { showLeading = false }
        Snapshot.sendApplyNotifications()
        val closing = List(50) {
            compose.mainClock.advanceTimeByFrame()
            titleLeft()
        }
        assertTrue("the title glides back over many frames: ${closing.distinct().size}", closing.distinct().size > 4)
        assertEquals("the gap closes completely", start, closing.last(), 1f)
    }

    @Test
    fun bodyOpensAndClosesWithMotion() {
        var body by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Fixed { WeaveNotificationRow("Daily standup notes", base.minus(Duration.ofMinutes(5)), Modifier.testTag("row"), body = body) }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun height(): Float = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        val start = height()
        compose.runOnIdle { body = "Agenda attached" }
        Snapshot.sendApplyNotifications()
        val opening = List(50) {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("the body opens through many heights: ${opening.distinct().size}", opening.distinct().size > 4)
        assertTrue("the row grew: $start -> ${opening.last()}", opening.last() > start + 4f)
        compose.runOnIdle { body = null }
        Snapshot.sendApplyNotifications()
        val closing = List(50) {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("the body closes through many heights: ${closing.distinct().size}", closing.distinct().size > 4)
        assertEquals("the row returns to its height", start, closing.last(), 0.5f)
    }

    @Test
    fun actionsOpenAndCloseWithMotion() {
        var showActions by mutableStateOf(false)
        val accept: @Composable RowScope.() -> Unit = {
            WeaveButton("Accept", {}, size = WeaveButtonSize.Small)
        }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            Fixed {
                WeaveNotificationRow(
                    "Daily standup notes",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    actions = if (showActions) accept else null,
                )
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun height(): Float = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        val start = height()
        compose.runOnIdle { showActions = true }
        Snapshot.sendApplyNotifications()
        val opening = List(50) {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("the actions open through many heights: ${opening.distinct().size}", opening.distinct().size > 4)
        assertTrue("the row grew for the actions: $start -> ${opening.last()}", opening.last() > start + 4f)
        compose.runOnIdle { showActions = false }
        Snapshot.sendApplyNotifications()
        val closing = List(50) {
            compose.mainClock.advanceTimeByFrame()
            height()
        }
        assertTrue("the actions close through many heights: ${closing.distinct().size}", closing.distinct().size > 4)
        assertEquals("the row returns to its height", start, closing.last(), 0.5f)
    }

    @Test
    fun reduceMotionShowsABodyInOneFrameWithoutSliding() {
        var body by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Fixed { WeaveNotificationRow("Daily standup notes", base.minus(Duration.ofMinutes(5)), Modifier.testTag("row"), body = body) }
        }
        compose.mainClock.advanceTimeByFrame()
        val before = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        compose.runOnIdle { body = "Agenda attached" }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Agenda attached", useUnmergedTree = true).assertExists()
        val after = compose.onNodeWithTag("row").getBoundsInRoot().height.value
        assertTrue("the body takes its full room at once: $before -> $after", after > before)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(after, compose.onNodeWithTag("row").getBoundsInRoot().height.value, 0.5f)
    }

    @Test
    fun reduceMotionSnapsTheLeadingSlotIntoPlaceWithoutAnimating() {
        var showLeading by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveNotificationRow(
                    "Daily standup notes",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    leading = if (showLeading) {
                        { Box(Modifier.width(Weave.space.space10).height(Weave.space.space10)) }
                    } else {
                        null
                    },
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        fun titleLeft(): Float = compose.onNodeWithText("Daily standup notes", useUnmergedTree = true).getBoundsInRoot().left.value
        val start = titleLeft()
        compose.runOnIdle { showLeading = true }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val settled = titleLeft()
        assertTrue("the leading slot and its gap take their room at once", settled >= start + 30f)
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        assertEquals(settled, titleLeft(), 0.5f)
    }

    @Test
    fun theLeadingAvatarAndIconSitOnTheTitleFirstLine() {
        var lineHalf = 0f
        var space3 = 0f
        compose.setWeaveContent(reduceMotion = true) {
            lineHalf = Weave.type.body.lineHeight.value / 2f
            space3 = Weave.space.space3.value
            Fixed {
                Column {
                    WeaveNotificationRow(
                        "Priya shared the October budget",
                        base.minus(Duration.ofMinutes(5)),
                        Modifier.testTag("avatarRow"),
                        body = "Please check the supplier invoices before Friday and the revised totals.",
                        leading = { WeaveAvatar("Priya Nair", Modifier.testTag("avatarLead")) },
                        onClick = {},
                    )
                    WeaveNotificationRow(
                        "Team meeting moved to 4:00",
                        base.minus(Duration.ofHours(2)),
                        Modifier.testTag("iconRow"),
                        body = "Can you still make it?",
                        leading = { WeaveIconTile(Weave.icons.calendar, Modifier.testTag("iconLead")) },
                        onClick = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        for ((title, leadTag, rowTag) in listOf(
            Triple("Priya shared the October budget", "avatarLead", "avatarRow"),
            Triple("Team meeting moved to 4:00", "iconLead", "iconRow"),
        )) {
            val titleTop = compose.onNodeWithText(title, useUnmergedTree = true).getBoundsInRoot().top.value
            val lead = compose.onNodeWithTag(leadTag, useUnmergedTree = true).getBoundsInRoot()
            val rowTop = compose.onNodeWithTag(rowTag, useUnmergedTree = true).getBoundsInRoot().top.value
            val firstLineCenter = titleTop + lineHalf
            val leadCenter = (lead.top.value + lead.bottom.value) / 2f
            assertEquals("$title: the leading block is centred on the title's first line, not the whole text block (titleTop $titleTop, lineHalf $lineHalf, lead $lead)", firstLineCenter, leadCenter, 1.5f)
            assertEquals("$title: with the row's normal space3 inset above the taller block", space3, lead.top.value - rowTop, 1f)
        }
    }

    @Test
    fun theUnreadDotTakesItsOwnPlaceLikeAListRow() {
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                Column {
                    WeaveNotificationRow(
                        "Unread notice",
                        base.minus(Duration.ofMinutes(5)),
                        Modifier.testTag("notice"),
                        unread = true,
                        leading = { Box(Modifier.testTag("noticeLead")) { WeaveAvatar("Priya Nair") } },
                        onClick = {},
                    )
                    WeaveListRow(
                        title = "Unread row",
                        modifier = Modifier.testTag("row"),
                        leading = { Box(Modifier.testTag("rowLead")) { WeaveAvatar("Priya Nair") } },
                        emphasis = true,
                        onClick = {},
                    )
                }
            }
        }
        compose.waitForIdle()
        val noticeTitle = compose.onNodeWithText("Unread notice", useUnmergedTree = true).getBoundsInRoot()
        val rowTitle = compose.onNodeWithText("Unread row", useUnmergedTree = true).getBoundsInRoot()
        val noticeRow = compose.onNodeWithTag("notice").getBoundsInRoot()
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        assertEquals("the dot takes the same gap in both rows", noticeTitle.left.value - noticeRow.left.value, rowTitle.left.value - row.left.value, 0.5f)
        assertTrue("both rows keep the title at one place with the dot drawn beside it", noticeTitle.left.value - noticeRow.left.value > 60f)
    }

    @Test
    fun aTitleOnlyRowSitsCentredWithTheNormalInset() {
        var space3 = 0f
        compose.setWeaveContent(reduceMotion = true) {
            space3 = Weave.space.space3.value
            Fixed {
                WeaveNotificationRow(
                    "Only a title",
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                )
            }
        }
        compose.waitForIdle()
        val row = compose.onNodeWithTag("row").getBoundsInRoot()
        val title = compose.onNodeWithText("Only a title", useUnmergedTree = true).getBoundsInRoot()
        val time = compose.onNodeWithText("5m ago", useUnmergedTree = true).getBoundsInRoot()
        val topGap = title.top.value - row.top.value
        val bottomGap = row.bottom.value - time.bottom.value
        assertEquals("the row's content is centred, not hung at the top", topGap, bottomGap, 1.2f)
        assertTrue("with at least the normal space3 inset above the title: " + topGap, topGap >= space3 - 0.2f)
    }

    private fun accentBounds(tag: String, accent: Color, fromX: Int = 0, toX: Int = Int.MAX_VALUE): androidx.compose.ui.geometry.Rect? {
        val image = pixels(tag)
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        for (y in 0 until image.height) for (x in fromX until minOf(toX, image.width)) {
            val p = image[x, y]
            val d = abs(p.red - accent.red) + abs(p.green - accent.green) + abs(p.blue - accent.blue)
            if (p.alpha > 0.9f && d < 0.08f) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        if (right < left) return null
        return androidx.compose.ui.geometry.Rect(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
    }

    @Test
    fun theUnreadDotEndsAtTheContentEdgeAndTheTitleKeepsItsWidth() {
        var accent = Color.Unspecified
        var space2 = 0f
        var space4 = 0f
        var diameter = 0f
        val longTitle = "Priya shared the October budget with the revised supplier totals"
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            space2 = Weave.space.space2.value
            space4 = Weave.space.space4.value
            diameter = (Weave.space.space1 + Weave.space.space05).value
            Fixed {
                WeaveNotificationRow(
                    longTitle,
                    base.minus(Duration.ofMinutes(5)),
                    Modifier.testTag("row"),
                    unread = true,
                )
            }
        }
        compose.waitForIdle()
        val row = compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val density = compose.onNodeWithTag("row").fetchSemanticsNode().layoutInfo.density.density
        val local = accentBounds("row", accent, (row.width / 2f).toInt(), row.width.toInt()) ?: error("no unread dot drawn")
        val contentEnd = row.width - space4 * density
        assertEquals("the unread dot ends at the content's end edge", contentEnd, local.right, 1f)
        val title = textLayout(longTitle)
        val contentWidth = row.width - 2 * space4 * density
        val expectedTitleWidth = contentWidth - (space2 + diameter) * density
        assertEquals("the title gets the room left by only space2 and the dot", expectedTitleWidth, title.size.width.toFloat(), 1f)
    }

    @Test
    fun unreadDotsSitAtTheEndOfTheTitleLineInBothRows() {
        var accent = Color.Unspecified
        var gapDp = 0f
        compose.setWeaveContent(reduceMotion = true) {
            accent = Weave.colors.accent
            gapDp = Weave.space.space2.value
            Fixed {
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    Column {
                        WeaveNotificationRow(
                            "Unread notice",
                            base.minus(Duration.ofMinutes(5)),
                            Modifier.testTag("notice"),
                            unread = true,
                            leading = { WeaveAvatar("Priya Nair") },
                            onClick = {},
                        )
                        WeaveListRow(
                            title = "Unread row",
                            modifier = Modifier.testTag("row"),
                            value = "3",
                            leading = { WeaveAvatar("Priya Nair") },
                            emphasis = true,
                            onClick = {},
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("notice").fetchSemanticsNode().layoutInfo.density.density
        val noticeRow = compose.onNodeWithTag("notice").fetchSemanticsNode().boundsInRoot
        val noticeTitle = compose.onNodeWithText("Unread notice", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val noticeLocal = accentBounds("notice", accent, (noticeRow.width / 2f).toInt(), noticeRow.width.toInt()) ?: error("notification dot missing")
        val noticeDot = androidx.compose.ui.geometry.Rect(noticeLocal.left + noticeRow.left, noticeLocal.top + noticeRow.top, noticeLocal.right + noticeRow.left, noticeLocal.bottom + noticeRow.top)
        assertTrue("the notification dot sits at the end of the row: " + noticeDot + " in " + noticeRow, noticeDot.center.x > noticeRow.center.x)
        assertTrue("after the title line: " + noticeDot + " title " + noticeTitle, noticeDot.left >= noticeTitle.right + gapDp * density - 1.5f)
        assertEquals("centred on the first line of the title", noticeTitle.center.y, noticeDot.center.y, 1.5f)

        val row = compose.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val rowTitle = compose.onNodeWithText("Unread row", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val value = compose.onNodeWithText("3", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val rowLocal = accentBounds("row", accent, (row.width / 2f).toInt(), row.width.toInt()) ?: error("list row dot missing")
        val rowDot = androidx.compose.ui.geometry.Rect(rowLocal.left + row.left, rowLocal.top + row.top, rowLocal.right + row.left, rowLocal.bottom + row.top)
        assertTrue("the list row dot sits at the end: " + rowDot + " in " + row, rowDot.center.x > row.center.x)
        assertTrue("after the title line: " + rowDot + " title " + rowTitle, rowDot.left >= rowTitle.right + gapDp * density - 1.5f)
        assertTrue("before the value slot: " + rowDot + " value " + value, rowDot.right <= value.left - gapDp * density + 1f)
        assertEquals("centred on the first line of the title", rowTitle.center.y, rowDot.center.y, 1.5f)
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun differing(a: PixelMap, b: PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]
                val q = b[x, y]
                if (maxOf(abs(p.red - q.red), abs(p.green - q.green), abs(p.blue - q.blue)) > 0.02f) count++
            }
        }
        return count
    }

    private fun textLayout(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        return requireNotNull(results.lastOrNull()) { "no text layout for $text" }
    }

    @Test
    fun aSlowExitAndAScreenReaderCannotPressAnActionOfADismissedRow() {
        var accepted = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveNotificationRow(
                "Team meeting",
                base,
                Modifier.testTag("row"),
                actions = { WeaveButton("Accept", { accepted++ }, size = WeaveButtonSize.Small) },
                onDismiss = {},
            )
        }
        compose.mainClock.advanceTimeByFrame()
        val at = compose.onNodeWithText("Accept").fetchSemanticsNode().boundsInRoot.center
        val row = compose.onNodeWithTag("row").fetchSemanticsNode()
        row.config.getOrNull(SemanticsActions.CustomActions).orEmpty().first { it.label == "Dismiss" }.action()
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("row").performTouchInput { click(Offset(at.x, at.y) - row.boundsInRoot.topLeft) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a tap half a second into the exit", 0, accepted)
        assertEquals("a screen reader finds no action", 0, compose.onAllNodes(hasText("Accept")).fetchSemanticsNodes().size)
    }
}
