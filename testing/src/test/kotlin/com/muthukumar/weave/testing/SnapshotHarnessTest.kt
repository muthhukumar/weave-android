package com.muthukumar.weave.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.theme.tide.TideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The harness itself: the matrix is complete, the window helpers give the size they promise, and a swatch renders. */
@RunWith(RobolectricTestRunner::class)
class SnapshotHarnessTest {
    @get:Rule val compose = createComposeRule()

    private val themes = listOf(NorthstarTheme.definition, TideTheme.definition, QuillTheme.definition)

    @Test
    fun matrixCoversEveryModeOfEveryThemeAtEachFontScale() {
        val variants = weaveVariants(themes)
        assertEquals(themes.sumOf { it.modes.size } * WeaveFontScales.size, variants.size)
        assertEquals(variants.size, variants.map { it.id }.toSet().size)
    }

    @Test
    fun onlyANonPhoneWidthChangesTheFileName() {
        val variants = weaveVariants(themes, fontScales = listOf(1f), widths = WeaveTestWidth.all)
        assertEquals(themes.sumOf { it.modes.size } * WeaveTestWidth.all.size, variants.size)
        // Phone keeps the names every existing snapshot already has; the other widths append their own.
        val phone = variants.filter { it.width == WeaveTestWidth.Phone }.map { it.id }
        assertEquals(themes.flatMap { t -> t.modes.map { "${t.name}_${it.key}_font1.0" } }, phone)
        assertEquals(phone.map { "${it}_tablet" }, variants.filter { it.width == WeaveTestWidth.Tablet }.map { it.id })
        assertTrue(variants.filter { it.width == WeaveTestWidth.PhoneLandscape }.all { it.id.endsWith("_phoneLandscape") })
        assertTrue(variants.filter { it.width == WeaveTestWidth.Foldable }.all { it.id.endsWith("_foldable") })
    }

    @Test
    fun aNonPhoneWidthVariantLaysOutAtThatWidth() {
        val landscape = weaveVariants(
            listOf(NorthstarTheme.definition),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.PhoneLandscape),
        ).first()
        var inset = 0f
        compose.setContent {
            WeaveVariantContent(landscape) {
                inset = 2 * Weave.space.space4.value
                Box(Modifier.fillMaxSize().testTag("probe"))
            }
        }
        val node = compose.onNodeWithTag("probe", useUnmergedTree = true).fetchSemanticsNode()
        val density = node.layoutInfo.density.density
        assertEquals(891f - inset, node.size.width / density, 1f)
        assertEquals(411f - inset, node.size.height / density, 1f)
    }

    @Test
    fun setWeaveContentGivesTheContentTheRequestedWindow() {
        compose.setWeaveContent(NorthstarTheme.definition) { Box(Modifier.fillMaxSize().testTag("probe")) }
        val node = compose.onNodeWithTag("probe", useUnmergedTree = true).fetchSemanticsNode()
        val density = node.layoutInfo.density.density
        assertEquals(411f, node.size.width / density, 1f)
        assertEquals(891f, node.size.height / density, 1f)
    }

    @Test
    fun theTouchTargetRuleMatchesTheThemeToken() {
        var touchMin = 0.dp
        compose.setWeaveContent(NorthstarTheme.definition) { touchMin = Weave.size.touchMin }
        assertEquals(touchMin, 48.dp)
    }

    @Test
    fun weaveRenderCheckPassesACleanScreen() {
        compose.weaveRenderCheck(listOf(NorthstarTheme.definition)) { BasicText("Nothing to announce") }
    }

    @Test
    fun weaveRenderCheckNamesTheThemeAndModeThatFailed() {
        val error = try {
            compose.weaveRenderCheck(listOf(NorthstarTheme.definition)) {
                Box(Modifier.size(Weave.size.touchMin).clickable {})
            }
            null
        } catch (e: AssertionError) {
            e
        }
        assertNotNull("weaveRenderCheck passed, but the content breaks a rule", error)
        val message = error?.message.orEmpty()
        assertTrue(message, message.startsWith("weaveRenderCheck: northstar "))
        assertTrue(message, message.contains("clickable without a role or label"))
    }

    @Test
    fun tokenSwatch() = compose.weaveSnapshot("TokenSwatch", weaveVariants(themes)) { Swatch() }

    /**
     * The part of [weaveKeyboardFocusSnapshot] that can fail: a node is found by its test tag and takes keyboard
     * focus, so the capture that follows shows the focus-visible state. No image is recorded here on purpose.
     */
    @Test
    fun keyboardFocusIsRequestedByTestTag() {
        compose.setWeaveContent(NorthstarTheme.definition) {
            WeaveSurface(
                Modifier.testTag("probe").size(Weave.size.touchMin).focusable(),
                shape = Weave.shapes.control,
                ground = Weave.colors.surface,
                border = Weave.colors.border,
            ) {
                BasicText("Focus me", Modifier.padding(Weave.space.space2), style = Weave.type.body)
            }
        }
        compose.onNodeWithTag("probe", useUnmergedTree = true).requestFocus()
        compose.onNodeWithTag("probe", useUnmergedTree = true).assertIsFocused()
    }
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
