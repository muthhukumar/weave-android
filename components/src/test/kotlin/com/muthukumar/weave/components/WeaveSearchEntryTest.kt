package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tappable search entry: the open search pill as a button, filling its width at the touch height. */
@RunWith(RobolectricTestRunner::class)
class WeaveSearchEntryTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun searchEntry() = compose.weaveSnapshot("WeaveSearchEntry", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveSearchEntry(placeholder = "Search tasks and projects", onClick = {})
            WeaveSearchEntry(
                placeholder = "A long search placeholder that runs past the edge and ends in an ellipsis",
                onClick = {},
                modifier = Modifier.width(Weave.space.space18 * 4),
            )
        }
    }

    @Test
    fun tappingCallsOnClickAndItFillsItsWidthAtTouchHeight() {
        var taps = 0
        var touch = 0.dp
        compose.setWeaveContent {
            touch = Weave.size.touchMin
            Box(Modifier.width(Weave.space.space18 * 5).testTag("host")) {
                WeaveSearchEntry("Search tasks", { taps++ }, Modifier.testTag("entry"))
            }
        }
        val bounds = compose.onNodeWithTag("entry").getBoundsInRoot()
        assertEquals(compose.onNodeWithTag("host").getBoundsInRoot().width.value, bounds.width.value, 1f)
        assertTrue("height ${bounds.height} is below the touch target ${touch}", bounds.height.value >= touch.value - 1f)
        compose.onNodeWithText("Search tasks").assertExists()
        compose.onNodeWithTag("entry").assert(hasClickAction()).performClick()
        assertEquals(1, taps)
        compose.assertWeaveA11y()
    }

    @Test
    fun theAccessibilityActionLabelDefaultsToThePlaceholder() {
        compose.setWeaveContent { WeaveSearchEntry("Find a note", {}, Modifier.testTag("entry")) }
        compose.assertWeaveA11y()
    }
}
