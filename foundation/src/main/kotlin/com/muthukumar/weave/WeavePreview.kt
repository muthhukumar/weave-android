package com.muthukumar.weave

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.preview.TemplateTheme

/**
 * Wraps a Weave component's `@Preview` in Weave's neutral template theme, on its background. Weave's own
 * previews use this; an app previews its screens in its own theme (e.g. `NorthstarTheme { }`).
 */
@Composable
public fun WeavePreview(dark: Boolean = false, content: @Composable () -> Unit) {
    val mode = if (dark) TemplateTheme.definition.defaultDark else TemplateTheme.definition.defaultLight
    WeaveTheme(TemplateTheme.definition, mode = mode, reduceMotion = true) {
        Box(Modifier.background(Weave.colors.background).padding(Weave.space.space4)) { content() }
    }
}
