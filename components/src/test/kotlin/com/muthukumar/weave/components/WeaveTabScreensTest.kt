package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Tab screens switch in place, over an opaque page. */
@RunWith(RobolectricTestRunner::class)
class WeaveTabScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tabScreens() = compose.weaveSnapshot("WeaveTabScreens", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Box(Modifier.height(Weave.space.space18 * 2)) {
            WeaveTabScreens("Inbox") { WeaveText(it, Modifier) }
        }
    }
    @Test
    fun tabSwitchNeverShowsTheEmptyPage() {
        // Two solid tabs, red and blue. Every frame of the switch the middle is red, blue or a blend of the
        // two (r + b ≈ 1); a dip through the empty page would show the theme's background instead.
        var tab by mutableStateOf("Red")
        compose.setContent {
            NorthstarTheme {
                Box(Modifier.height(Weave.space.space18).testTag("tabs")) {
                    WeaveTabScreens(tab) { t -> Box(Modifier.fillMaxSize().background(if (t == "Red") Color.Red else Color.Blue)) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        tab = "Blue"
        Snapshot.sendApplyNotifications()
        repeat(30) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val image = compose.onNodeWithTag("tabs").captureToImage().toPixelMap()
            val px = image[image.width / 2, image.height / 2]
            assertTrue("frame $frame shows $px", abs(px.red + px.blue - 1f) < 0.1f && px.green < 0.1f)
        }
    }
}
