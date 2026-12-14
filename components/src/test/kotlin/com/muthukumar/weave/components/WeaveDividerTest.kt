package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveDivider: full width, inset, and the stronger border colour, between text rows. */
@RunWith(RobolectricTestRunner::class)
class WeaveDividerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun variants() = compose.weaveSnapshot("WeaveDivider", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveText("Full width")
            WeaveDivider()
            WeaveText("Inset")
            WeaveDivider(inset = Weave.space.space8)
            WeaveText("Border colour")
            WeaveDivider(color = Weave.colors.border)
        }
    }

    @Test
    fun theLineIsOnePixelAndStartsAtItsInset() {
        compose.setWeaveContent {
            Column {
                WeaveDivider(Modifier.testTag("line"), inset = Weave.space.space4)
            }
        }
        val bounds = compose.onNodeWithTag("line").getBoundsInRoot()
        val density = compose.onNodeWithTag("line").fetchSemanticsNode().layoutInfo.density
        assertEquals("a hairline is one pixel tall", with(density) { 1f.toDp() }, bounds.bottom - bounds.top)
        assertEquals("the line spans the row", 0f, bounds.left.value)
        val image = compose.onNodeWithTag("line").captureToImage().toPixelMap()
        val ground = image[0, 0]
        // The first pixels are the inset, then the line itself.
        assertEquals("the inset is left clear", ground, image[2, 0])
        assertTrue("and the line follows it", image[image.width / 2, 0] != ground)
    }
}
