package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * Tappable text in the accent text colour, underlined: "Learn more", a web address, an external link. Only for text
 * that opens something to read. An action ("Add", "Save", "See all") is a `WeaveButton(kind = WeaveButtonKind.Text)`.
 *
 * @param text the link text.
 * @param onClick called on tap (open the URL or screen).
 * @param modifier applied to the link; it keeps the touch target height.
 * @param external true adds a trailing external-link icon.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, external: Boolean = false) {
    WeaveSurface(WeaveAction.Click(onClick), WeaveIndication.TonalRipple, modifier, shape = Weave.shapes.indicator, contentColor = Weave.colors.accentText) {
        Row(
            Modifier.padding(horizontal = Weave.space.space1, vertical = Weave.space.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveText(text, style = Weave.type.label.copy(textDecoration = TextDecoration.Underline))
            WeaveVisible(Weave.icons.external.takeIf { external }) { WeaveIcon(it, null, size = Weave.size.iconSm) }
        }
    }
}

@Preview
@Composable
private fun WeaveLinkPreview() {
    WeavePreview { WeaveLink("Learn more", onClick = {}, external = true) }
}
