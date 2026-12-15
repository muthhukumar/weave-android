package com.muthukumar.weave.templates

import android.graphics.Insets
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveProbe
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Faults found in the review of W4-05: settings, about and changelog. */
@RunWith(RobolectricTestRunner::class)
class WeaveSettingsFamilyReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val release = WeaveRelease("2.4.0", LocalDate.of(2025, 12, 10), listOf("Offline receipts sync when you reconnect."))

    /** Rows scroll behind the navigation bar, and the list still ends above the keyboard, so a focused field is never under it. */
    private fun listReachesTheBottomButStopsAtTheKeyboard(content: @Composable () -> Unit) {
        compose.setWeaveContent(reduceMotion = true, content = content)
        compose.waitForIdle()
        fun inset(nav: Int, ime: Int) {
            val bars = WindowInsets.Type.navigationBars()
            val keyboard = WindowInsets.Type.ime()
            compose.runOnUiThread {
                compose.activity.window.decorView.dispatchApplyWindowInsets(
                    WindowInsets.Builder()
                        .setInsets(bars, Insets.of(0, 0, 0, nav)).setVisible(bars, true)
                        .setInsets(keyboard, Insets.of(0, 0, 0, ime)).setVisible(keyboard, ime > 0)
                        .build(),
                )
            }
            compose.waitForIdle()
        }
        fun gap() = compose.onNodeWithTag("screen").fetchSemanticsNode().boundsInRoot.bottom -
            compose.onNode(hasScrollToIndexAction()).fetchSemanticsNode().boundsInRoot.bottom
        inset(nav = 48, ime = 0)
        assertEquals("the list runs behind the navigation bar", 0f, gap(), 1f)
        inset(nav = 48, ime = 280)
        assertEquals("the list ends at the keyboard", 280f, gap(), 1.5f)
    }

    @Test
    fun settingsScrollBehindTheNavigationBar() = listReachesTheBottomButStopsAtTheKeyboard {
        WeaveSettingsScreen(Modifier.testTag("screen")) { items(40) { WeaveListRow("Row $it") } }
    }

    @Test
    fun aboutScrollsBehindTheNavigationBar() = listReachesTheBottomButStopsAtTheKeyboard {
        WeaveAboutScreen("Seva", "2.4.0", Modifier.testTag("screen"), licenses = List(40) { WeaveLicense("Licence $it", "MIT") })
    }

    @Test
    fun changelogScrollsBehindTheNavigationBar() = listReachesTheBottomButStopsAtTheKeyboard {
        WeaveChangelogScreen(List(40) { release.copy(version = "2.$it.0") }, Modifier.testTag("screen"))
    }

    /** The gap under the icon belongs to the icon: on its own it would come and go in one frame. */
    @Test
    fun theIconArrivesAndLeavesWithoutAJump() {
        var hasIcon by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveAboutScreen("Seva", "2.4.0", icon = if (hasIcon) ({ Box(Modifier.size(56.dp)) }) else null)
        }
        compose.weaveFrames(2) { }
        fun top() = compose.onNodeWithText("Seva").getBoundsInRoot().top.value
        for (shown in listOf(true, false)) {
            var last = top()
            compose.runOnIdle { hasIcon = shown }
            val firstSteps = compose.weaveFrames(3) { top() }.map { at -> abs(at - last).also { last = at } }
            assertTrue("icon $shown, the first three steps: $firstSteps", firstSteps.all { it < 11f })
            compose.weaveFrames(60) { }
        }
        compose.mainClock.autoAdvance = true
    }

    @Test
    fun bulletsAreNotReadAsTextsOfTheirOwn() {
        compose.setWeaveContent(reduceMotion = true) { WeaveChangelogScreen(listOf(release)) }
        compose.waitForIdle()
        val bullets = compose.weaveProbe().lines().filter { "Android:" in it && "NOT OFFERED" !in it && "text=•" in it }
        assertEquals(emptyList<String>(), bullets)
    }

    /** With an update waiting, "you're on the latest version" would be untrue. */
    @Test
    fun anEmptyChangelogWithAnUpdateDoesNotSayYouAreOnTheLatest() {
        var update by mutableStateOf<(() -> Unit)?>({})
        compose.setWeaveContent(reduceMotion = true) { WeaveChangelogScreen(emptyList(), onUpdate = update) }
        compose.waitForIdle()
        assertTrue(compose.weaveProbe().contains("Update available"))
        assertTrue("claims the latest version", !compose.weaveProbe().contains("latest version"))
        compose.runOnIdle { update = null }
        compose.waitForIdle()
        assertTrue(compose.weaveProbe().contains("latest version"))
    }
}
