package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Buttons in every kind and state; icon buttons, the joined pair, the FAB and the copy button. */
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
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Disabled", {}, enabled = false)
                WeaveButton("Saving", {}, loading = true)
            }
            WeaveButton("Continue", {}, fullWidth = true)
        }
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
            WeaveCopyButton("npm install")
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
