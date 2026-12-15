package com.muthukumar.weave.catalog.flows

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.TestThemes
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.catalog.flows.fake.SettingsRoute
import com.muthukumar.weave.catalog.flows.fake.SettingsSafetyState
import com.muthukumar.weave.catalog.flows.fake.SettingsThemeChoice
import com.muthukumar.weave.catalog.flows.fake.settingsLockPin
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.rules.TestName
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F10 Settings and safety: the whole journey by the words on screen, plus its pictures. */
@RunWith(RobolectricTestRunner::class)
class SettingsSafetyFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @get:Rule val testName = TestName()

    /**
     * The catalog module has no Roborazzi plugin yet (a shared-file request in the done report), so a plain
     * test run would capture nothing. A picture test records only while its own pictures are missing; with
     * them present the same properties verify them, pixel for pixel. Delete a picture's file (or its folder)
     * and run its test again to re-record after an intentional look change.
     */
    @Before
    fun roborazziRecordOrCompare() {
        val root = File("src/test/snapshots/SettingsSafetyFlow")
        val goldens: List<File> = when (testName.methodName) {
            "settingsScreenInEveryTheme" -> root.walkTopDown().filter { it.isFile && it.name.contains("_font") && !it.name.contains("_tablet") }.toList()
            "settingsScreenOnATablet" -> root.walkTopDown().filter { it.isFile && it.name.contains("_tablet") }.toList()
            "lockScreenPictures" -> File(root, "lock").walkTopDown().filter { it.isFile }.toList()
            "aboutScreenPictures" -> File(root, "about").walkTopDown().filter { it.isFile }.toList()
            "changelogScreenPictures" -> File(root, "changelog").walkTopDown().filter { it.isFile }.toList()
            else -> return
        }
        val record = goldens.isEmpty()
        System.setProperty("roborazzi.test.record", record.toString())
        System.setProperty("roborazzi.test.compare", (!record).toString())
    }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun themeOption(label: String) =
        compose.onNode(hasText(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))

    private fun digit(d: String) = compose.onNode(hasText(d) and hasClickAction())

    private fun tapPin(pin: String) {
        for (d in pin) {
            digit(d.toString()).performClick()
            compose.waitForIdle()
        }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { SettingsSafetyFlow() }

    @Test
    fun theWholeJourneySearchThemeLockAboutAndChangelog() {
        val state = SettingsSafetyState()
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow(state = state) }
        compose.waitForIdle()
        compose.onNodeWithText("Ananya Iyer").assertExists()
        compose.onNodeWithText("98765 43210").assertExists()
        compose.assertWeaveA11y()

        compose.onNode(hasSetTextAction()).performTextInput("lock")
        compose.waitForIdle()
        compose.onNodeWithText("App lock").assertExists()
        compose.onNodeWithText("Ananya Iyer").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ananya Iyer").assertExists()
        assertEquals("", state.query)

        compose.onNodeWithText("Theme").performClick()
        compose.waitForIdle()
        themeOption("System").assertIsSelected()
        themeOption("Dark").performClick()
        compose.waitForIdle()
        assertEquals(SettingsThemeChoice.Dark, state.themeChoice)
        compose.onNodeWithText("Theme").performClick()
        compose.waitForIdle()
        themeOption("Dark").assertIsSelected()
        themeOption("System").performClick()
        compose.waitForIdle()
        assertEquals(SettingsThemeChoice.System, state.themeChoice)

        compose.onNodeWithText("App lock").assertIsOff()
        compose.onNodeWithText("App lock").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("App lock").assertIsOn()
        compose.onNodeWithText("Lock now").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Locked").assertExists()
        compose.assertWeaveA11y()

        tapPin("1111")
        compose.onNodeWithText("Wrong PIN. Try again.").assertExists()

        pressBack()
        compose.onNodeWithText("Locked").assertExists()
        assertEquals(SettingsRoute.Lock, state.current)

        tapPin(settingsLockPin)
        compose.onNodeWithText("Locked").assertDoesNotExist()
        compose.onNodeWithText("App lock").assertIsOn()
        compose.assertWeaveA11y()

        scrollTo("About Saanvi")
        compose.onNodeWithText("About Saanvi").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Saanvi").assertExists()
        scrollTo("Kotlin")
        compose.onNodeWithText("Kotlin").assertExists()
        compose.assertWeaveA11y()

        scrollTo("What's new")
        compose.onNodeWithText("What's new").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2.4.0").assertExists()
        compose.onNode(hasText("Notes sync when you reconnect", substring = true)).assertExists()
        compose.assertWeaveA11y()

        pressBack()
        compose.waitForIdle()
        // The about list kept its scroll place, so its licences are found by scrolling, as a person would.
        scrollTo("Kotlin")
        compose.onNodeWithText("Kotlin").assertExists()
        pressBack()
        compose.waitForIdle()
        scrollTo("Ananya Iyer")
        compose.onNodeWithText("Ananya Iyer").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickTapsOnLockNowLockOnce() {
        val state = SettingsSafetyState()
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow(state = state) }
        compose.waitForIdle()
        compose.onNodeWithText("App lock").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Lock now").performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("one lock screen, not two", 1, state.stack.count { it == SettingsRoute.Lock })
        compose.onNodeWithText("Locked").assertExists()
        // The second tap itself lands on the keypad once the lock is up; a second activation reaching the
        // handler any other way (a queued tap, a keyboard repeat) must still lock only once.
        state.lockNow()
        assertEquals("one lock screen, not two", 1, state.stack.count { it == SettingsRoute.Lock })
    }

    @Test
    fun backOnTheLockScreenAndAtTheRoot() {
        var exits = 0
        val state = SettingsSafetyState()
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow(state = state, onExit = { exits++ }) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, exits)

        state.setAppLock(true)
        state.lockNow()
        compose.waitForIdle()
        compose.onNodeWithText("Locked").assertExists()
        pressBack()
        pressBack()
        compose.onNodeWithText("Locked").assertExists()
        assertEquals(SettingsRoute.Lock, state.current)
        state.lockNow()
        assertEquals(1, state.stack.count { it == SettingsRoute.Lock })
    }

    @Test
    fun searchShowsItsEmptyStateAndBackClearsItFirst() {
        var exits = 0
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow(onExit = { exits++ }) }
        compose.waitForIdle()
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("zzz")
        compose.waitForIdle()
        compose.onNodeWithText("No settings match").assertExists()
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals("Back cleared the search, not the flow", 0, exits)
        compose.onNodeWithText("Ananya Iyer").assertExists()
        field.performTextClearance()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, exits)
    }

    @Test
    fun rotationKeepsTheSearchTheSwitchAndTheOpenScreen() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { WeaveTheme(TestThemes.default) { SettingsSafetyFlow() } }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("lock")
        compose.waitForIdle()
        compose.onNodeWithText("App lock").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("App lock").assertIsOn()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("App lock").assertIsOn()
        compose.onNodeWithText("Ananya Iyer").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextClearance()
        compose.waitForIdle()
        scrollTo("About Saanvi")
        compose.onNodeWithText("About Saanvi").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Saanvi").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Saanvi").assertExists()
    }

    @Test
    fun settingsScreenInEveryTheme() = compose.weaveSnapshot(
        "SettingsSafetyFlow",
        weaveVariants(TestThemes.all),
    ) { SettingsSafetyFlow() }

    @Test
    fun settingsScreenOnATablet() = compose.weaveSnapshot(
        "SettingsSafetyFlow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) { SettingsSafetyFlow() }

    @Test
    fun lockScreenPictures() = compose.weaveSnapshot(
        "SettingsSafetyFlow/lock",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { SettingsAtLock() }

    @Test
    fun aboutScreenPictures() = compose.weaveSnapshot(
        "SettingsSafetyFlow/about",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { SettingsAtAbout() }

    @Test
    fun changelogScreenPictures() = compose.weaveSnapshot(
        "SettingsSafetyFlow/changelog",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { SettingsAtChangelog() }
}

/** The flow opened straight on its lock screen, for its picture. */
@Composable
private fun SettingsAtLock() {
    val state = remember { SettingsSafetyState().apply { setAppLock(true); lockNow() } }
    SettingsSafetyFlow(state = state)
}

/** The flow opened straight on its about screen, for its picture. */
@Composable
private fun SettingsAtAbout() {
    val state = remember { SettingsSafetyState().apply { openAbout() } }
    SettingsSafetyFlow(state = state)
}

/** The flow opened straight on its changelog screen, for its picture. */
@Composable
private fun SettingsAtChangelog() {
    val state = remember { SettingsSafetyState().apply { openAbout(); openChangelog() } }
    SettingsSafetyFlow(state = state)
}
