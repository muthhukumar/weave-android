package com.muthukumar.weave.testing

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The probe shows place, text layout and Android's view of a screen; frames are read one by one. */
@RunWith(RobolectricTestRunner::class)
class WeaveProbeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun showsWordsCutsTapsAndWhatAndroidSays() {
        compose.setContent {
            Column {
                Box(Modifier.testTag("pay").clickable {}) { BasicText("Pay") }
                BasicText("A sentence that can't fit in so little room", Modifier.width(60.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val seen = compose.weaveProbe()
        assertTrue(seen, Regex("""tag=pay taps {2}\[x 0\.\..*Android:.*clickable""").containsMatchIn(seen))
        assertTrue(seen, "\"Pay\" 1 line  [" in seen)
        assertTrue(seen, "room\" 1 line, CUT" in seen)
    }

    @Test
    fun readsEachFrameAfterAChange() {
        var open by mutableStateOf(false)
        assertThrows(IllegalArgumentException::class.java) { compose.weaveFrames(1) {} }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val height by animateDpAsState(if (open) 80.dp else 8.dp, label = "height")
            Box(Modifier.testTag("box").width(8.dp).height(height))
        }
        open = true
        val heights = compose.weaveFrames(40) { onNodeWithTag("box").fetchSemanticsNode().size.height }
        assertTrue("$heights", heights.distinct().size > 4 && heights.last() > heights.first())
    }
}
