package com.muthukumar.weave.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The clock reads Weave's roles in every mode. */
@RunWith(RobolectricTestRunner::class)
class WeaveTimePickerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun timePickerRealState() = compose.weaveWindowSnapshot("WeaveTimePicker", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> }, initialHour = 14, initialMinute = 30, title = "Pick a time")
    }

    /** The clock reads Weave's roles even when an app has changed Material's scheme, and its face shows on the dialog. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun theClockIsReadableInEveryMode() {
        fun ratio(a: Color, b: Color): Float {
            val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        val cases = TestThemes.all.flatMap { theme -> theme.modes.map { theme to it } }
        assertEquals(2, cases.size)
        var case by mutableStateOf(cases.first())
        val failures = mutableListOf<String>()
        compose.setContent {
            key(case) {
                WeaveTheme(case.first, mode = case.second, reduceMotion = true, animateColors = false) {
                    MaterialTheme(MaterialTheme.colorScheme.copy(primary = Color(0xFF8A6100), onPrimary = Color.Black)) {
                        val c = weaveTimePickerColors()
                        val name = "${case.first.name}/${case.second.key}"
                        val selected = ratio(c.clockDialSelectedContentColor, c.selectorColor)
                        if (selected < 4.5f) failures += "$name: selected hour $selected:1"
                        val hour = ratio(c.timeSelectorSelectedContentColor, c.timeSelectorSelectedContainerColor)
                        if (hour < 4.5f) failures += "$name: hour field $hour:1"
                        if (c.clockDialColor == Weave.colors.surfaceOverlay) failures += "$name: the clock face is the dialog's colour"
                        val weaveColors = Weave.colors
                        if (c.timeSelectorSelectedContainerColor != weaveColors.accent) failures += "$name: selected hour field is not accent"
                        if (c.timeSelectorSelectedContentColor != weaveColors.onAccent) failures += "$name: selected hour digits are not onAccent"
                        val material = MaterialTheme.typography
                        if (material.titleLarge.fontFamily != Weave.type.title.fontFamily) failures += "$name: Material title uses the wrong font"
                        if (material.displayLarge.fontFamily != Weave.type.numeral.fontFamily) failures += "$name: Material display uses the wrong font"
                        if (material.bodyLarge.fontFamily != Weave.type.body.fontFamily) failures += "$name: Material body uses the wrong font"
                    }
                }
            }
        }
        for (next in cases) { case = next; compose.waitForIdle() }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
