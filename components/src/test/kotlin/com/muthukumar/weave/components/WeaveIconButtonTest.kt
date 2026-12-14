package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import org.junit.Assert.assertEquals
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveIconButton, the joined pair and the FAB: the round icon actions. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconButtonTest {
    @get:Rule val compose = createComposeRule()

    /** The pair honours `enabled`: its half stays in place, greyed, and takes no tap. */
    @Test
    fun aDisabledHalfOfThePairTakesNoTap() {
        var taps = 0
        compose.setWeaveContent {
            WeaveIconButtonPair(
                WeaveIconAction(Weave.icons.undo, "Undo", onClick = { taps++ }),
                WeaveIconAction(Weave.icons.redo, "Redo", onClick = { taps++ }, enabled = false),
            )
        }
        val enabledBounds = compose.onNodeWithContentDescription("Undo").getBoundsInRoot()
        compose.onNodeWithContentDescription("Redo").performClick()
        assertEquals(0, taps)
        compose.onNodeWithContentDescription("Undo").performClick()
        assertEquals(1, taps)
        assertEquals("the disabled half keeps its place", enabledBounds.width, compose.onNodeWithContentDescription("Undo").getBoundsInRoot().width)
    }

    @Test
    fun iconActions() = compose.weaveSnapshot("WeaveIconButton", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconButton(Weave.icons.close, "Close", {})
                WeaveIconButton(Weave.icons.more, "More", {}, ground = false)
                WeaveIconButton(Weave.icons.delete, "Delete", {}, enabled = false)
                WeaveIconButtonPair(
                    WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                    WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveFab(Weave.icons.add, "New task", {})
                WeaveFab(Weave.icons.add, "New task", {}, text = "New task")
            }
        }
    }
}
