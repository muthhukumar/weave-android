package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * The rounded-top content panel that sits inside an app's shell (under a top bar, over the background),
 * as in a tonal theme. Content scrolls inside it.
 *
 * @param modifier applied to the panel.
 * @param content the panel's content.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveCanvas(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    // The sheet's large radius on all four corners (the sheet shape itself rounds only the top).
    val sheet = Weave.shapes.sheet
    val shape = sheet.copy(bottomStart = sheet.topStart, bottomEnd = sheet.topEnd)
    WeaveSurface(modifier.fillMaxWidth(), shape = shape, ground = Weave.colors.surface, propagateMinConstraints = true) {
        Column(content = content)
    }
}

@Preview
@Composable
private fun WeaveCanvasPreview() {
    WeavePreview { WeaveCanvas { WeaveText("Panel content", Modifier.padding(Weave.space.space4)) } }
}
