package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * The message shown where a list or screen has nothing yet: an icon, a title, a line of help and an
 * optional action ("No tasks yet · Add a task").
 *
 * @param title what is empty, in a few words.
 * @param modifier applied to the column; it centres its content.
 * @param message one sentence on what to do next.
 * @param icon an icon from `Weave.icons`.
 * @param actionText the action button's label; shown with [onAction].
 * @param onAction called when the action is tapped.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(Weave.space.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
    ) {
        WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textTertiary, size = Weave.size.iconLg) }
        WeaveText(title, style = Weave.type.title, textAlign = TextAlign.Center)
        WeaveVisible(message) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary, textAlign = TextAlign.Center) }
        val action = if (actionText != null && onAction != null) actionText to onAction else null
        WeaveVisible(action) { (text, click) -> WeaveButton(text, click, Modifier.padding(top = Weave.space.space2), kind = WeaveButtonKind.Tonal) }
    }
}

@Preview
@Composable
private fun WeaveEmptyStatePreview() {
    WeavePreview { WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check, actionText = "Add a task", onAction = {}) }
}
