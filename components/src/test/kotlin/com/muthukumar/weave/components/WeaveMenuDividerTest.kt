package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The menu's separator: a hairline with a small margin, and nothing to focus. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuDividerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuDividers() = compose.weaveSnapshot("WeaveMenuDivider", weaveVariants(TestThemes.all)) {
        Column {
            WeaveMenuItem("Cut", {})
            WeaveMenuDivider()
            WeaveMenuItem("Paste", {})
            WeaveMenuDivider()
            WeaveMenuItem("Delete", {}, danger = true)
        }
    }

    /** A hairline (one pixel at mdpi) with space1 above and below, and no tap of its own. */
    @Test
    fun itIsAHairlineWithASmallMargin() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenuDivider(Modifier.testTag("d")) } }
        val height = compose.onNodeWithTag("d").fetchSemanticsNode().size.height
        assertEquals(1 + 2 * 4, height)
        compose.onNodeWithTag("d").assertHasNoClickAction()
    }
}
