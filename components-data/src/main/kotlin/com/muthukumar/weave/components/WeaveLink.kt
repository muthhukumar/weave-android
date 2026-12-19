package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import kotlin.math.roundToInt

/**
 * Tappable text in the accent text colour, underlined: "Learn more", a web address, an external link. Only for text
 * that opens something to read. An action ("Add", "Save", "See all") is a `WeaveButton(kind = WeaveButtonKind.Text)`.
 * The visible text starts at the column edge like the text around it, while the press wash keeps a little room
 * around it and the touch target stays 48 dp high.
 *
 * @param text the link text.
 * @param onClick called on tap (open the URL or screen).
 * @param modifier applied to the link; it keeps the touch target height.
 * @param external true adds a trailing external-link icon.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Visible text lines up with the column edge; the press wash bleeds around it while the touch target stays 48dp",
)
@Composable
public fun WeaveLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, external: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val bleed = Weave.space.space1
    val bleedPx = with(LocalDensity.current) { bleed.toPx() }
    Box(
        modifier
            .sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin)
            .weaveInteractive(WeaveAction.Click(onClick), source),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                val reported = (placeable.width - 2f * bleedPx).coerceAtLeast(0f).roundToInt()
                layout(reported, placeable.height) {
                    placeable.place(-bleedPx.roundToInt(), 0)
                }
            },
        ) {
            WeaveSurface(
                shape = Weave.shapes.indicator,
                contentColor = Weave.colors.accentText,
                interaction = remember(source) { WeaveInteraction(source, WeaveIndication.TonalRipple) },
            ) {
                Row(
                    Modifier.padding(horizontal = bleed, vertical = Weave.space.space1),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
                ) {
                    WeaveText(text, style = Weave.type.label.copy(textDecoration = TextDecoration.Underline))
                    WeaveVisible(Weave.icons.external.takeIf { external }) {
                        WeaveIcon(it, null, size = Weave.size.iconSm)
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveLinkPreview() {
    WeavePreview { WeaveLink("Learn more", onClick = {}, external = true) }
}
