package com.muthukumar.weave.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A short piece of code inside running text: mono type in the inline code ink on the inline code ground, on a
 * rounded indicator shape.
 *
 * @param text the code.
 * @param modifier applied to the chip.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@WeaveChanged("0.5.0", "Uses the codeInline and codeInlineGround colour roles, matching inline code in WeaveMarkdown")
@Composable
public fun WeaveInlineCode(text: String, modifier: Modifier = Modifier) {
    WeaveSurface(
        modifier,
        shape = Weave.shapes.indicator,
        ground = Weave.colors.codeInlineGround,
        contentColor = Weave.colors.codeInline,
    ) {
        WeaveText(text, Modifier.padding(horizontal = Weave.space.space1), style = Weave.type.mono, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveInlineCodePreview() {
    WeavePreview { WeaveInlineCode("./gradlew weaveCheck") }
}
