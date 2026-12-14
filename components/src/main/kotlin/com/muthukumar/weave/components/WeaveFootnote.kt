package com.muthukumar.weave.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * Small explanatory text under a group ("Notifications are delivered at most once an hour.").
 *
 * @param text the note.
 * @param modifier applied to the text.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveFootnote(text: String, modifier: Modifier = Modifier) {
    WeaveText(
        text,
        modifier.fillMaxWidth().padding(horizontal = Weave.space.space4, vertical = Weave.space.space2),
        style = Weave.type.caption,
        color = Weave.colors.textTertiary,
    )
}

@Preview
@Composable
private fun WeaveFootnotePreview() {
    WeavePreview { WeaveFootnote("Notifications are delivered at most once an hour.") }
}
