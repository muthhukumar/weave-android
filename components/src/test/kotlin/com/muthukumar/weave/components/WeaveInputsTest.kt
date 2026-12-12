package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Fields, toggles and choices. */
@RunWith(RobolectricTestRunner::class)
class WeaveInputsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fields() = compose.weaveSnapshot("WeaveTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short")
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters")
            WeaveSearchField("milk", {})
            WeaveSearchField(onClick = {}, placeholder = "Search tasks")
            WeaveTextField("hunter2", {}, label = "Password", visualTransformation = PasswordVisualTransformation(), leadingIcon = Weave.icons.lock, trailing = {
                WeaveIconButton(Weave.icons.visible, "Show password", {}, ground = false)
            })
            WeaveTextField("72", {}, label = "Weight", trailing = { WeaveText("kg") })
        }
    }

    @Test
    fun inlineFields() = compose.weaveSnapshot("WeaveInlineTextField", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveInlineTextField("Water the plants before the weekend", {}, style = Weave.type.headline, singleLine = false)
            WeaveInlineTextField("", {}, placeholder = "Notes", singleLine = false, minLines = 3)
            WeaveInlineTextField("Balcony first", {})
        }
    }

    /** A trailing button brings its whole touch target, and the field is no taller for it. */
    @Test
    fun aTrailingButtonDoesNotGrowTheField() {
        var taps = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveTextField("a", {}, Modifier.testTag("plain"))
                    WeaveTextField("b", {}, Modifier.testTag("trailing"), trailing = { WeaveIconButton(Weave.icons.close, "Clear", { taps++ }, ground = false) })
                }
            }
        }
        assertEquals(compose.onNodeWithTag("plain").getBoundsInRoot().height, compose.onNodeWithTag("trailing").getBoundsInRoot().height)
        compose.onNodeWithContentDescription("Clear").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun toggles() = compose.weaveSnapshot("WeaveSwitch", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row {
                WeaveSwitch(true, {})
                WeaveSwitch(false, {})
                WeaveSwitch(true, {}, enabled = false)
                WeaveSearchField("", {}, collapsible = true)
            }
            Row {
                WeaveCheckbox(true, {}, label = "Done")
                WeaveCheckbox(false, {}, label = "Todo")
            }
            WeaveChipRow {
                WeaveChip("All", selected = true, onClick = {})
                WeaveChip("Open", selected = false, onClick = {}, icon = Weave.icons.clock)
                WeaveChip("Work", selected = false, onClick = {}, leading = {
                    WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
                })
            }
            WeaveSegmented(listOf("Day", "Week", "Month"), 1, {})
        }
    }

    @Test
    fun radioList() = compose.weaveSnapshot("WeaveRadioList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }, subtitle = { o -> "Follows the device".takeIf { o == "System" } })
    }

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

    @Test
    fun placeholderLeavesTheMomentTextArrives() {
        var text by mutableStateOf("")
        compose.setContent { NorthstarTheme { WeaveTextField(text, { text = it }, placeholder = "What needs doing?") } }
        compose.onNodeWithText("What needs doing?").assertExists()
        compose.mainClock.autoAdvance = false
        text = "a"
        Snapshot.sendApplyNotifications()
        // Not one frame of fade: the placeholder is gone in the frame the first character lands.
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("What needs doing?").assertDoesNotExist()
    }

    @Test
    fun switchReportsChanges() {
        var on by mutableStateOf(false)
            compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
            }
        }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn()
    }
}
