package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTextField
import com.muthukumar.weave.components.rememberWeaveFormState
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Faults found in the review of the onboarding, launch and permission screens. */
@RunWith(RobolectricTestRunner::class)
class WeaveFirstUseReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private var leftTheFlow = 0

    private fun onboarding() {
        compose.activity.onBackPressedDispatcher.addCallback(
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() { leftTheFlow++ }
            },
        )
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default) {
                WeaveOnboardingFlow(List(3) { WeaveOnboardingStep("Title ${it + 1}") }, onFinish = {})
            }
        }
        compose.mainClock.advanceTimeBy(500)
    }

    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun offered(words: String) = compose.weaveProbe().lines().any { words in it && "NOT OFFERED" !in it }

    @Test
    fun backDuringTheFirstPageTurnReturnsAndDoesNotLeave() {
        onboarding()
        compose.onNodeWithText("Next").performClick()
        compose.weaveFrames(4) { }
        back()
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("Back stayed in the flow", 0, leftTheFlow)
        assertTrue("on the first page again\n" + compose.weaveProbe(), offered("Title 1") && !offered("Title 2"))
    }

    @Test
    fun twoQuickBacksGoBackTwoPages() {
        onboarding()
        repeat(2) { compose.onNodeWithText("Next").performClick(); compose.mainClock.advanceTimeBy(2_000) }
        assertTrue(offered("Title 3"))
        back()
        compose.weaveFrames(3) { }
        back()
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0, leftTheFlow)
        assertTrue(compose.weaveProbe(), offered("Title 1"))
    }

    @Test
    fun androidIsToldThePageAsSoonAsTheFlowHeadsForIt() {
        onboarding()
        assertTrue(compose.weaveProbe(), offered("Page 1 of 3"))
        compose.onNodeWithText("Next").performClick()
        compose.weaveFrames(3) { }
        assertTrue("with the button's new word, not after the slide", offered("Page 2 of 3"))
    }

    @Test
    fun aNewProcessWaitsForReadyAgain() {
        var ready by mutableStateOf(true)
        val tester = StateRestorationTester(compose)
        tester.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveLaunchScreen(ready, brand = { WeaveText("Seva") }, content = { WeaveText("Home") })
            }
        }
        compose.onNodeWithText("Home").assertExists()
        ready = false
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Home").assertExists() // a rotation keeps it
        launchProcess++ // what a new process has
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Home").assertDoesNotExist()
        compose.runOnIdle { ready = true }
        compose.onNodeWithText("Home").assertExists()
    }

    private var permission by mutableStateOf(WeavePermissionState.NotAsked)
    private var requests = 0

    private fun permissionScreen() = compose.setContent {
        WeaveTheme(TestThemes.default) {
            WeavePermissionScreen(
                title = "Bills on time",
                message = if (permission == WeavePermissionState.NotAsked) "We remind you." else "You said no before.",
                state = permission,
                onRequest = { requests++ },
                onOpenSettings = {},
                onSkip = {},
                bullets = listOf(WeaveBullet(Weave.icons.bell, "Reminders")),
            )
        }
    }

    /** Android answers a request without any dialog when the person said no before: the screen never pauses. */
    @Test
    fun allowWorksAgainWhenTheRequestEndedWithoutADialog() {
        compose.mainClock.autoAdvance = false
        permissionScreen()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Allow").performClick()
        compose.mainClock.advanceTimeBy(1_500)
        compose.onNodeWithText("Allow").performClick()
        compose.weaveFrames(3) { }
        assertEquals(2, requests)
    }

    @Test
    fun theLeavingPermissionPageKeepsItsWords() {
        compose.mainClock.autoAdvance = false
        permissionScreen()
        compose.mainClock.advanceTimeBy(500)
        compose.runOnUiThread { permission = WeavePermissionState.Denied }
        compose.weaveFrames(3) { }
        assertEquals(1, compose.onAllNodesWithText("We remind you.", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Config(qualifiers = "w1280dp-h800dp-mdpi")
    @Test
    fun theReasonsStandUnderTheTitleOnATablet() {
        permissionScreen()
        val title = compose.onNodeWithText("Bills on time").fetchSemanticsNode().boundsInRoot
        val reason = compose.onNode(hasText("Reminders"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue("title $title, reason $reason", reason.left > title.left - 40f)
    }

    @Test
    fun savingAFormIsOfferedToAndroid() {
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val form = rememberWeaveFormState()
                WeaveFormScreen(visible = true, title = "Edit", form = form, onSave = {}, onDismiss = {}, saving = true) {
                    WeaveTextField("Chai", {}, label = "Name")
                }
            }
        }
        val line = compose.weaveProbe().lines().filter { "Saving" in it }
        assertTrue(line.joinToString("\n"), line.any { "live" in it && "NOT OFFERED" !in it })
    }

    @Test
    fun theAccessibilityCheckFindsAnAnnouncementWithoutASize() {
        compose.setContent {
            WeaveTheme(TestThemes.default) { Box(Modifier.size(0.dp).testTag("silent").silentAnnouncement()) }
        }
        val error = runCatching { compose.assertWeaveA11y() }.exceptionOrNull()
        assertFalse("assertWeaveA11y found nothing", error == null)
        assertTrue(error!!.message.orEmpty(), "no size" in error.message.orEmpty())
    }
}

private fun Modifier.silentAnnouncement() = clearAndSetSemantics {
    contentDescription = "Saving"
    liveRegion = LiveRegionMode.Polite
}
