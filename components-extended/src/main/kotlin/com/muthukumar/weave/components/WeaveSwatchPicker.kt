package com.muthukumar.weave.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection

/** One option of a [WeaveSwatchPicker]: a name and the colours that preview it. */
@Immutable
public data class WeaveSwatch(val label: String, val colors: List<Color>)

/**
 * Cards that preview colour choices (themes, modes, accents): each shows its colours and name. An unselected
 * card has a hairline border; the chosen one sits inside a [Weave.stroke.emphasis] accent ring with a small gap
 * between ring and card (concentric corners), and nothing moves when the choice changes.
 *
 * @param swatches the options.
 * @param selected the chosen index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0", keywords = ["swatch", "colour", "theme", "picker", "palette"])
@Composable
public fun WeaveSwatchPicker(swatches: List<WeaveSwatch>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val shape = Weave.shapes.container
    val selection = rememberWeaveSelection(selected)
    WeaveEqualWidthRow(modifier.fillMaxWidth()) {
        WeaveForEach(swatches.withIndex().toList(), key = { it.index }) { (i, swatch) ->
            val isSelected = i == selected
            Box(Modifier.padding(Weave.space.space05)) {
                WeaveSurface(
                    action = WeaveAction.Select(isSelected, { onSelect(i) }, Role.RadioButton),
                    indication = WeaveIndication.NoRipple,
                    ground = { Color.Transparent },
                    modifier = Modifier.fillMaxWidth().testTag(swatchPickerTag(i)),
                    shape = shape,
                    contentColor = c.text,
                    border = { selection.color(i, on = c.accent, off = Color.Transparent) },
                    borderWidth = Weave.stroke.emphasis,
                    contentAlignment = Alignment.Center,
                    propagateMinConstraints = true,
                ) {
                    // Concentric with the outer ring: the inner radius is the outer radius less the gap.
                    WeaveSurface(
                        Modifier.fillMaxWidth().padding(Weave.space.space1),
                        shape = Weave.shapes.control,
                        ground = c.surface,
                        border = if (isSelected) Color.Transparent else c.border,
                        borderWidth = Dp.Hairline,
                        contentAlignment = Alignment.Center,
                        propagateMinConstraints = true,
                    ) {
                        Column(
                            Modifier.padding(Weave.space.space2),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                        ) {
                            Canvas(Modifier.fillMaxWidth().height(Weave.space.space10).clip(Weave.shapes.control)) {
                                val n = swatch.colors.size.coerceAtLeast(1)
                                val w = size.width / n
                                swatch.colors.forEachIndexed { k, color ->
                                    drawRect(color, Offset(k * w, 0f), size.copy(width = w))
                                }
                            }
                            WeaveText(swatch.label, style = Weave.type.caption, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The tag of one swatch's ring surface. */
internal fun swatchPickerTag(index: Int): String = "weave-swatch-$index"

@Preview
@Composable
private fun WeaveSwatchPickerPreview() {
    WeavePreview {
        WeaveSwatchPicker(
            listOf(WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)), WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent))),
            selected = 0,
            onSelect = {},
        )
    }
}
