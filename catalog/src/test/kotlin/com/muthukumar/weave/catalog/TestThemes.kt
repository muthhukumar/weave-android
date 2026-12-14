package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveRenderCheck
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.theme.tide.TideTheme
// weave:theme-imports (newTheme adds imports above this line)

/** Every Weave theme; demo and recipe tests render in all of them. */
internal object TestThemes {
    /** The theme a test gets when it names none: Northstar. */
    val default: WeaveThemeDefinition = NorthstarTheme.definition

    val all: List<WeaveThemeDefinition> = listOf(
        NorthstarTheme.definition,
        TideTheme.definition,
        QuillTheme.definition,
        // weave:themes (newTheme adds themes above this line)
    )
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
