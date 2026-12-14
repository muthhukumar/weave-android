package com.muthukumar.weave.components

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.WeaveElevation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The segmented control: its pill is above its track in every mode. */
@RunWith(RobolectricTestRunner::class)
class WeaveSegmentedTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun segmentedPillIsAboveItsTrackInEveryMode() {
        // Raised, never a sunken hole: the pill is lighter than its track, and apart from it by ≥ 1.06:1
        // (under "borders" the pill's hairline may do the separating). Dark tones need more to be told apart.
        fun ratio(a: Color, b: Color): Float {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        val failures = TestThemes.all.flatMap { theme ->
            theme.modes.mapNotNull { mode ->
                val c = mode.colors
                val (pill, track) = segmentedGrounds(c, mode.isDark)
                val tone = ratio(pill, track)
                val bordered = theme.style.elevation == WeaveElevation.Borders && ratio(c.border, track) >= 1.06f
                when {
                    pill.luminance() <= track.luminance() -> "${theme.name}/${mode.key}: pill is not lighter than its track"
                    mode.isDark && tone < 1.25f -> "${theme.name}/${mode.key}: pill ${"%.3f".format(tone)}:1 on its dark track"
                    tone < 1.06f && !bordered -> "${theme.name}/${mode.key}: pill ${"%.3f".format(tone)}:1 on its track"
                    // On a screen, in a WeaveGroup and in a sheet: the track never melts into what it lies on.
                    else -> listOf("background" to c.background, "surface" to c.surface, "sheetGround" to c.sheetGround)
                        .filter { (_, ground) -> ratio(track, ground) < 1.06f }
                        .joinToString { (role, ground) -> "${theme.name}/${mode.key}: track ${"%.3f".format(ratio(track, ground))}:1 on $role" }
                        .ifEmpty { null }
                }
            }
        }
        assertEquals(6, TestThemes.all.sumOf { it.modes.size })
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
