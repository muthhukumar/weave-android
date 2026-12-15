package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** What the review of the search bar looked for: quick turns, a new query, long content. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WeaveSearchBarReviewTest {
    @get:Rule val compose = createComposeRule()

    private var expanded by mutableStateOf(false)
    private var query by mutableStateOf("chai")

    private class Keyboard : SoftwareKeyboardController {
        val calls = mutableListOf<String>()
        override fun show() { calls += "show" }
        override fun hide() { calls += "hide" }
    }

    private fun show(reduceMotion: Boolean, keyboard: Keyboard = Keyboard(), down: Int = 0) = compose.setContent {
        NorthstarTheme(reduceMotion = reduceMotion) {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                Box(Modifier.offset(y = down.dp)) {
                    WeaveSearchBar(query, { query = it }, expanded, { expanded = it }, {}) {
                        WeaveSurface(Modifier.fillMaxWidth().height(3_000.dp), ground = Color.Red) {}
                    }
                }
            }
        }
    }

    private fun set(open: Boolean) {
        compose.runOnUiThread { expanded = open }
        Snapshot.sendApplyNotifications()
    }

    /** The layer is a window of its own: it only goes on when Android gets its turn after a frame. */
    private fun frames(count: Int) = repeat(count) {
        compose.weaveFrames(1) { }
        compose.waitForIdle()
    }

    private fun closedAfterOpeningFor(frames: Int, reduceMotion: Boolean): Boolean {
        set(true)
        frames(frames)
        set(false)
        frames(120)
        return compose.onAllNodesWithTag(SEARCH_LAYER_TAG, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    }

    @Test
    fun aLayerClosedAtOnceIsReallyGone() {
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false)
        frames(5)
        val stuck = (0..8).filterNot { closedAfterOpeningFor(it, false) }
        assertEquals("still there after being open for so many frames", emptyList<Int>(), stuck)
    }

    @Test
    fun aLayerClosedAtOnceIsReallyGoneWithReduceMotion() {
        compose.mainClock.autoAdvance = false
        show(reduceMotion = true)
        frames(5)
        val stuck = (0..8).filterNot { closedAfterOpeningFor(it, true) }
        assertEquals("still there after being open for so many frames", emptyList<Int>(), stuck)
    }

    @Test
    fun theResultsOfANewQueryStartAtTheTop() {
        show(reduceMotion = true)
        set(true)
        compose.waitForIdle()
        compose.onNodeWithTag(SEARCH_CONTENT_TAG, useUnmergedTree = true).performTouchInput { swipeUp() }
        compose.waitForIdle()
        fun at() = compose.onNodeWithTag(SEARCH_CONTENT_TAG, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue("scrolled", at() > 0f)
        compose.runOnUiThread { query = "chai with" }
        compose.waitForIdle()
        assertEquals(0f, at())
    }

    @Test
    fun openingAgainHalfwayThroughClosingBringsTheKeyboardBack() {
        val keyboard = Keyboard()
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false, keyboard)
        frames(5)
        set(true)
        frames(90)
        assertEquals("show", keyboard.calls.last())
        set(false)
        frames(6)
        assertEquals("hide", keyboard.calls.last())
        set(true)
        frames(90)
        assertEquals("show", keyboard.calls.last())
    }

    /** The content is red and taller than the screen: no red may show below the ground while it still grows. */
    @Test
    fun theContentStaysInsideTheGrowingGround() {
        compose.mainClock.autoAdvance = false
        show(reduceMotion = false)
        frames(5)
        set(true)
        val outside = List(60) {
            frames(1)
            runCatching {
                val picture = compose.onNode(isDialog()).captureToImage().asAndroidBitmap()
                val x = picture.width / 2
                fun red(y: Int) = picture.getPixel(x, y).let { android.graphics.Color.red(it) > android.graphics.Color.green(it) + 40 }
                // The last row is red although the ground hasn't come down to the one at the very edge of the corner.
                val corner = picture.getPixel(1, picture.height - 2)
                val grey = android.graphics.Color.red(corner) < 235
                grey && red(picture.height - 2)
            }.getOrDefault(false)
        }
        assertEquals("frames with content outside the ground", 0, outside.count { it })
    }
}
