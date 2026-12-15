package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.setWeaveContent
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A screen that gives a field the focus as it opens, from an effect that stands above the field: the field must show
 * its ring. An interaction source tells nobody who starts listening a moment later, so it can't be the only witness.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveFieldFocusAtStartTest {
    @get:Rule val compose = createComposeRule()

    private fun showsItsRing(field: @Composable (Modifier) -> Unit) {
        var ring = 0f to 0f
        compose.setWeaveContent(reduceMotion = true) {
            val first = remember { FocusRequester() }
            LaunchedEffect(first) { first.requestFocus() }
            ring = Weave.colors.focusRing.let { it.red to it.blue }
            Column(Modifier.testTag("box")) { field(Modifier.focusRequester(first)) }
        }
        compose.waitForIdle()
        val p = compose.onNodeWithTag("box").captureToImage().toPixelMap()
        val found = (0 until p.height).any { y ->
            val c = p[p.width / 2, y]
            kotlin.math.abs(c.red - ring.first) < 0.02f && kotlin.math.abs(c.blue - ring.second) < 0.02f
        }
        assertTrue("no focus ring is drawn", found)
    }

    @Test fun textField() = showsItsRing { WeaveTextField("", {}, it) }

    @Test fun passwordField() = showsItsRing { WeavePasswordField("", {}, it) }

    @Test fun searchField() = showsItsRing { WeaveSearchField("", {}, it) }
}
