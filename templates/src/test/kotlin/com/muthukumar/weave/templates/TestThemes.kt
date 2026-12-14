package com.muthukumar.weave.templates

import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.theme.tide.TideTheme
// weave:theme-imports (newTheme adds imports above this line)

/** Every Weave theme; template screenshots cover all of them. */
internal object TestThemes {
    val all: List<WeaveThemeDefinition> = listOf(
        NorthstarTheme.definition,
        TideTheme.definition,
        QuillTheme.definition,
        // weave:themes (newTheme adds themes above this line)
    )
}
