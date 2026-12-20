package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.WeaveVariant
import com.muthukumar.weave.testing.WeaveVariantContent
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
import org.robolectric.annotation.Config

/** WeavePermissionScreen: its four states, copy swap, double taps, resume, insets, motion and accessibility. */
@RunWith(RobolectricTestRunner::class)
class WeavePermissionScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val deniedExplanation = "Allow it now, or continue without it."
    private val deniedForeverExplanation = "Permission is off. Turn it on in Settings."
    private val grantedTitle = "Permission granted"
    private val grantedMessage = "You're all set."

    private class TestLifecycleOwner : LifecycleOwner {
        val registry: LifecycleRegistry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }


    @Test
    fun default() = compose.weaveSnapshot("WeavePermissionScreen", weaveVariants(TestThemes.all)) {
        PermissionVisual(WeavePermissionState.NotAsked)
    }

    @Test
    fun denied() = compose.capturePermission("denied_", weaveVariants(TestThemes.all)) {
        PermissionVisual(WeavePermissionState.Denied)
    }

    @Test
    fun deniedForever() = compose.capturePermission("deniedForever_", weaveVariants(TestThemes.all)) {
        PermissionVisual(WeavePermissionState.DeniedForever)
    }

    @Test
    fun granted() = compose.capturePermission("granted_", weaveVariants(TestThemes.all)) {
        PermissionVisual(WeavePermissionState.Granted)
    }

    @Config(qualifiers = "w891dp-h411dp-mdpi")
    @Test
    fun adaptiveLandscape() = compose.capturePermission(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.PhoneLandscape)),
    ) {
        PermissionVisual(WeavePermissionState.NotAsked)
    }

    @Config(qualifiers = "w673dp-h841dp-mdpi")
    @Test
    fun adaptiveFoldable() = compose.capturePermission(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Foldable)),
    ) {
        PermissionVisual(WeavePermissionState.NotAsked)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun adaptiveTablet() = compose.capturePermission(
        "adaptive_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) {
        PermissionVisual(WeavePermissionState.NotAsked)
    }

    @Config(qualifiers = "w320dp-h608dp-mdpi")
    @Test
    fun narrow() = compose.capturePermission(
        "narrow_",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(2f)),
    ) {
        NarrowPermissionVisual()
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeavePermissionScreen", PERMISSION_PRIMARY_TAG) {
        PermissionVisual(WeavePermissionState.NotAsked)
    }



    @Test
    fun eachStateShowsItsOwnWordsActionsAndCallsTheRightCallback() {
        var state by mutableStateOf(WeavePermissionState.NotAsked)
        var requests = 0
        var settings = 0
        var skips = 0
        compose.setWeaveContent(reduceMotion = true) {
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
                state = state,
                onRequest = { requests++ },
                onOpenSettings = { settings++ },
                onSkip = { skips++ },
                bullets = listOf(
                    WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                    WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
                ),
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Stay on top of your bills").assertExists()
        assertTrue(
            "the title is a heading",
            compose.onAllNodesWithText("Stay on top of your bills", useUnmergedTree = true).fetchSemanticsNodes()
                .any { !it.hiddenFromA11y() && it.config.getOrNull(SemanticsProperties.Heading) != null },
        )
        compose.onNodeWithText("Due-date reminders").assertExists()
        compose.onNodeWithText("Allow").assertExists()
        compose.onNodeWithText("Not now").assertExists()
        assertTrue("NotAsked has no extra explanation", !compose.textVisible(deniedExplanation))
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        assertEquals("Allow calls onRequest once", 1, requests)
        assertEquals("Allow never calls onOpenSettings", 0, settings)
        compose.onNodeWithText("Allow").assertExists()
        assertEquals("the template asks for nothing itself", 1, requests)
        compose.assertWeaveA11y()

        compose.runOnIdle { state = WeavePermissionState.Denied }
        compose.waitForIdle()
        compose.onNodeWithText("Stay on top of your bills").assertExists()
        assertTrue("Denied adds the second explanation", compose.textVisible(deniedExplanation))
        compose.onNodeWithText("Allow").assertExists()
        compose.onNodeWithText("Not now").assertExists()
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        assertEquals("a new state unlocks Allow", 2, requests)
        compose.assertWeaveA11y()

        compose.runOnIdle { state = WeavePermissionState.DeniedForever }
        compose.waitForIdle()
        assertTrue("DeniedForever explains settings", compose.textVisible(deniedForeverExplanation))
        compose.onNodeWithText("Open settings").assertExists()
        compose.onNodeWithText("Allow").assertDoesNotExist()
        compose.onNodeWithText("Not now").assertExists()
        compose.onNodeWithText("Open settings").performClick()
        compose.waitForIdle()
        assertEquals("Open settings calls onOpenSettings", 1, settings)
        assertEquals("Open settings never calls onRequest", 2, requests)
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        assertEquals("Not now calls onSkip", 1, skips)
        compose.assertWeaveA11y()

        compose.runOnIdle { state = WeavePermissionState.Granted }
        compose.waitForIdle()
        compose.onNodeWithText(grantedTitle).assertExists()
        compose.onNodeWithText(grantedMessage).assertExists()
        compose.onNodeWithText("Stay on top of your bills").assertDoesNotExist()
        compose.onNodeWithText("Allow").assertDoesNotExist()
        compose.onNodeWithText("Open settings").assertDoesNotExist()
        compose.onNodeWithText("Not now").assertDoesNotExist()
        assertEquals("Granted has no actions left", 0, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        val live = compose.onAllNodes(SemanticsMatcherLive, useUnmergedTree = true).fetchSemanticsNodes()
            .filter { !it.hiddenFromA11y() }
        assertEquals("Granted announces its confirmation once", 1, live.size)
        assertEquals(LiveRegionMode.Polite, live.single().config[SemanticsProperties.LiveRegion])
        assertEquals("Granted calls nothing by itself", 1, skips)
        assertEquals(2, requests)
        assertEquals(1, settings)
        assertTrue(
            "Granted confirmation is a heading",
            compose.onAllNodesWithText(grantedTitle, useUnmergedTree = true).fetchSemanticsNodes()
                .any { !it.hiddenFromA11y() && it.config.getOrNull(SemanticsProperties.Heading) != null },
        )
        assertEquals("the message is visible once", 1, compose.visibleTextCount(grantedMessage))
        compose.assertWeaveA11y()
    }

    @Test
    fun customAllowAndSkipTextAreUsedWhereAllowed() {
        var state by mutableStateOf(WeavePermissionState.NotAsked)
        compose.setWeaveContent(reduceMotion = true) {
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow reminders for bills like ₹1,240 due Friday.",
                state = state,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
                allowText = "Enable notifications",
                skipText = "Maybe later",
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Enable notifications").assertExists()
        compose.onNodeWithText("Maybe later").assertExists()
        compose.runOnIdle { state = WeavePermissionState.Denied }
        compose.waitForIdle()
        compose.onNodeWithText("Enable notifications").assertExists()
        compose.runOnIdle { state = WeavePermissionState.DeniedForever }
        compose.waitForIdle()
        compose.onNodeWithText("Open settings").assertExists()
        compose.onNodeWithText("Enable notifications").assertDoesNotExist()
        compose.onNodeWithText("Maybe later").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun backIsLeftToTheAppAndNothingIsRequestedWithoutTheApp() {
        var appBacks = 0
        compose.runOnUiThread {
            compose.activity.onBackPressedDispatcher.addCallback(
                compose.activity,
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() {
                        appBacks++
                    }
                },
            )
        }
        compose.setWeaveContent(reduceMotion = true) {
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow reminders for bills like ₹1,240 due Friday.",
                state = WeavePermissionState.NotAsked,
                onRequest = {},
                onOpenSettings = {},
                onSkip = null,
            )
        }
        compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals("the template does not handle Back", 1, appBacks)
        compose.assertWeaveA11y()
    }



    @Test
    fun stateChangeFadesOutTheOldCopyHidesItAnnouncesTheNewMessageOnceAndKeepsButtonsInPlace() {
        compose.mainClock.autoAdvance = false
        var state by mutableStateOf(WeavePermissionState.NotAsked)
        compose.setWeaveContent(reduceMotion = false) {
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow reminders for bills like ₹1,240.",
                state = state,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
            )
        }
        compose.weaveFrames(5) { }
        val primaryBefore = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot

        compose.runOnIdle { state = WeavePermissionState.Denied }
        val oldBest = compose.weaveFrames(1) {
            val old = onAllNodesWithText("Allow reminders for bills like ₹1,240.", useUnmergedTree = true)
                .fetchSemanticsNodes()
            old.size to old.count { !it.hiddenFromA11y() }
        }.single()
        assertEquals("the outgoing copy is still composed for its fade", 1, oldBest.first)
        assertEquals("the outgoing copy is hidden from TalkBack at once", 0, oldBest.second)
        assertTrue("the new explanation is shown", compose.textVisible(deniedExplanation))
        val remaining = compose.weaveFrames(30) {
            compose.onAllNodesWithText(
                "Allow reminders for bills like ₹1,240.",
                useUnmergedTree = true,
            ).fetchSemanticsNodes().size
        }
        assertTrue("the old copy fades over more than one frame: $remaining", remaining.take(2).all { it > 0 })
        assertEquals("the outgoing copy is gone at the end", 0, remaining.last())
        val live = compose.onAllNodes(SemanticsMatcherLive, useUnmergedTree = true).fetchSemanticsNodes()
            .filter { !it.hiddenFromA11y() }
        assertEquals("only the new message is a visible live region", 1, live.size)
        assertTrue(
            "the live region carries the new message once",
            textOf(live.single()).contains(deniedExplanation),
        )
        val primaryAfter = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the button keeps its left edge", primaryBefore.left, primaryAfter.left, 0.5f)
        assertEquals("the button keeps its top edge", primaryBefore.top, primaryAfter.top, 0.5f)
        assertEquals("the button keeps its width", primaryBefore.width, primaryAfter.width, 0.5f)
        assertEquals("the button keeps its height", primaryBefore.height, primaryAfter.height, 0.5f)

        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val beforeLabel = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { state = WeavePermissionState.DeniedForever }
        compose.waitForIdle()
        compose.onNodeWithText("Open settings").assertExists()
        assertEquals("the primary keeps its place when its word changes", 1, compose.visibleTextCount("Open settings"))
        assertEquals("still one visible live region", 1, compose.onAllNodes(SemanticsMatcherLive, useUnmergedTree = true)
            .fetchSemanticsNodes().count { !it.hiddenFromA11y() })
        val afterLabel = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("DeniedForever keeps the button in place", beforeLabel.width, afterLabel.width, 0.5f)
        assertEquals(beforeLabel.top, afterLabel.top, 0.5f)
        assertTrue("the settings explanation is visible once", compose.textVisible(deniedForeverExplanation))
        compose.assertWeaveA11y()
    }

    @Test
    fun grantedFadesOutButtonsAndHiddenOutgoingButtonsIgnoreTaps() {
        compose.mainClock.autoAdvance = false
        var state by mutableStateOf(WeavePermissionState.NotAsked)
        var requests = 0
        compose.setWeaveContent(reduceMotion = false) {
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow reminders for bills like ₹1,240 due Friday.",
                state = state,
                onRequest = { requests++ },
                onOpenSettings = {},
                onSkip = {},
            )
        }
        compose.weaveFrames(5) { }
        compose.runOnIdle { state = WeavePermissionState.Granted }
        val first = compose.weaveFrames(1) {
            val allow = onAllNodesWithText("Allow", useUnmergedTree = true).fetchSemanticsNodes()
            allow.size to allow.count { !it.hiddenFromA11y() }
        }.single()
        assertEquals("the leaving buttons are still composed during the exit", 1, first.first)
        assertEquals("the leaving buttons are hidden from TalkBack at once", 0, first.second)
        assertEquals("the confirmation title is visible", 1, compose.visibleTextCount(grantedTitle))
        assertEquals("the confirmation message is visible", 1, compose.visibleTextCount(grantedMessage))
        // A hidden outgoing button still exists for a frame; its tap must not call the app.
        compose.runOnIdle { }
        compose.onNodeWithTag(PERMISSION_PRIMARY_TAG, useUnmergedTree = true).performClick()
        compose.weaveFrames(2) { }
        assertEquals("a tap on the leaving Allow is ignored", 0, requests)
        val remaining = compose.weaveFrames(40) {
            compose.onAllNodesWithText("Allow", useUnmergedTree = true).fetchSemanticsNodes().size
        }
        assertEquals("the buttons are gone at the end", 0, remaining.last())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("no action was called", 0, requests)
        compose.assertWeaveA11y()
    }



    @Test
    fun allowDoubleTapCallsOnceUntilStateChangesAndResumeUnlocksADismissedDialog() {
        compose.mainClock.autoAdvance = false
        val owner = TestLifecycleOwner()
        var state by mutableStateOf(WeavePermissionState.NotAsked)
        var requests = 0
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                com.muthukumar.weave.WeaveTheme(TestThemes.default, reduceMotion = true) {
                    WeavePermissionScreen(
                        title = "Stay on top of your bills",
                        message = "Allow reminders for bills like ₹1,240 due Friday.",
                        state = state,
                        onRequest = { requests++ },
                        onOpenSettings = {},
                        onSkip = null,
                    )
                }
            }
        }
        compose.runOnUiThread {
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        compose.weaveFrames(10) { }
        val allow = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG)
        allow.performClick()
        allow.performClick()
        compose.weaveFrames(5) { }
        assertEquals("two quick taps on Allow call onRequest once", 1, requests)
        // The permission dialog stands over the screen, which is paused.
        compose.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE) }
        compose.mainClock.advanceTimeBy(400)
        compose.weaveFrames(5) { }
        allow.performClick()
        compose.weaveFrames(5) { }
        assertEquals("time alone does not unlock Allow while the dialog is open", 1, requests)

        // The permission dialog was dismissed without changing the state: resuming the screen unlocks Allow.
        compose.runOnUiThread { owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
        compose.weaveFrames(3) { }
        allow.performClick()
        compose.weaveFrames(5) { }
        assertEquals("resuming the screen makes Allow usable again", 2, requests)

        compose.runOnIdle { state = WeavePermissionState.Denied }
        compose.weaveFrames(10) { }
        allow.performClick()
        compose.weaveFrames(5) { }
        assertEquals("a state change also unlocks Allow", 3, requests)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun openSettingsDoubleTapCallsOnlyOnOpenSettingsOnceAndUnlocksOnStateChange() {
        compose.mainClock.autoAdvance = false
        var state by mutableStateOf(WeavePermissionState.DeniedForever)
        var requests = 0
        var settings = 0
        compose.setContent {
            com.muthukumar.weave.WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeavePermissionScreen(
                    title = "Stay on top of your bills",
                    message = "Allow reminders for bills like ₹1,240 due Friday.",
                    state = state,
                    onRequest = { requests++ },
                    onOpenSettings = { settings++ },
                    onSkip = null,
                )
            }
        }
        compose.weaveFrames(10) { }
        val open = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG)
        open.performClick()
        open.performClick()
        compose.weaveFrames(5) { }
        assertEquals("two quick taps on Open settings call onOpenSettings once", 1, settings)
        assertEquals("Open settings never calls onRequest", 0, requests)
        compose.runOnIdle { state = WeavePermissionState.Denied }
        compose.weaveFrames(10) { }
        compose.runOnIdle { state = WeavePermissionState.DeniedForever }
        compose.weaveFrames(10) { }
        compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).performClick()
        compose.weaveFrames(5) { }
        assertEquals("a state change unlocks Open settings", 2, settings)
        assertEquals(0, requests)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun onSkipNullRemovesTheButtonAndItsGapWhileSkipDoubleTapCallsOnce() {
        compose.mainClock.autoAdvance = false
        var skipEnabled by mutableStateOf(false)
        var skips = 0
        var density = 1f
        var padding = 0f
        compose.setContent {
            com.muthukumar.weave.WeaveTheme(TestThemes.default, reduceMotion = true) {
                val current = LocalDensity.current
                density = current.density
                padding = with(current) { Weave.space.space4.toPx() }
                WeavePermissionScreen(
                    title = "Stay on top of your bills",
                    message = "Allow reminders for bills like ₹1,240 due Friday.",
                    state = WeavePermissionState.NotAsked,
                    onRequest = {},
                    onOpenSettings = {},
                    onSkip = if (skipEnabled) ({ skips++ }) else null,
                    modifier = Modifier.testTag("permission-screen"),
                )
            }
        }
        compose.weaveFrames(10) { }
        assertTrue(density > 0f)
        assertEquals("no Skip with onSkip = null", 0, compose.onAllNodesWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNodes().size)
        val screen = compose.onNodeWithTag("permission-screen").fetchSemanticsNode().boundsInRoot
        val primaryAlone = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("no gap below the only button", padding, screen.bottom - primaryAlone.bottom, 1f)

        compose.runOnIdle { skipEnabled = true }
        compose.weaveFrames(10) { }
        compose.onNodeWithTag(PERMISSION_SKIP_TAG).assertExists()
        val primaryWithSkip = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("Skip sits below the primary", compose.onNodeWithTag(PERMISSION_SKIP_TAG)
            .fetchSemanticsNode().boundsInRoot.top >= primaryWithSkip.bottom - 0.5f)
        val skip = compose.onNodeWithTag(PERMISSION_SKIP_TAG)
        skip.performClick()
        skip.performClick()
        compose.weaveFrames(5) { }
        assertEquals("two quick taps on Not now call onSkip once", 1, skips)
        compose.mainClock.advanceTimeBy(400)
        compose.weaveFrames(5) { }
        skip.performClick()
        compose.weaveFrames(5) { }
        assertEquals("Not now works again after the double-tap time", 2, skips)

        compose.runOnIdle { skipEnabled = false }
        compose.weaveFrames(30) { }
        assertEquals("Skip leaves with onSkip = null", 0, compose.onAllNodesWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNodes().size)
        val primaryAfter = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the primary returns to its place", primaryAlone.top, primaryAfter.top, 0.5f)
        assertEquals("and its bottom has no gap", primaryAlone.bottom, primaryAfter.bottom, 0.5f)
        assertEquals("no gap below the button", padding, screen.bottom - primaryAfter.bottom, 1f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }



    @Test
    fun insetsKeepContentAndButtonsClearOfBarsCutoutAndKeyboard() {
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
                state = WeavePermissionState.NotAsked,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
                bullets = listOf(
                    WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                    WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
                ),
                modifier = Modifier.testTag("permission-screen"),
            )
        }
        compose.waitForIdle()
        fun px(value: Int) = (value * density).toInt()
        val navigationBars = WindowInsets.Type.navigationBars()
        val systemBars = WindowInsets.Type.systemBars()
        val cutout = WindowInsets.Type.displayCutout()
        val ime = WindowInsets.Type.ime()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(systemBars, Insets.of(0, px(24), 0, px(24))).setVisible(systemBars, true)
                .setInsets(cutout, Insets.of(px(36), 0, 0, 0)).setVisible(cutout, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("permission-screen").fetchSemanticsNode().boundsInRoot
        val title = compose.onAllNodesWithText("Stay on top of your bills", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.hiddenFromA11y() }.boundsInRoot
        val primary = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val skip = compose.onNodeWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        val status = px(24).toFloat()
        val cutoutPx = px(36).toFloat()
        assertTrue("the title clears the status bar: ${title.top}", title.top >= screen.top + status - 0.5f)
        assertTrue("the title clears the cutout: ${title.left}", title.left >= screen.left + cutoutPx - 0.5f)
        assertTrue("the primary clears the cutout: ${primary.left}", primary.left >= screen.left + cutoutPx - 0.5f)
        assertTrue("the primary clears the navigation bar: ${primary.bottom}", primary.bottom <= screen.bottom - status + 0.5f)
        assertTrue("Skip clears the navigation bar: ${skip.bottom}", skip.bottom <= screen.bottom - status + 0.5f)
        assertTrue("Skip clears the cutout: ${skip.left}", skip.left >= screen.left + cutoutPx - 0.5f)

        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(navigationBars, Insets.of(0, 0, 0, px(24))).setVisible(navigationBars, true)
                .setInsets(ime, Insets.of(0, 0, 0, px(280))).setVisible(ime, true)
                .build(),
        )
        val primaryAboveIme = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val skipAboveIme = compose.onNodeWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Skip stays above the keyboard: ${skipAboveIme.bottom}",
            skipAboveIme.bottom <= screen.bottom - px(280) + 0.5f,
        )
        assertTrue("the primary stays above the keyboard", primaryAboveIme.bottom <= screen.bottom - px(280) + 0.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun tallContentScrollsWhileButtonsStayPutInLandscapeWithSideCutout() {
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.PhoneLandscape, reduceMotion = true) {
            density = LocalDensity.current.density
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday, plus EMIs, rent and electricity.",
                state = WeavePermissionState.NotAsked,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
                bullets = (1..8).map { index ->
                    WeaveBullet(
                        if (index % 2 == 0) Weave.icons.receipt else Weave.icons.bell,
                        "Reminder line $index for your monthly household bills and due dates",
                    )
                },
                modifier = Modifier.testTag("permission-screen"),
            )
        }
        compose.waitForIdle()
        fun px(value: Int) = (value * density).toInt()
        val cutout = WindowInsets.Type.displayCutout()
        val navigationBars = WindowInsets.Type.navigationBars()
        dispatchInsets(
            WindowInsets.Builder()
                .setInsets(cutout, Insets.of(px(64), 0, 0, 0)).setVisible(cutout, true)
                .setInsets(navigationBars, Insets.of(0, 0, 0, px(24))).setVisible(navigationBars, true)
                .build(),
        )
        val screen = compose.onNodeWithTag("permission-screen").fetchSemanticsNode().boundsInRoot
        val primaryBefore = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val skipBefore = compose.onNodeWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue("buttons clear the cutout: ${primaryBefore.left}", primaryBefore.left >= screen.left + px(64) - 0.5f)
        assertTrue("buttons clear the navigation bar", skipBefore.bottom <= screen.bottom - px(24) + 0.5f)
        val title = compose.onAllNodesWithText("Stay on top of your bills", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.hiddenFromA11y() }.boundsInRoot
        assertTrue("the scrolling body clears the cutout", title.left >= screen.left + px(64) - 0.5f)

        compose.onNodeWithTag("weave-permission-scroll").performTouchInput { swipeUp() }
        compose.onNodeWithTag("weave-permission-scroll").performTouchInput { swipeUp() }
        compose.waitForIdle()
        val last = compose.onAllNodesWithText("Reminder line 8 for your monthly household bills and due dates", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.hiddenFromA11y() }.boundsInRoot
        assertTrue(
            "the last bullet can be scrolled into view above the buttons: ${last.bottom} / ${primaryBefore.top}",
            last.top >= screen.top && last.bottom <= primaryBefore.top + 0.5f,
        )
        val primaryAfter = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val skipAfter = compose.onNodeWithTag(PERMISSION_SKIP_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the primary stays put while the content scrolls", primaryBefore.top, primaryAfter.top, 0.5f)
        assertEquals("Skip stays put while the content scrolls", skipBefore.top, skipAfter.top, 0.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun wideWindowsCapAndCentreTheBodyAndButtons() {
        var maxContent = 0f
        var density = 1f
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            density = LocalDensity.current.density
            maxContent = Weave.size.contentMaxWidth.value
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
                state = WeavePermissionState.NotAsked,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
                modifier = Modifier.testTag("permission-screen"),
            )
        }
        compose.waitForIdle()
        val screen = compose.onNodeWithTag("permission-screen").fetchSemanticsNode().boundsInRoot
        val primary = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        val scroll = compose.onNodeWithTag("weave-permission-scroll").fetchSemanticsNode().boundsInRoot
        val screenWidthDp = screen.width / density
        val primaryWidthDp = primary.width / density
        val scrollWidthDp = scroll.width / density
        assertTrue("the window is wide: $screenWidthDp dp", screenWidthDp > 1000f)
        assertTrue("the button stays inside the reading width: $primaryWidthDp", primaryWidthDp <= maxContent + 1f)
        assertTrue("the body stays inside the reading width: $scrollWidthDp", scrollWidthDp <= maxContent + 1f)
        assertEquals("the button is centred in the window", screen.center.x, primary.center.x, 3f)
        assertEquals("the body is centred in the window", screen.center.x, scroll.center.x, 3f)
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsTheBulletRowAndKeepsButtonsCentred() {
        var rtl by mutableStateOf(false)
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeavePermissionScreen(
                    title = "Stay on top of your bills",
                    message = "Allow reminders for bills like ₹1,240 due Friday.",
                    state = WeavePermissionState.NotAsked,
                    onRequest = {},
                    onOpenSettings = {},
                    onSkip = {},
                    bullets = listOf(WeaveBullet(Weave.icons.bell, "Due-date reminders")),
                    modifier = Modifier.testTag("permission-screen"),
                )
            }
        }
        compose.waitForIdle()
        val ltrText = compose.onAllNodesWithText("Due-date reminders", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.hiddenFromA11y() }.boundsInRoot
        val primaryLtr = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { rtl = true }
        compose.waitForIdle()
        val rtlText = compose.onAllNodesWithText("Due-date reminders", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.hiddenFromA11y() }.boundsInRoot
        val primaryRtl = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "the bullet text moves to the icon's other side in RTL: ${ltrText.left} -> ${rtlText.left}",
            ltrText.left > rtlText.left + 10f * density,
        )
        assertTrue("the bullet text ends further left in RTL", rtlText.right < ltrText.right - 10f * density)
        assertEquals("the full-width button is unchanged in RTL", primaryLtr.center.x, primaryRtl.center.x, 0.5f)
        assertEquals(primaryLtr.width, primaryRtl.width, 0.5f)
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
                    WeavePermissionScreen(
                        title = "அறிவிப்புகளை அனுமதிக்கவும்",
                        message = "உங்கள் குடும்ப பட்ஜெட்டை நினைவூட்ட ₹1,240 நிலுவை கட்டணங்களை அனுமதிக்கவும். बिल की याद दिलाने के लिए।",
                        state = WeavePermissionState.NotAsked,
                        onRequest = {},
                        onOpenSettings = {},
                        onSkip = {},
                        bullets = listOf(
                            WeaveBullet(Weave.icons.bell, "बिल की याद दिलाने वाले संदेश"),
                            WeaveBullet(Weave.icons.receipt, "பணம் செலுத்தியதை உறுதிப்படுத்தவும்"),
                            WeaveBullet(Weave.icons.wallet, "இந்த மாதம் ₹18,500 மீதம் உள்ளது"),
                        ),
                    )
                }
            }
        }
        compose.waitForIdle()
        assertTrue(density > 0f)
        assertEquals(1, compose.visibleTextCount("அறிவிப்புகளை அனுமதிக்கவும்"))
        assertTrue(
            "Tamil, Hindi and rupee copy is present",
            compose.onAllNodesWithText("₹1,240", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("बिल की याद दिलाने वाले संदेश", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(),
        )
        val titleBefore = compose.onAllNodesWithText("அறிவிப்புகளை அனுமதிக்கவும்", useUnmergedTree = true)
            .fetchSemanticsNodes().first().boundsInRoot.top
        val primaryBefore = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("weave-permission-scroll").performTouchInput { swipeUp() }
        compose.waitForIdle()
        val titleAfter = compose.onAllNodesWithText("அறிவிப்புகளை அனுமதிக்கவும்", useUnmergedTree = true)
            .fetchSemanticsNodes().first().boundsInRoot.top
        assertTrue("the tall body scrolls up: $titleBefore -> $titleAfter", titleAfter < titleBefore - 1f)
        val primaryAfter = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG).fetchSemanticsNode().boundsInRoot
        assertEquals("the buttons stay in place while the body scrolls", primaryBefore.top, primaryAfter.top, 0.5f)
        compose.assertWeaveA11y()
    }

    @Test
    fun focusTestShowsKeyboardModeAndMarksTheNodeFocused() {
        var inputMode = InputMode.Touch
        compose.setWeaveContent(reduceMotion = true) {
            val manager = LocalInputModeManager.current
            inputMode = manager.inputMode
            LaunchedEffect(manager) { manager.requestInputMode(InputMode.Keyboard) }
            WeavePermissionScreen(
                title = "Stay on top of your bills",
                message = "Allow reminders for bills like ₹1,240 due Friday.",
                state = WeavePermissionState.NotAsked,
                onRequest = {},
                onOpenSettings = {},
                onSkip = {},
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(PERMISSION_PRIMARY_TAG, useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertEquals("keyboard input mode", InputMode.Keyboard, inputMode)
        val focused = compose.onNodeWithTag(PERMISSION_PRIMARY_TAG, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Focused)
        assertEquals("the primary button is focused", true, focused)
        compose.onNodeWithTag(PERMISSION_PRIMARY_TAG, useUnmergedTree = true).assertIsFocused()
        compose.assertWeaveA11y()
    }


    private fun dispatchInsets(insets: WindowInsets) {
        compose.runOnUiThread { compose.activity.window.decorView.dispatchApplyWindowInsets(insets) }
        compose.waitForIdle()
    }

    private fun textOf(node: SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty()

    private val SemanticsMatcherLive = androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

    private fun ComposeContentTestRule.visibleTextCount(text: String): Int =
        onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().count { !it.hiddenFromA11y() }

    private fun ComposeContentTestRule.textVisible(text: String): Boolean =
        onAllNodesWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNodes()
            .any { !it.hiddenFromA11y() && textOf(it).contains(text) }

    @Composable
    private fun PermissionVisual(state: WeavePermissionState) {
        WeavePermissionScreen(
            title = "Stay on top of your bills",
            message = "Allow reminders for bills like ₹1,240.",
            state = state,
            onRequest = {},
            onOpenSettings = {},
            onSkip = {},
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Bill reminders"),
            ),
        )
    }

    @Composable
    private fun NarrowPermissionVisual() {
        WeavePermissionScreen(
            title = "அனுமதி",
            message = "பில் நினைவூட்டல்களுக்கு ₹1,240.",
            state = WeavePermissionState.NotAsked,
            onRequest = {},
            onOpenSettings = {},
            onSkip = {},
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "बिल याद दिलाएँ"),
                WeaveBullet(Weave.icons.wallet, "₹18,500 बचे हैं"),
            ),
        )
    }
}

private fun SemanticsNode.hiddenFromA11y(): Boolean {
    var node: SemanticsNode? = this
    while (node != null) {
        if (!node.layoutInfo.isPlaced) return true
        if (node.boundsInRoot.isEmpty) return true
        val config = node.config
        if (config.getOrNull(SemanticsProperties.HideFromAccessibility) != null ||
            config.getOrNull(SemanticsProperties.InvisibleToUser) != null
        ) return true
        node = node.parent
    }
    return false
}

private fun ComposeContentTestRule.capturePermission(
    prefix: String,
    variants: List<WeaveVariant>,
    content: @Composable () -> Unit,
) {
    var current by mutableStateOf(variants.first())
    setContent {
        WeaveVariantContent(current) {
            key(current) { content() }
        }
    }
    for (variant in variants) {
        current = variant
        waitForIdle()
        onNodeWithTag("weave-snapshot").captureRoboImage(
            "src/test/snapshots/WeavePermissionScreen/$prefix${variant.id}.png",
            roborazziOptions = WeaveRoborazziOptions,
        )
    }
}
