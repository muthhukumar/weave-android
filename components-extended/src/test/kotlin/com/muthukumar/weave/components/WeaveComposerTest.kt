package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The composer's three faces, in every theme, and its growth and stable action slot. */
@RunWith(RobolectricTestRunner::class)
class WeaveComposerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun composer() = compose.weaveSnapshot("WeaveComposer", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveComposer("", {}, {}, onVoice = {}, onAdd = {})
            WeaveComposer("Summarise this", {}, {}, onAdd = {}, contextLabel = "design.pdf")
            WeaveComposer("", {}, {}, busy = true)
        }
    }

    @Test
    fun theFieldGrowsLineByLineOnGentleAndThenStaysAtItsLimit() {
        var text by mutableStateOf("")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize()) {
                    WeaveComposer(text, { text = it }, {}, Modifier.width(320.dp).testTag("composer"))
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.advanceTimeByFrame()
        fun height() = compose.onNodeWithTag("composer", useUnmergedTree = true).fetchSemanticsNode().size.height
        val one = height()
        text = "First line\nsecond line"
        Snapshot.sendApplyNotifications()
        val growing = mutableListOf<Int>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            growing += height()
        }
        val twoLines = height()
        assertTrue("a second line makes the composer taller (" + one + " -> " + twoLines + ")", twoLines > one + 4)
        assertTrue("the growth is animated over several frames, not a jump: " + growing.distinct(), growing.distinct().size >= 4)

        text = "Six lines\nstill six\nand more\nand more\nand more\nand more"
        Snapshot.sendApplyNotifications()
        repeat(50) { compose.mainClock.advanceTimeByFrame() }
        val six = height()
        assertTrue("six lines are taller than two (" + twoLines + " -> " + six + ")", six > twoLines)
        text = "Ten lines\nline two\nline three\nline four\nline five\nline six\nline seven\nline eight\nline nine\nline ten"
        Snapshot.sendApplyNotifications()
        repeat(50) { compose.mainClock.advanceTimeByFrame() }
        val ten = height()
        assertEquals("past the six-line limit the field scrolls instead of growing", six, ten)
        assertTrue("it stops near six lines tall, not ten", ten < one + 150)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun voiceSendAndStopSwapInOneFixedPlace() {
        var text by mutableStateOf("")
        var busy by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.fillMaxSize()) {
                    WeaveComposer(text, { text = it }, {}, Modifier.fillMaxWidth().testTag("composer"), busy = busy, onVoice = {})
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.advanceTimeByFrame()
        val voice = compose.onNodeWithContentDescription("Voice", useUnmergedTree = true).getBoundsInRoot()
        val actionBefore = compose.onNodeWithTag(COMPOSER_ACTION_TAG, useUnmergedTree = true).getBoundsInRoot()
        text = "Hello"
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val send = compose.onNodeWithContentDescription("Send", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the send icon takes the voice icon's exact place", voice, send)
        busy = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val stop = compose.onNodeWithContentDescription("Stop", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the stop icon takes the same exact place", voice, stop)
        val actionAfter = compose.onNodeWithTag(COMPOSER_ACTION_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the action target never changes size", actionBefore, actionAfter)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun anEmptyMessageMutesSendWithoutChangingItsSize() {
        var text by mutableStateOf("")
        var sent = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.fillMaxSize()) {
                    WeaveComposer(text, { text = it }, { sent++ }, Modifier.fillMaxWidth().testTag("composer"))
                }
            }
        }
        compose.waitForIdle()
        val action = compose.onNodeWithTag(COMPOSER_ACTION_TAG, useUnmergedTree = true)
        val empty = action.getBoundsInRoot()
        val config = action.fetchSemanticsNode().config
        assertTrue("empty send is disabled", config.getOrNull(SemanticsProperties.Disabled) != null)
        action.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a muted send does nothing", 0, sent)
        text = "Hi"
        compose.waitForIdle()
        val filled = action.getBoundsInRoot()
        assertEquals("enabling send changes nothing about its size or place", empty, filled)
        assertFalse("with text the button is enabled", action.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Disabled) != null)
        action.performClick()
        compose.waitForIdle()
        assertEquals(1, sent)
        compose.assertWeaveA11y()
    }
}
