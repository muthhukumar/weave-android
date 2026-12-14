package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.weaveTrackColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The progress bar and the track its components rest on. */
@RunWith(RobolectricTestRunner::class)
class WeaveProgressBarTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun progress() = compose.weaveSnapshot("WeaveProgress", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveProgressBar(0.6f)
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveSpinner()
            }
            WeaveSkeleton(loading = true) { WeaveText("A title that is still loading") }
            WeaveSkeleton(loading = false) { WeaveText("Loaded title") }
        }
    }
    /** An empty track must be seen in every mode: on the page, on a card and on a sheet. */
    @Test
    fun restingTracksShowInEveryMode() {
        val cases = TestThemes.all.flatMap { t -> t.modes.map { t to it } }
        assertEquals(6, cases.size)
        var case by mutableStateOf<Pair<WeaveThemeDefinition, WeaveMode>>(cases.first())
        var track = Color.Unspecified
        compose.setContent { WeaveTheme(case.first, mode = case.second, reduceMotion = true, animateColors = false) { track = weaveTrackColor() } }
        val failures = cases.flatMap { c ->
            case = c
            compose.waitForIdle()
            listOf("background" to c.second.colors.background, "surface" to c.second.colors.surface, "sheetGround" to c.second.colors.sheetGround)
                .map { (name, ground) -> Triple(c, name, contrast(track, ground)) }
                .filter { it.third < 1.25f }
                .map { (_, name, ratio) -> "${c.first.name}/${c.second.key}: track on $name is $ratio:1" }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
