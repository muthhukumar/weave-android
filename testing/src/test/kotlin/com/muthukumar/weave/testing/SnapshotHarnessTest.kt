package com.muthukumar.weave.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.muthukumar.weave.Weave
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.util.TimeZone

/** The harness itself: the matrix is complete, a width renders at its real pixel size, and a swatch renders. */
@RunWith(RobolectricTestRunner::class)
class SnapshotHarnessTest {
    @get:Rule val compose = createComposeRule()

    private val themes = listOf(NorthstarTheme.definition, QuillTheme.definition)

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
    fun everyWidthVariantIsAnImageAtItsRealSize() {
        for (width in listOf(WeaveTestWidth.PhoneLandscape, WeaveTestWidth.Foldable, WeaveTestWidth.Tablet)) {
            val variant = weaveVariants(listOf(NorthstarTheme.definition), fontScales = listOf(1f), widths = listOf(width)).first()
            val image = compose.cellImages(listOf(variant)) { Box(Modifier.fillMaxSize()) }.single().second
            assertEquals(variant.id, width.width.value.toInt(), image.width)
            assertEquals(variant.id, width.height.value.toInt(), image.height)
        }
    }

    @Test
    fun oneCallCapturesAPhoneCellAndATabletCell() {
        val variants = weaveVariants(
            listOf(NorthstarTheme.definition),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.Phone, WeaveTestWidth.Tablet),
        )
        val images = compose.cellImages(variants) {
            Box(Modifier.size(Weave.size.touchMin).testTag("cell"))
        }
        assertEquals(variants, images.map { it.first })
        val phone = images.first { it.first.width == WeaveTestWidth.Phone }.second
        val tablet = images.first { it.first.width == WeaveTestWidth.Tablet }.second
        assertTrue("phone ${phone.width} should be the test window, not a tablet", phone.width < tablet.width)
        assertEquals(1280, tablet.width)
        assertEquals(800, tablet.height)
    }

    @Test
    fun everyWidthWaitsForContentThatSettlesAfterFrames() {
        val variants = weaveVariants(
            listOf(NorthstarTheme.definition),
            fontScales = listOf(1f),
            widths = listOf(WeaveTestWidth.Phone, WeaveTestWidth.Tablet),
        )
        val images = compose.cellImages(variants) { SettlingBox() }
        for ((variant, image) in images) {
            assertEquals(
                "${variant.id} should be captured after the frames it waits for",
                SETTLED,
                image.getPixel(image.width / 2, image.height / 2),
            )
        }
    }

    @Test
    fun aTabletDialogWaitsForContentThatSettlesAfterFrames() {
        val variant = weaveVariants(listOf(NorthstarTheme.definition), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)).first()
        val image = compose.realWindowWindowImage(
            variant = variant,
            window = isDialog(),
            content = { Dialog(onDismissRequest = {}) { SettlingBox() } },
        )
        assertEquals(SETTLED, image.getPixel(image.width / 2, image.height / 2))
    }

    @Test
    fun aDialogInATabletCellSeesATabletWindow() {
        val variant = weaveVariants(listOf(NorthstarTheme.definition), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)).first()
        var screenWidthDp = 0
        val image = compose.realWindowWindowImage(
            variant = variant,
            window = isDialog(),
            content = { Dialog(onDismissRequest = {}) { Box(Modifier.size(Weave.size.touchMin)) } },
            // Read while the tablet window is still up: the dialog is opened in it, so it configures from it.
            inspect = { activity -> screenWidthDp = activity.resources.configuration.screenWidthDp },
        )
        assertEquals(1280, screenWidthDp)
        assertTrue("the dialog image should not be empty", image.width > 0 && image.height > 0)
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
    fun focusCellsFocusesEveryModeInKeyboardInputMode() {
        val focused = mutableListOf<String>()
        compose.focusCells(
            themes = listOf(NorthstarTheme.definition),
            tag = "button",
            content = {
                Box(
                    Modifier.testTag("button").size(Weave.size.touchMin)
                        .semantics { contentDescription = "Save" }
                        .clickable(role = Role.Button) {},
                )
            },
        ) { _, mode, inputMode ->
            compose.onNodeWithTag("button", useUnmergedTree = true).assertIsFocused()
            assertEquals(InputMode.Keyboard, inputMode())
            focused += mode.key
        }
        assertEquals(NorthstarTheme.definition.modes.map { it.key }, focused)
    }

    @Test
    fun tokenSwatch() = compose.weaveSnapshot("TokenSwatch", weaveVariants(themes)) { Swatch() }

    /** Or a picture of a focused field depends on how many themes were drawn before it. */
    @Test
    fun theCursorDoesNotBlinkInPictures() {
        var blinks: Boolean? = null
        compose.setContent { WeaveVariantContent(weaveVariants(themes).first()) { blinks = LocalCursorBlinkEnabled.current } }
        compose.waitForIdle()
        assertEquals(false, blinks)
    }

    /** Or a picture with the real weekday passes on the day it is recorded and fails on the next. */
    @Test
    fun picturesAreRecordedAndComparedOnDifferentDays() {
        val zone = TimeZone.getDefault()
        assertNotEquals(onAnotherDay(recording = true) { LocalDate.now() }, onAnotherDay(recording = false) { LocalDate.now() })
        assertEquals("the test's own zone is back", zone, TimeZone.getDefault())
    }
}

/** Red for the first five frames, then green: a cell captured too early keeps the red. */
private val SETTLED = Color(0xFF00CC00).toArgb()
private val UNSETTLED = Color(0xFFCC0000).toArgb()

@Composable
private fun SettlingBox() {
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        repeat(5) { withFrameNanos {} }
        settled = true
    }
    Box(
        Modifier.fillMaxSize().background(Color(if (settled) SETTLED else UNSETTLED)),
    )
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
