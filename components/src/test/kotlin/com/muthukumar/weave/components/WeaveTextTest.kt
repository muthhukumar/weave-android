package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveText: type roles, secondary colour, and truncation at max lines. */
@RunWith(RobolectricTestRunner::class)
class WeaveTextTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun roles() = compose.weaveSnapshot("WeaveText_roles", weaveVariants(TestThemes.all)) {
        Column {
            WeaveText("Title", style = Weave.type.title)
            WeaveText("Body text in the default role")
            WeaveText("Caption, secondary", style = Weave.type.caption, color = Weave.colors.textSecondary)
            WeaveText("5010 0123 4567 89", style = Weave.type.code)
        }
    }

    @Test
    fun truncated() = compose.weaveSnapshot("WeaveText_truncated", weaveVariants(TestThemes.all)) {
        WeaveText(
            "A long line of text that does not fit and ends with an ellipsis",
            Modifier.width(Weave.size.rowComfortable * 3),
            maxLines = 1,
        )
    }

    @Test
    fun rollingNumber() = compose.weaveSnapshot("WeaveRollingNumber", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRollingNumber("1,204")
    }
}
