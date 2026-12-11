package com.muthukumar.weave.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.parcel.ParcelTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.theme.tide.TideTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The harness itself: the matrix is complete, and a token swatch renders in every cell. */
@RunWith(RobolectricTestRunner::class)
class SnapshotHarnessTest {
    @get:Rule val compose = createComposeRule()

    private val themes = listOf(NorthstarTheme.definition, TideTheme.definition, ParcelTheme.definition, QuillTheme.definition)

    @Test
    fun matrixCoversEveryModeOfEveryThemeAtEachFontScale() {
        val variants = weaveVariants(themes)
        assertEquals(themes.sumOf { it.modes.size } * WeaveFontScales.size, variants.size)
        assertEquals(variants.size, variants.map { it.id }.toSet().size)
    }

    @Test
    fun tokenSwatch() = compose.weaveSnapshot("TokenSwatch", weaveVariants(themes)) { Swatch() }
}

@Composable
private fun Swatch() {
    val c = Weave.colors
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        BasicText("Weave title", style = Weave.type.title.copy(color = c.text))
        BasicText("Body text on the background", style = Weave.type.body.copy(color = c.textSecondary))
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
            for (fill in listOf(c.surface, c.accent, c.danger, c.success, c.warning, c.info)) {
                Column(Modifier.size(Weave.size.iconLg).background(fill, Weave.shapes.control)) {}
            }
        }
        BasicText("Accent label", style = Weave.type.label.copy(color = c.accentText), modifier = Modifier.padding(Weave.space.space05))
    }
}
