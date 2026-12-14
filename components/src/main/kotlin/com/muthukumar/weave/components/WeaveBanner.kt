package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A short message across the top of a screen or section ("You're offline"). Tinted by [tone], with an
 * optional action and close button.
 *
 * @param message the message, one or two sentences.
 * @param modifier applied to the banner.
 * @param tone the colour of the message.
 * @param title an optional bold first line.
 * @param actionText an action label, shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param onDismiss shows a close button when given.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: WeaveTone = WeaveTone.Info,
    title: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    val (ground, ink) = tone.colors()
    WeaveSurface(modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = ground) {
        Row(
            Modifier.fillMaxWidth().padding(Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            val icon = when (tone) {
                WeaveTone.Success -> Weave.icons.check
                WeaveTone.Warning, WeaveTone.Danger -> Weave.icons.warning
                else -> Weave.icons.info
            }
            WeaveIcon(icon, contentDescription = null, tint = ink)
            Column(Modifier.weight(1f)) {
                WeaveVisible(title) { WeaveText(it, style = Weave.type.bodyStrong) }
                WeaveText(message, style = Weave.type.callout)
            }
            val action = if (actionText != null && onAction != null) actionText to onAction else null
            WeaveVisible(action) { (text, click) -> WeaveButton(text, click, kind = WeaveButtonKind.Text) }
            WeaveVisible(onDismiss) { WeaveIconButton(Weave.icons.close, "Dismiss", it, ground = false, tint = Weave.colors.textSecondary) }
        }
    }
}

@Preview
@Composable
private fun WeaveBannerPreview() {
    WeavePreview { WeaveBanner("You're offline. Changes sync when you reconnect.", tone = WeaveTone.Warning) }
}
