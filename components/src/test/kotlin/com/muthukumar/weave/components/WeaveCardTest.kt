package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The card, resting and tappable. */
@RunWith(RobolectricTestRunner::class)
class WeaveCardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun cards() = compose.weaveSnapshot("WeaveCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Sunday", color = Weave.colors.textSecondary) }
            WeaveCard(onClick = {}) { WeaveText("Tappable card") }
        }
    }

    @Test
    fun aTappableCardIsANamedButtonAndCallsOnClick() {
        var taps = 0
        compose.setWeaveContent(TestThemes.default) {
            WeaveCard(onClick = { taps++ }) { WeaveText("Weekly review") }
        }
        val card = compose.onNode(hasClickAction() and hasText("Weekly review"))
        assertEquals(Role.Button, card.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        card.performClick()
        assertEquals(1, taps)
        compose.assertWeaveA11y()
    }
}
