package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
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
}
