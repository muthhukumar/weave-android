package com.muthukumar.weave.testing

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The tablet width renders a real 1280 × 800 image. The test class runs in a tablet window (`w1280dp-h800dp-mdpi`),
 * so no density is scaled to fit, and the image is written to a temporary folder instead of the snapshot tree.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h800dp-mdpi")
class WeaveTestWidthTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun aTabletVariantIsA1280By800Image() {
        val variant = weaveVariants(listOf(NorthstarTheme.definition), fontScales = listOf(1f), widths = WeaveTestWidth.all)
            .first { it.width == WeaveTestWidth.Tablet }
        assertTrue(variant.id, variant.id.endsWith("_tablet"))

        compose.setContent { WeaveVariantContent(variant) { Box(Modifier.fillMaxSize()) } }
        compose.waitForIdle()

        val image = compose.onRoot().captureToImage()
        assertEquals(1280, image.width)
        assertEquals(800, image.height)

        val file = folder.newFile("tablet.png")
        file.outputStream().use { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
        val written = BitmapFactory.decodeFile(file.path)
        assertEquals(1280, written.width)
        assertEquals(800, written.height)
        assertTrue(file.length() > 0)
    }
}
