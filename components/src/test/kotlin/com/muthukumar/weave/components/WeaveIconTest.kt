package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveIcon: every icon role of every theme, the filled variants, and the tints and sizes. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun everyRole() = compose.weaveSnapshot("WeaveIcon_roles", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        RoleSheet()
    }

    /**
     * The sheet draws one icon per role of [WeaveIcons], found by reflection: a role added to the class and missed by
     * the sheet, or a sheet that draws something else, leaves a role without a node here.
     */
    @Test
    fun theSheetShowsEveryRoleOfTheSet() {
        val roles = roleNames()
        compose.setWeaveContent { RoleSheet() }
        for (name in roles) compose.onNodeWithTag(TAG + name, useUnmergedTree = true).assertExists()
        val drawn = compose.onAllNodes(drawnRole, useUnmergedTree = true).fetchSemanticsNodes().size
        assertEquals("the sheet draws ${roles.size} roles", roles.size, drawn)
        compose.assertWeaveA11y()
    }

    @Test
    fun filledVariants() = compose.weaveSnapshot("WeaveIcon_roles/filled", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        FilledRow()
    }

    /**
     * Each filled role is the same shape drawn solid: at `Weave.size.iconMd` the middle of the shape is painted in
     * the ink colour where the outline's is not, and the filled icon covers far more of the cell.
     */
    @Test
    fun filledVariantsAreFilledAtIconMd() {
        var ink = Color.Unspecified
        var ground = Color.Unspecified
        compose.setWeaveContent {
            ink = Weave.contentColor
            ground = Weave.colors.background
            FilledPairs()
        }
        for (name in filledNames()) {
            val outline = compose.onNodeWithTag("outline:$name", useUnmergedTree = true).captureToImage().toPixelMap()
            val filled = compose.onNodeWithTag("filled:$name", useUnmergedTree = true).captureToImage().toPixelMap()
            val middle = (outline.width / 2) to (outline.height / 2)
            assertTrue(
                "$name: the filled icon's middle (${middle.first}, ${middle.second}) is not painted",
                filled[middle.first, middle.second].isInk(ink, ground),
            )
            assertTrue(
                "$name: the outline icon's middle is painted, so the two drawings look the same",
                !outline[middle.first, middle.second].isInk(ink, ground),
            )
            val outlineInk = outline.inkedPixels(ink, ground)
            val filledInk = filled.inkedPixels(ink, ground)
            assertTrue(
                "$name: filled covers $filledInk px and the outline $outlineInk, too alike to be a filled drawing",
                filledInk > outlineInk * 1.4f,
            )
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

    /** Every role of the set, in the class's order, each tagged so the test above can find it. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun RoleSheet() {
        val icons = Weave.icons
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            for (name in roleNames()) {
                WeaveIcon(icons.role(name), contentDescription = null, modifier = Modifier.testTag(TAG + name))
            }
        }
    }

    /** Outline and filled side by side, pair by pair: what the filled roles change, for review. */
    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun FilledRow() {
        val icons = Weave.icons
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            for (name in filledNames()) {
                WeaveIcon(icons.role(name), contentDescription = null)
                WeaveIcon(icons.role(name + "Filled"), contentDescription = null)
            }
        }
    }

    @Composable
    private fun FilledPairs() {
        val icons = Weave.icons
        Row {
            for (name in filledNames()) {
                WeaveIcon(icons.role(name), contentDescription = null, modifier = Modifier.testTag("outline:$name"))
                WeaveIcon(
                    icons.role(name + "Filled"),
                    contentDescription = null,
                    modifier = Modifier.testTag("filled:$name"),
                )
            }
        }
    }

    private fun filledNames(): List<String> = listOf("heart", "star", "bookmark", "thumbsUp", "thumbsDown")

    private fun roleNames(): List<String> = WeaveIcons::class.java.declaredFields
        .filter { it.type == ImageVector::class.java }
        .map { it.name }

    private fun WeaveIcons.role(name: String): ImageVector =
        WeaveIcons::class.java.getDeclaredField(name).run { isAccessible = true; get(this@role) as ImageVector }

    private fun Color.isInk(ink: Color, ground: Color): Boolean = distance(ink) < distance(ground)

    private fun Color.distance(other: Color): Float {
        val dr = red - other.red
        val dg = green - other.green
        val db = blue - other.blue
        return dr * dr + dg * dg + db * db
    }

    private fun PixelMap.inkedPixels(ink: Color, ground: Color): Int {
        var count = 0
        for (y in 0 until height) for (x in 0 until width) if (this[x, y].isInk(ink, ground)) count++
        return count
    }

    private companion object {
        const val TAG = "role:"

        val drawnRole = SemanticsMatcher("a role icon") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(TAG) == true
        }
    }
}
