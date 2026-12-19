package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * The floating main action of a screen ("New task"). With [text] it is extended: icon and label.
 * Lifted with a shadow when the theme uses shadows. Pressing scales the whole control to 0.90 on the bouncy spring.
 * It is 56dp high with a 24dp icon, also when extended, and is not part of the button height scale.
 *
 * @param icon a role from `Weave.icons`, usually `add`.
 * @param contentDescription what it does, for screen readers.
 * @param onClick called on tap.
 * @param modifier applied to the button; place it with the screen's layout.
 * @param text an optional label; showing or hiding it expands or collapses the button.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@WeaveChanged("0.3.0", "Presses scale the whole FAB to 0.90 on the bouncy spring.")
@Composable
public fun WeaveFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    WeaveSurface(
        WeaveAction.Click(onClick, label = contentDescription),
        WeaveIndication.PressScale,
        modifier.heightIn(min = Weave.space.space14),
        shape = Weave.shapes.container,
        ground = Weave.colors.primary,
        contentColor = Weave.colors.onPrimary,
        lift = WeaveLift.Floating,
        contentAlignment = Alignment.Center,
        pressScale = 0.90f,
    ) {
        Row(
            Modifier.padding(horizontal = Weave.space.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            // Screen readers hear the label when there is one, so the icon is then decorative (not visual).
            val iconDescription = contentDescription.takeIf { text == null }
            WeaveIcon(icon, iconDescription, size = Weave.size.iconLg)
            WeaveVisible(text) { WeaveText(it, style = Weave.type.label, maxLines = 1) }
        }
    }
}

@Preview
@Composable
private fun WeaveFabPreview() {
    WeavePreview { WeaveFab(Weave.icons.add, "New task", onClick = {}, text = "New task") }
}
