package com.muthukumar.weave.templates

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveFrames
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Faults found in the review of the status screen. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusScreenReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun thePageStandsInTheMiddleFromTheFirstFrame() {
        compose.mainClock.autoAdvance = false
        val places = mutableListOf<Float>()
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveStatusScreen(
                    WeaveStatusKind.QuotaReached,
                    usage = { Box(Modifier.fillMaxWidth().height(40.dp).onGloballyPositioned { places += it.positionInRoot().y }) },
                )
            }
        }
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("placed at all", places.isNotEmpty())
        assertEquals("the page never jumps: $places", 1, places.distinct().size)
    }

    /** While a phone sleeps the clock on the wall goes on, but a running `delay` stands still. */
    @Test
    fun afterASleepTheButtonIsReadyAsSoonAsTheTimeIsOver() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                WeaveStatusScreen(WeaveStatusKind.RateLimited, onPrimary = {}, retryAt = Instant.now().plusMillis(5_000))
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Try again").assertIsNotEnabled()
        Thread.sleep(5_100)
        compose.mainClock.advanceTimeBy(1_500)
        compose.onNodeWithText("Try again").assertIsEnabled()
    }

    @Test
    fun aPageThatLeavesKeepsItsUsageAndItsWaitingButton() {
        var kind by mutableStateOf(WeaveStatusKind.QuotaReached)
        val until = Instant.now().plusSeconds(600)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TestThemes.default) {
                val quota = kind == WeaveStatusKind.QuotaReached
                WeaveStatusScreen(
                    kind,
                    onPrimary = {},
                    retryAt = until.takeIf { quota },
                    usage = if (quota) ({ Box(Modifier.fillMaxWidth().height(40.dp).testTag("usage")) }) else null,
                )
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.runOnUiThread { kind = WeaveStatusKind.Success }
        val heights = compose.weaveFrames(3) { compose.onNodeWithTag("usage", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height }
        assertEquals("the usage keeps its size while the page fades: $heights", 1, heights.distinct().size)
        compose.onNodeWithText("See plans", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("See plans").assertIsNotEnabled()
    }
}
