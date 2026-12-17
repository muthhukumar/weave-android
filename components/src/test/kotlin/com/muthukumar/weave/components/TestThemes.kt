package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeaveStyle
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveRenderCheck
import com.muthukumar.weave.theme.northstar.NorthstarTheme

/** Every Weave theme; component screenshots cover all of them. */
internal object TestThemes {
    /** The theme a test gets when it names none: Northstar. */
    val default: WeaveThemeDefinition = NorthstarTheme.definition

    /** The shipped themes; screenshots are recorded for these only. */
    val all: List<WeaveThemeDefinition> = listOf(default)

    /**
     * A second, test-only theme for behavioural tests: a different palette per mode, tonal elevation,
     * sentence-case headers and icon-only nav labels. Its typography, shapes and metrics are Northstar's.
     * It keeps components from quietly assuming Northstar without shipping a second theme.
     */
    val fixture: WeaveThemeDefinition = default.let { base ->
        val dark = base.modes.first { it.isDark }.copy(
            key = "fixtureDark",
            colors = base.modes.first { it.isDark }.colors.copy(
                background = Color(0xFF0B0B0A),
                surface = Color(0xFF20201E),
                surfaceRaised = Color(0xFF252523),
                scrim = Color(0x80000000),
                divider = Color(0xFF2A2A27),
                border = Color(0xFF3B3B36),
                borderStrong = Color(0xFF72716B),
                text = Color(0xFFF6F6F4),
                textSecondary = Color(0xFFC2C1B7),
                textTertiary = Color(0xFF95948C),
                accent = Color(0xFF2775D0),
                onAccent = Color(0xFFFFFFFF),
                danger = Color(0xFFCF3E3E),
                success = Color(0xFF4DC477),
                warning = Color(0xFFD3961C),
                info = Color(0xFF75A6E2),
                surfaceOverlay = Color(0xFF2A2A28),
                textDisabled = Color(0xFF6B6A65),
                accentText = Color(0xFF75A6E2),
                primary = Color(0xFFFFFFFF),
                onPrimary = Color(0xFF0B0B0A),
                accentSubtle = Color(0xFF202A36),
                onDanger = Color(0xFFFFFFFF),
                dangerSubtle = Color(0xFF331917),
                successSubtle = Color(0xFF132717),
                warningSubtle = Color(0xFF2C1F0B),
                infoSubtle = Color(0xFF202A36),
                dangerText = Color(0xFFDB7575),
                successText = Color(0xFF4DC477),
                warningText = Color(0xFFD3961C),
                infoText = Color(0xFF75A6E2),
                highlight = Color(0xFF3B2C0E),
                chartGrid = Color(0xFF2A2A27),
                chartAxis = Color(0xFF95948C),
                codeInline = Color(0xFF75A6E2),
                codeInlineGround = Color(0xFF202C3B),
                diffAddedGround = Color(0xFF132717),
                diffRemovedGround = Color(0xFF331917),
                syntaxKeyword = Color(0xFF75A6E2),
                syntaxString = Color(0xFF4DC477),
                syntaxNumber = Color(0xFFD3961C),
                syntaxComment = Color(0xFF95948C),
                syntaxType = Color(0xFF75A6E2),
                syntaxFunction = Color(0xFFF6F6F4),
                trendUp = Color(0xFF4DC477),
                trendDown = Color(0xFFDB7575),
                focusRing = Color(0xFFDA7757),
                selection = Color(0x4D2775D0),
                controlGround = Color(0xFF2F2F2D),
                navSelected = Color(0xFF262624),
                onNavSelected = Color(0xFFF6F6F4),
                brand = Color(0xFFDA7757),
                skeleton = Color(0xFF444442),
                sheetGround = Color(0xFF151515),
                palette = listOf(
                    Color(0xFF3C84E4), Color(0xFFDA7757), Color(0xFF1C9C6C), Color(0xFFCC8404),
                    Color(0xFF9769DC), Color(0xFF3D9791), Color(0xFFD2779C), Color(0xFF95948C),
                ),
            ),
        )
        val light = base.modes.first { !it.isDark }.copy(
            key = "fixtureLight",
            colors = base.modes.first { !it.isDark }.colors.copy(
                background = Color(0xFFF0EFEB),
                surface = Color(0xFFFFFFFF),
                surfaceRaised = Color(0xFFE9E8E3),
                scrim = Color(0x52000000),
                divider = Color(0xFFE4E3DE),
                border = Color(0xFFD9D8D2),
                borderStrong = Color(0xFF807F79),
                text = Color(0xFF0B0B0A),
                textSecondary = Color(0xFF4E4D48),
                textTertiary = Color(0xFF66655F),
                accent = Color(0xFF2D72D0),
                onAccent = Color(0xFFFFFFFF),
                danger = Color(0xFFC2362F),
                success = Color(0xFF197B41),
                warning = Color(0xFF9A5B00),
                info = Color(0xFF2D6FC4),
                surfaceOverlay = Color(0xFFFFFFFF),
                textDisabled = Color(0xFFB2B1AB),
                accentText = Color(0xFF1F63BE),
                primary = Color(0xFF0B0B0A),
                onPrimary = Color(0xFFFFFFFF),
                accentSubtle = Color(0xFFE3EDFA),
                onDanger = Color(0xFFFFFFFF),
                dangerSubtle = Color(0xFFFFE6E2),
                successSubtle = Color(0xFFE0F4E3),
                warningSubtle = Color(0xFFFCEFD9),
                infoSubtle = Color(0xFFE3EDFA),
                dangerText = Color(0xFFB9342D),
                successText = Color(0xFF18753E),
                warningText = Color(0xFF935701),
                infoText = Color(0xFF2A65B2),
                highlight = Color(0xFFDBCBB3),
                chartGrid = Color(0xFFE4E3DE),
                chartAxis = Color(0xFF66655F),
                codeInline = Color(0xFF1F63BE),
                codeInlineGround = Color(0xFFE8EEF8),
                diffAddedGround = Color(0xFFE0F4E3),
                diffRemovedGround = Color(0xFFFFE6E2),
                syntaxKeyword = Color(0xFF1F63BE),
                syntaxString = Color(0xFF18753E),
                syntaxNumber = Color(0xFF935701),
                syntaxComment = Color(0xFF66655F),
                syntaxType = Color(0xFF2A65B2),
                syntaxFunction = Color(0xFF0B0B0A),
                trendUp = Color(0xFF18753E),
                trendDown = Color(0xFFB9342D),
                focusRing = Color(0xFFC0603F),
                selection = Color(0x4D2D72D0),
                controlGround = Color(0xFFE9E8E3),
                navSelected = Color(0xFFE4E3DE),
                onNavSelected = Color(0xFF0B0B0A),
                brand = Color(0xFFC0603F),
                skeleton = Color(0xFFD6D6D5),
                sheetGround = Color(0xFFF0EFEB),
                palette = listOf(
                    Color(0xFF2F74D0), Color(0xFFC0603F), Color(0xFF15835A), Color(0xFFA86C00),
                    Color(0xFF7849C1), Color(0xFF257B74), Color(0xFFB4567E), Color(0xFF66655F),
                ),
            ),
        )
        base.copy(
            name = "fixture",
            displayName = "Fixture",
            modes = listOf(dark, light),
            defaultDark = dark,
            defaultLight = light,
            style = WeaveStyle(elevation = WeaveElevation.Tonal, uppercaseHeaders = false, navLabels = false),
        )
    }

    /** Northstar and the test-only fixture: for non-screenshot assertions that must not assume Northstar. */
    val behaviour: List<WeaveThemeDefinition> = listOf(default, fixture)
}

/** A test-only theme that differs from Northstar in palette and Theme DNA; use it to catch Northstar-only assumptions. */
@Composable
internal fun FixtureTheme(reduceMotion: Boolean = true, content: @Composable () -> Unit) {
    WeaveTheme(TestThemes.fixture, mode = TestThemes.fixture.defaultLight, reduceMotion = reduceMotion, content = content)
}

/** [setWeaveContent] in [TestThemes.default], so this module's tests write `compose.setWeaveContent { … }`. */
internal fun ComposeContentTestRule.setWeaveContent(
    window: WeaveTestWidth = WeaveTestWidth.Phone,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
): Unit = setWeaveContent(TestThemes.default, window, reduceMotion, content)

/** [weaveRenderCheck] in every theme, so a demo or recipe test here writes `compose.weaveRenderCheck { … }`. */
internal fun ComposeContentTestRule.weaveRenderCheck(content: @Composable () -> Unit): Unit =
    weaveRenderCheck(TestThemes.all, content)

/** [weaveKeyboardFocusSnapshot] in every theme, so a focus test here writes `compose.weaveKeyboardFocusSnapshot(…)`. */
internal fun ComposeContentTestRule.weaveKeyboardFocusSnapshot(
    name: String,
    tag: String,
    content: @Composable () -> Unit,
): Unit = weaveKeyboardFocusSnapshot(name, tag, TestThemes.all, content)
