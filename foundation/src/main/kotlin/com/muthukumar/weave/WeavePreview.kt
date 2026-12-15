package com.muthukumar.weave

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.muthukumar.weave.preview.TemplateTheme

/**
 * Wraps a Weave component's `@Preview` in Weave's neutral template theme, on its background. Weave's own
 * previews use this; an app previews its screens in its own theme (e.g. `NorthstarTheme { }`).
 *
 * @param dark true renders the theme's dark mode.
 * @param window a window to lay the preview out for, when the component adapts to it: pass
 *   `WeaveWindow(WeaveWidthClass.Expanded, WeaveHeightClass.Medium, 1280.dp, 800.dp, pointer = false, keyboard = false)`
 *   to preview a tablet. Null previews the window the preview actually has.
 * @param content the component to preview.
 */
@Composable
public fun WeavePreview(dark: Boolean = false, window: WeaveWindow? = null, content: @Composable () -> Unit) {
    val mode = if (dark) TemplateTheme.definition.defaultDark else TemplateTheme.definition.defaultLight
    val panel: @Composable () -> Unit = {
        Box(Modifier.background(Weave.colors.background).padding(Weave.space.space4)) { content() }
    }
    CompositionLocalProvider(LocalForcedWeaveWindow provides window) {
        WeaveTheme(TemplateTheme.definition, mode = mode, reduceMotion = true, content = panel)
    }
}
