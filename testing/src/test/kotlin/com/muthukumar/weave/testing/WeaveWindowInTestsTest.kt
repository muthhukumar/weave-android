package com.muthukumar.weave.testing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveHeightClass
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.WeaveWindow
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The test helpers report the window they force: a tablet test sees the window a tablet app sees, in `Weave.window`
 * and in the metrics a screenshot is taken at — and phone screenshots still render in the test's own window.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveWindowInTestsTest {
    @get:Rule val compose = createComposeRule()

    private val theme = NorthstarTheme.definition

    private fun assertTablet(window: WeaveWindow) {
        assertEquals(WeaveWidthClass.Expanded, window.width)
        assertEquals(1280f, window.widthDp.value, 0.01f)
        assertEquals(800f, window.heightDp.value, 0.01f)
        assertEquals(WeaveHeightClass.Medium, window.height)
    }

    @Test
    fun aTabletWindowSetOnTheContentIsTheWindowTheContentSees() {
        var seen: WeaveWindow? = null
        compose.setWeaveContent(theme, window = WeaveTestWidth.Tablet) {
            val window = Weave.window
            SideEffect { seen = window }
        }
        compose.waitForIdle()
        assertTablet(seen ?: error("the content never read Weave.window"))
    }

    @Test
    fun aPhoneWindowSetOnTheContentIsStillNarrow() {
        var seen: WeaveWindow? = null
        compose.setWeaveContent(theme, window = WeaveTestWidth.Phone) {
            val window = Weave.window
            SideEffect { seen = window }
        }
        compose.waitForIdle()
        val window = seen ?: error("the content never read Weave.window")

        assertEquals(WeaveWidthClass.Compact, window.width)
        // The harness rounds the forced size to whole pixels, so the dp can be a fraction off at a fractional density.
        assertEquals(411f, window.widthDp.value, 0.5f)
        assertEquals(891f, window.heightDp.value, 0.5f)
    }

    @Test
    fun aTabletSnapshotCellIsATabletWindowInRealPixels() {
        val variant = weaveVariants(
            listOf(theme),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.Tablet),
        ).first()
        var seen: WeaveWindow? = null
        val image = compose.cellImages(listOf(variant)) {
            val window = Weave.window
            SideEffect { seen = window }
            Box(Modifier.fillMaxSize())
        }.first().second
        // The image really is a tablet: 1280 × 800 pixels at mdpi.
        assertEquals(1280, image.width)
        assertEquals(800, image.height)
        assertTablet(seen ?: error("the cell never read Weave.window"))
    }

    @Test
    fun aPhoneSnapshotCellReportsTheTestWindowItIsDrawnIn() {
        // Phone cells keep drawing in the test's own 360 × 640 dp window, so every phone screenshot stays identical.
        val variant = weaveVariants(
            listOf(theme),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.Phone),
        ).first()
        var seen: WeaveWindow? = null
        compose.cellImages(listOf(variant)) {
            val window = Weave.window
            SideEffect { seen = window }
            Box(Modifier.fillMaxSize())
        }
        compose.waitForIdle()
        val window = seen ?: error("the cell never read Weave.window")
        assertEquals(WeaveWidthClass.Compact, window.width)
        assertEquals(360f, window.widthDp.value, 0.01f)
        assertEquals(640f, window.heightDp.value, 0.01f)
    }
}
