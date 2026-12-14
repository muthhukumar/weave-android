package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A field-shaped button showing the current choice and a chevron; tapping it opens a [WeaveMenu] (with
 * `matchAnchorWidth = true`, in the same `Box`) or [WeaveOptionSheet] that the caller shows.
 *
 * @param value the current choice, or null for none.
 * @param onClick open the choices.
 * @param modifier applied to the field.
 * @param label a label above the field.
 * @param placeholder shown when [value] is null.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveDropdownField(
    value: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "Choose",
) {
    val c = Weave.colors
    val motion = Weave.motion
    val shape = Weave.shapes.control
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
        WeaveVisible(label) { WeaveText(it, style = Weave.type.label, color = c.textSecondary) }
        WeaveSurface(
            WeaveAction.Click(onClick),
            WeaveIndication.TonalRipple,
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
            shape = shape,
            ground = c.surface,
            contentColor = c.text,
            border = c.border,
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The text and its ink come from the value being shown, so the one fading out keeps its own.
                AnimatedContent(value, Modifier.weight(1f), transitionSpec = { motion.fadeThrough() }, contentAlignment = Alignment.CenterStart, label = "weave-dropdown") { shown ->
                    WeaveText(shown ?: placeholder, color = if (shown == null) c.textTertiary else c.text, maxLines = 1)
                }
                WeaveIcon(Weave.icons.chevronDown, contentDescription = null, Modifier.testTag(DROPDOWN_CHEVRON_TAG), tint = c.textSecondary, size = Weave.size.iconSm)
            }
        }
    }
}

/** Test tag of the chevron of [WeaveDropdownField]. */
internal const val DROPDOWN_CHEVRON_TAG = "weave-dropdown-chevron"

@Preview
@Composable
private fun WeaveDropdownFieldPreview() {
    WeavePreview { WeaveDropdownField("Weekly", onClick = {}, label = "Repeat") }
}
