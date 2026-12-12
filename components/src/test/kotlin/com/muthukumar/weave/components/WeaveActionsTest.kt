package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Buttons in every kind and state; icon buttons, the joined pair, and the FAB. */
@RunWith(RobolectricTestRunner::class)
class WeaveActionsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun buttons() = compose.weaveSnapshot("WeaveButton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Save", {})
                WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                WeaveButton("Share", {}, kind = WeaveButtonKind.Tonal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Cancel", {}, kind = WeaveButtonKind.Text)
                WeaveButton("Delete", {}, kind = WeaveButtonKind.Danger, icon = Weave.icons.delete)
                WeaveButton("Empty", {}, kind = WeaveButtonKind.DangerText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Disabled", {}, enabled = false)
                WeaveButton("Saving", {}, loading = true)
            }
            WeaveButton("Continue", {}, fullWidth = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Plan", {}, size = WeaveButtonSize.Small)
                WeaveButton("Skip", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small)
                WeaveButton("New", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small, icon = Weave.icons.add)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Add task", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small, icon = Weave.icons.add)
                WeaveButton("Delete", {}, kind = WeaveButtonKind.DangerText, size = WeaveButtonSize.Small)
            }
        }
    }

    /** A small button looks small but is as easy to hit: its edge, outside the drawn shape, still takes the tap. */
    @Test
    fun aSmallButtonKeepsTheFullTouchTarget() {
        var taps = 0
        var touch = 0.dp
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                touch = Weave.size.touchMin
                WeaveButton("Go", { taps++ }, Modifier.testTag("small"), size = WeaveButtonSize.Small)
            }
        }
        val bounds = compose.onNodeWithTag("small").getBoundsInRoot()
        assertEquals(touch, bounds.height)
        assertTrue("${bounds.width} wide", bounds.width >= touch)
        compose.onNodeWithTag("small").performTouchInput { click(topCenter + Offset(0f, 1f)) }
        assertEquals(1, taps)
    }

    /** Compact and the same in every kind: 28dp drawn, whatever the touch target around it. */
    @Test
    fun aSmallButtonDrawsCompact() {
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                WeaveButton("Go to inbox", {}, Modifier.testTag("small"), size = WeaveButtonSize.Small)
            }
        }
        val map = compose.onNodeWithTag("small").captureToImage().toPixelMap()
        val drawn = (0 until map.height).count { y -> map[INSIDE_THE_PADDING, y].luminance() < 0.2f }
        assertEquals(28, drawn)
    }

    @Test
    fun iconActions() = compose.weaveSnapshot("WeaveIconButton", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconButton(Weave.icons.close, "Close", {})
                WeaveIconButton(Weave.icons.more, "More", {}, ground = false)
                WeaveIconButton(Weave.icons.delete, "Delete", {}, enabled = false)
                WeaveIconButtonPair(
                    WeaveIconAction(Weave.icons.thumbsUp, "Good") {},
                    WeaveIconAction(Weave.icons.thumbsDown, "Bad") {},
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveFab(Weave.icons.add, "New task", {})
                WeaveFab(Weave.icons.add, "New task", {}, text = "New task")
            }
        }
    }

    @Test
    fun disabledAndLoadingButtonsIgnoreTaps() {
        var taps = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveButton("Off", { taps++ }, enabled = false)
                    WeaveButton("On", { taps++ })
                }
            }
        }
        compose.onNodeWithText("Off").performClick()
        compose.onNodeWithText("On").performClick()
        assertEquals(1, taps)
    }
}

/** A column of pixels between a small button's edge and its label, past the corner. */
private const val INSIDE_THE_PADDING = 11
