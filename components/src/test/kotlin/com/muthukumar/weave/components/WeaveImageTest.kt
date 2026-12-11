package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveImage: placeholder before load, picture after, and the picture arriving with motion. */
@RunWith(RobolectricTestRunner::class)
class WeaveImageTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun placeholderAndLoaded() = compose.weaveSnapshot("WeaveImage", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val picture = rememberVectorPainter(Weave.icons.photo)
        val box = Modifier.size(Weave.size.touchMin * 2)
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveImage(picture, contentDescription = null, box, loaded = false)
            WeaveImage(picture, contentDescription = null, box, loaded = true)
            WeaveImage(picture, contentDescription = null, box, shape = Weave.shapes.pill)
        }
    }

    @Test
    fun pictureFadesInWhenLoaded() {
        var loaded by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveImage(rememberVectorPainter(Weave.icons.photo), "Photo", Modifier.size(Weave.size.touchMin), loaded = loaded)
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithContentDescription("Photo").assertDoesNotExist()

        loaded = true
        Snapshot.sendApplyNotifications() // the clock is paused, so deliver the change by hand
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithContentDescription("Photo").assertExists()
    }
}
