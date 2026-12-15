package com.muthukumar.weave.templates

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.click as touchClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveProgressBar
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant

/** WeaveStatusScreen: pictures per kind, defaults, button rules, countdown, kind changes, a11y and scrolling. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    private var view: View? = null

    private fun nodeInfo(node: SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    /** Nodes Android actually offers: placed, with room, and not hidden (the bar's faded title is none of these). */
    private fun offered(node: SemanticsNode): Boolean {
        var current: SemanticsNode? = node
        while (current != null) {
            if (!current.layoutInfo.isPlaced) return false
            if (current.boundsInRoot.isEmpty) return false
            if (current.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
                current.config.getOrNull(SemanticsProperties.InvisibleToUser) != null
            ) {
                return false
            }
            current = current.parent
        }
        return true
    }

    private fun visibleNodes(text: String): List<SemanticsNode> =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().filter(::offered)

    private fun liveRegionOf(node: SemanticsNode): LiveRegionMode? {
        var current: SemanticsNode? = node
        while (current != null) {
            current.config.getOrNull(SemanticsProperties.LiveRegion)?.let { return it }
            current = current.parent
        }
        return null
    }

    private val pastRetryAt: Instant = Instant.parse("2020-01-01T00:00:00Z")

    @Composable
    private fun Visual(
        kind: WeaveStatusKind = WeaveStatusKind.Error,
        details: String? = null,
        retryAt: Instant? = null,
        usage: Boolean = false,
        onBack: (() -> Unit)? = {},
    ) {
        WeaveStatusScreen(
            kind = kind,
            details = details,
            onPrimary = {},
            secondaryText = if (kind == WeaveStatusKind.Error) "Work offline" else null,
            onSecondary = if (kind == WeaveStatusKind.Error) ({}) else null,
            onBack = onBack,
            retryAt = retryAt,
            usage = if (usage) {
                {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveProgressBar(0.92f, label = "Monthly usage", showValue = true)
                        WeaveText(
                            "₹4,600 of ₹5,000 used · resets 1 Jan",
                            Modifier.fillMaxWidth(),
                            style = Weave.type.caption,
                            color = Weave.colors.textSecondary,
                        )
                    }
                }
            } else {
                null
            },
        )
    }

    // region snapshots

    @Test
    fun errorWithDetailsSnapshot() = compose.weaveSnapshot("WeaveStatusScreen", weaveVariants(TestThemes.all)) {
        Visual(details = "UnknownHostException: api.saanvi.in · GET /tasks · 98765 43210")
    }

    @Test
    fun successSnapshot() = compose.weaveSnapshot("WeaveStatusScreen/WeaveStatusScreen_success", weaveVariants(TestThemes.all)) {
        Visual(kind = WeaveStatusKind.Success)
    }

    @Test
    fun offlineSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_offline",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.Offline) }

    @Test
    fun emptySnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_empty",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.Empty) }

    @Test
    fun maintenanceSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_maintenance",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.Maintenance) }

    @Test
    fun notFoundSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_notfound",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.NotFound) }

    @Test
    fun forbiddenSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_forbidden",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.Forbidden) }

    @Test
    fun updateRequiredSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_update",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.UpdateRequired) }

    @Test
    fun rateLimitedSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_ratelimited",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.RateLimited, retryAt = pastRetryAt) }

    @Test
    fun quotaSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_quota",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.QuotaReached, usage = true) }

    @Test
    fun sizesSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_sizes",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) { Visual(kind = WeaveStatusKind.Offline) }

    @Test
    fun noBackSnapshot() = compose.weaveSnapshot(
        "WeaveStatusScreen/WeaveStatusScreen_noback",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f)),
    ) { Visual(kind = WeaveStatusKind.Empty, onBack = null) }

    // endregion

    private data class Defaults(val title: String, val message: String, val primary: String)

    @Test
    fun everyKindShowsItsEnglishDefaults() {
        val expected = mapOf(
            WeaveStatusKind.Error to Defaults("Something went wrong", "Check your connection and try again.", "Try again"),
            WeaveStatusKind.Offline to Defaults("You're offline", "Showing what's saved on this device.", "Try again"),
            WeaveStatusKind.Success to Defaults("Done", "Everything went through successfully.", "Continue"),
            WeaveStatusKind.Empty to Defaults("Nothing here yet", "There's nothing to show yet. Check back later.", "Try again"),
            WeaveStatusKind.Maintenance to Defaults("We'll be back soon", "This is down for scheduled maintenance. Please try again later.", "Try again"),
            WeaveStatusKind.NotFound to Defaults("Page not found", "This page may have moved or been deleted.", "Go back"),
            WeaveStatusKind.Forbidden to Defaults("You don't have access", "You don't have permission to view this. Ask the owner for access.", "Go back"),
            WeaveStatusKind.RateLimited to Defaults("Too many requests", "Please wait a moment and try again.", "Try again"),
            WeaveStatusKind.QuotaReached to Defaults("You've used this month's limit", "You've reached your monthly limit. Upgrade to continue, or wait until next month.", "See plans"),
            WeaveStatusKind.UpdateRequired to Defaults("Update required", "This version is no longer supported. Update the app to continue.", "Update now"),
        )
        var kind by mutableStateOf(WeaveStatusKind.Error)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(kind = kind, onPrimary = {}, onBack = {})
        }
        compose.waitForIdle()
        for ((shown, defaults) in expected) {
            compose.runOnIdle { kind = shown }
            compose.waitForIdle()
            assertEquals("the title is said once on " + shown, 1, visibleNodes(defaults.title).size)
            compose.onNodeWithText(defaults.message).assertExists()
            compose.onNodeWithText(defaults.primary).assertExists()
            assertEquals(
                "exactly one heading on " + shown,
                1,
                compose.onAllNodes(heading, useUnmergedTree = true).fetchSemanticsNodes().count(::offered),
            )
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun emptyMessageHidesAndBlankTitleAndPrimaryFallBackAsDocumented() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(
                kind = WeaveStatusKind.Error,
                title = "",
                message = "",
                primaryText = "",
                onPrimary = {},
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Something went wrong").assertExists()
        assertEquals(0, compose.onAllNodesWithText("Check your connection and try again.").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("Try again").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun aButtonExistsOnlyWithItsCallback() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(
                kind = WeaveStatusKind.Error,
                primaryText = "Custom retry",
                secondaryText = "Work offline",
            )
        }
        compose.waitForIdle()
        assertEquals("the default or custom primary needs onPrimary", 0, compose.onAllNodesWithText("Custom retry").fetchSemanticsNodes().size)
        assertEquals("the default Try again needs onPrimary", 0, compose.onAllNodesWithText("Try again").fetchSemanticsNodes().size)
        assertEquals("a secondary text needs its callback", 0, compose.onAllNodesWithText("Work offline").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun givenBothTextAndCallbackBothButtonsShowAndCall() {
        var primary = 0
        var secondary = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(
                kind = WeaveStatusKind.Error,
                onPrimary = { primary++ },
                secondaryText = "Work offline",
                onSecondary = { secondary++ },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Try again").performClick()
        compose.onNodeWithText("Work offline").performClick()
        assertEquals(1, primary)
        assertEquals(1, secondary)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickTapsCallOnceAndTheButtonIsReadyAgainAfterTheWindow() {
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            // SuccessState has no tap gate of its own, so this also proves the screen's gate.
            WeaveStatusScreen(kind = WeaveStatusKind.Success, onPrimary = { calls++ })
        }
        compose.waitForIdle()
        compose.onNodeWithText("Continue").performClick()
        compose.onNodeWithText("Continue").performClick()
        assertEquals("two quick taps act once", 1, calls)
        compose.mainClock.advanceTimeBy(1000)
        compose.waitForIdle()
        compose.onNodeWithText("Continue").performClick()
        assertEquals("a caller that never answers does not leave it stuck", 2, calls)
    }

    @Test
    fun backButtonCallsOnce() {
        var backs = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(kind = WeaveStatusKind.NotFound, onBack = { backs++ })
        }
        compose.waitForIdle()
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode()
        assertTrue("back is a real control", nodeInfo(back).isEnabled)
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals("two quick back taps act once", 1, backs)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun nullBackDrawsNoBackButton() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(kind = WeaveStatusKind.NotFound, onPrimary = {})
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(hasContentDescription("Back")).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun aFutureRetryAtDisablesThePrimaryAndShowsTheCountdownWithoutAnnouncingSeconds() {
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(
                kind = WeaveStatusKind.RateLimited,
                onPrimary = { calls++ },
                retryAt = Instant.now().plusSeconds(3600),
            )
        }
        compose.waitForIdle()
        val button = compose.onNodeWithText("Try again").fetchSemanticsNode()
        assertFalse("the primary cannot be used while the countdown runs", nodeInfo(button).isEnabled)
        val countdown = compose.onNode(hasText("Try again in", substring = true)).fetchSemanticsNode()
        assertEquals("the running seconds are not a live region", null, liveRegionOf(countdown))
        assertEquals(0, compose.onAllNodesWithText("You can try again now").fetchSemanticsNodes().size)
        runCatching { compose.onNodeWithText("Try again").performClick() }
        assertEquals(0, calls)
        compose.assertWeaveA11y()
    }

    @Test
    fun aPastRetryAtIsUsableAtOnce() {
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(
                kind = WeaveStatusKind.RateLimited,
                onPrimary = { calls++ },
                retryAt = pastRetryAt,
            )
        }
        compose.waitForIdle()
        val button = compose.onNodeWithText("Try again").fetchSemanticsNode()
        assertTrue("a past retryAt needs no waiting", nodeInfo(button).isEnabled)
        compose.onNodeWithText("You can try again now").assertExists()
        assertEquals(
            "already finished at open announces nothing",
            null,
            liveRegionOf(compose.onNodeWithText("You can try again now").fetchSemanticsNode()),
        )
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, calls)
        compose.assertWeaveA11y()
    }

    @Test
    fun thePrimaryBecomesUsableWhenTheCountdownEndsAndTheEndIsAnnouncedOnce() {
        var calls = 0
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(
                kind = WeaveStatusKind.RateLimited,
                onPrimary = { calls++ },
                retryAt = Instant.now().plusMillis(600),
            )
        }
        compose.waitForIdle()
        assertFalse(nodeInfo(compose.onNodeWithText("Try again").fetchSemanticsNode()).isEnabled)
        Thread.sleep(900)
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        assertTrue(
            "usable at the moment the countdown ends",
            nodeInfo(compose.onNodeWithText("Try again").fetchSemanticsNode()).isEnabled,
        )
        assertEquals(
            "the end is one polite announcement",
            LiveRegionMode.Polite,
            liveRegionOf(compose.onNodeWithText("You can try again now").fetchSemanticsNode()),
        )
        compose.onNodeWithText("Try again").performClick()
        assertEquals(1, calls)
    }

    @Test
    fun detailsExpandOnErrorKinds() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(
                kind = WeaveStatusKind.Error,
                details = "UnknownHostException: api.saanvi.in · 98765 43210",
                onPrimary = {},
            )
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithText("UnknownHostException: api.saanvi.in · 98765 43210").fetchSemanticsNodes().size)
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("UnknownHostException: api.saanvi.in · 98765 43210").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun detailsAreIgnoredOnSuccess() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(
                kind = WeaveStatusKind.Success,
                details = "trace-that-must-not-show",
                onPrimary = {},
            )
        }
        compose.waitForIdle()
        assertEquals(
            "Success has no details part, so details are ignored there",
            0,
            compose.onAllNodesWithText("trace-that-must-not-show", useUnmergedTree = true).fetchSemanticsNodes().size,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun usageStandsAboveThePrimaryOnQuotaReached() {
        compose.setWeaveContent(reduceMotion = true) {
            Visual(kind = WeaveStatusKind.QuotaReached, usage = true)
        }
        compose.waitForIdle()
        val usageBounds = compose.onNodeWithText("₹4,600 of ₹5,000 used · resets 1 Jan").fetchSemanticsNode().boundsInRoot
        val primaryBounds = compose.onNodeWithText("See plans").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "usage is read before the button it explains",
            usageBounds.top < primaryBounds.top,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun changingKindKeepsTheOutgoingPagesWordsHiddenAndUntappableWhileItFades() {
        var kind by mutableStateOf(WeaveStatusKind.Offline)
        var offlineCalls = 0
        var successCalls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            val current = kind
            WeaveStatusScreen(
                kind = current,
                title = if (current == WeaveStatusKind.Offline) "You're offline" else "Done now",
                message = if (current == WeaveStatusKind.Offline) "Showing what's saved." else "All finished.",
                primaryText = if (current == WeaveStatusKind.Offline) "Try again" else "Continue",
                onPrimary = { if (current == WeaveStatusKind.Offline) offlineCalls++ else successCalls++ },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { kind = WeaveStatusKind.Success }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(
            "while it fades the outgoing page is not offered to a reader",
            0,
            visibleNodes("You're offline").size,
        )
        // The outgoing page stays composed while it fades, with its own words.
        val frames = compose.weaveFrames(40) {
            onAllNodesWithText("You're offline", useUnmergedTree = true).fetchSemanticsNodes().size
        }
        assertTrue("the outgoing page starts visible: " + frames.take(6), frames.first() > 0)
        assertTrue("and stays while it fades: " + frames.take(10), frames.take(10).count { it > 0 } >= 2)
        assertEquals("and leaves when the fade is over", 0, frames.last())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Done now").assertExists()
        assertEquals(0, offlineCalls)
        assertEquals(0, successCalls)
        compose.assertWeaveA11y()
    }

    @Test
    fun tapDuringTheExitFadeDoesNothing() {
        var kind by mutableStateOf(WeaveStatusKind.Offline)
        var offlineCalls = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            val current = kind
            WeaveStatusScreen(
                kind = current,
                title = if (current == WeaveStatusKind.Offline) "You're offline" else "Done now",
                message = if (current == WeaveStatusKind.Offline) {
                    "Showing what's saved on this device while the connection comes back. " +
                        "Everything you saved is still here and safe to read."
                } else {
                    "All finished."
                },
                secondaryText = if (current == WeaveStatusKind.Offline) "Work offline" else null,
                onSecondary = { offlineCalls++ },
                onPrimary = {},
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { kind = WeaveStatusKind.Success }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        // The outgoing secondary button sits below the incoming page's own bounds, so only the
        // leaving-page tap block can stop this touch reaching it.
        val outgoing = compose.onAllNodesWithText("Work offline", useUnmergedTree = true).fetchSemanticsNodes().single()
        val bounds = outgoing.boundsInRoot
        val centre = androidx.compose.ui.geometry.Offset(bounds.center.x, bounds.center.y)
        compose.onRoot().performTouchInput { touchClick(centre) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("a tap on the leaving page does nothing", 0, offlineCalls)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun aQuickSecondTapOnTheNextKindsButtonDoesNotUndoTheFirstTap() {
        var kind by mutableStateOf(WeaveStatusKind.Offline)
        var successCalls = 0
        compose.setWeaveContent(reduceMotion = true) {
            val current = kind
            WeaveStatusScreen(
                kind = current,
                onPrimary = {
                    if (current == WeaveStatusKind.Offline) kind = WeaveStatusKind.Success else successCalls++
                },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Try again").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Continue").assertExists()
        // Freeze the clock inside the double-tap window, then tap the new page's button.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Continue").performClick()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the second tap of the same double tap lands nowhere", 0, successCalls)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun successAndEmptyAnnounceTheirNewKindPolitely() {
        var kind by mutableStateOf(WeaveStatusKind.Error)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreen(kind = kind, onPrimary = {})
        }
        compose.waitForIdle()
        compose.runOnIdle { kind = WeaveStatusKind.Success }
        compose.waitForIdle()
        assertEquals(
            LiveRegionMode.Polite,
            liveRegionOf(compose.onNodeWithText("Done").fetchSemanticsNode()),
        )
        compose.runOnIdle { kind = WeaveStatusKind.Empty }
        compose.waitForIdle()
        assertEquals(
            LiveRegionMode.Polite,
            liveRegionOf(compose.onNodeWithText("Nothing here yet").fetchSemanticsNode()),
        )
        val errorTitleLive = run {
            compose.runOnIdle { kind = WeaveStatusKind.Error }
            compose.waitForIdle()
            liveRegionOf(compose.onNodeWithText("Something went wrong").fetchSemanticsNode())
        }
        assertEquals("the error kinds announce through WeaveErrorState's title", LiveRegionMode.Polite, errorTitleLive)
    }

    @Test
    fun longMultilingualTextIsNotCutAndThePageScrollsFromTheTop() {
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.height(240.dp)) {
                WeaveStatusScreen(
                    kind = WeaveStatusKind.Error,
                    title = "தமிழ் தலைப்பு மிக நீளமானது — சேமித்தது காட்டப்படுகிறது",
                    message = "இணையம் இல்லை. சேமித்தது காட்டப்படுகிறது · Showing what's saved on this device, and you can keep reading while you wait for the connection to return.",
                    details = "UnknownHostException: api.saanvi.in · फोन 98765 43210 · ₹ qualifier",
                    onPrimary = {},
                )
            }
        }
        compose.waitForIdle()
        val titleBounds = compose.onNodeWithText("தமிழ் தலைப்பு மிக நீளமானது — சேமித்தது காட்டப்படுகிறது", substring = true).fetchSemanticsNode().boundsInRoot
        assertTrue("the page starts at the top of its small room", titleBounds.top < 400f)
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Try again").performScrollTo().assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftKeepsTheBackButtonAndHeading() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveStatusScreen(kind = WeaveStatusKind.Forbidden, onPrimary = {}, onBack = {})
            }
        }
        compose.waitForIdle()
        val back = compose.onNodeWithContentDescription("Back").fetchSemanticsNode().boundsInRoot
        val title = visibleNodes("You don't have access").single().boundsInRoot
        assertTrue("in RTL the back button sits at the end side", back.left > title.left)
        compose.assertWeaveA11y()
    }

    @Test
    fun thePrimaryTakesKeyboardFocus() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            val inputMode = LocalInputModeManager.current
            androidx.compose.runtime.LaunchedEffect(Unit) {
                inputMode.requestInputMode(InputMode.Keyboard)
            }
            WeaveStatusScreen(kind = WeaveStatusKind.Offline, onPrimary = {})
        }
        compose.waitForIdle()
        compose.onNodeWithText("Try again").requestFocus()
        compose.waitForIdle()
        val focused = compose.onNodeWithText("Try again").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused)
        assertTrue("the primary is focused in keyboard mode", focused == true)
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun reduceMotionShowsTheNewKindWithoutFrames() {
        var kind by mutableStateOf(WeaveStatusKind.Error)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusScreen(kind = kind, onPrimary = {})
        }
        compose.waitForIdle()
        compose.runOnIdle { kind = WeaveStatusKind.Success }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Done").assertExists()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun theScreenPassesA11yInEveryKind() {
        var kind by mutableStateOf(WeaveStatusKind.Error)
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            val shown = kind
            WeaveStatusScreen(
                kind = shown,
                onPrimary = {},
                onBack = {},
                retryAt = if (shown == WeaveStatusKind.RateLimited) pastRetryAt else null,
                usage = if (shown == WeaveStatusKind.QuotaReached) {
                    { WeaveText("₹4,600 of ₹5,000 used") }
                } else {
                    null
                },
            )
        }
        compose.waitForIdle()
        for (shown in WeaveStatusKind.entries) {
            compose.runOnIdle { kind = shown }
            compose.waitForIdle()
            compose.assertWeaveA11y()
        }
    }
}
