package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertArrayEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The checkbox's press feedback, measured on the laid-out box. */
@RunWith(RobolectricTestRunner::class)
class WeaveCheckboxTest {
    @get:Rule val compose = createComposeRule()

    /** Checkbox: the box filling is the feedback. While a finger rests on it nothing around it lights up. */
    @Test
    fun checkboxNeverRipples() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) { WeaveCheckbox(false, {}, label = "Also delete backups") }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        val page = compose.onNodeWithTag("page")
        fun pixels() = page.captureToImage().toPixelMap().buffer.copyOf()
        val rest = pixels()
        page.performTouchInput { down(center) }
        repeat(12) {
            compose.mainClock.advanceTimeBy(32)
            assertArrayEquals("a press draws nothing (${it * 32} ms)", rest, pixels())
        }
        page.performTouchInput { up() }
    }
}
