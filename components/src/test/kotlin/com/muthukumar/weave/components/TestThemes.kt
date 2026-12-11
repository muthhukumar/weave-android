package com.muthukumar.weave.components

import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.parcel.ParcelTheme
import com.muthukumar.weave.theme.tide.TideTheme
import com.muthukumar.weave.theme.quill.QuillTheme
// weave:theme-imports (newTheme adds imports above this line)

/** Every Weave theme; component screenshots cover all of them. */
internal object TestThemes {
    val all: List<WeaveThemeDefinition> = listOf(
        NorthstarTheme.definition,
        TideTheme.definition,
        ParcelTheme.definition,
        QuillTheme.definition,
        // weave:themes (newTheme adds themes above this line)
    )
}
