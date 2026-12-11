package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveIcon: every icon role of every theme, and the tints and sizes. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(ExperimentalLayoutApi::class)
    @Test
    fun everyRole() = compose.weaveSnapshot("WeaveIcon_roles", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val icons = Weave.icons
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            for (icon in allRoles(icons)) WeaveIcon(icon, contentDescription = null)
        }
    }

    @Test
    fun tintsAndSizes() = compose.weaveSnapshot("WeaveIcon_tints", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveIcon(Weave.icons.check, "Done", tint = Weave.colors.success, size = Weave.size.iconSm)
            WeaveIcon(Weave.icons.warning, "Warning", tint = Weave.colors.warning)
            WeaveIcon(Weave.icons.delete, "Delete", tint = Weave.colors.danger, size = Weave.size.iconLg)
            WeaveIcon(Weave.icons.info, "Info", tint = Weave.colors.textSecondary, size = Weave.size.iconLg)
        }
    }

    private fun allRoles(icons: WeaveIcons): List<ImageVector> =
        WeaveIcons::class.java.declaredFields
            .filter { it.type == ImageVector::class.java }
            .map { f -> f.isAccessible = true; f.get(icons) as ImageVector }
}
