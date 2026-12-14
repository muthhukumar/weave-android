package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveLiveRegion

/**
 * A short message across the top of a screen or section ("You're offline"). Tinted by [tone], with an optional
 * action and close button.
 *
 * The title and the message are drawn in the tone's own ink, which reads at 4.5:1 on its ground in every theme and
 * mode; the message is a polite live region, so a screen reader says it once when the banner appears or its words
 * change, and never just because the screen recomposed. The leading icon sits on the message's first line, so a
 * wrapped message still starts beside it; an action or a close button opening or closing opens its place sideways
 * instead of jumping.
 *
 * @param message the message, one or two sentences; it is announced when it appears or changes.
 * @param modifier applied to the banner.
 * @param tone the colour of the message.
 * @param title an optional bold first line.
 * @param actionText an action label, shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param onDismiss shows a close button when given.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["banner", "notice", "offline", "inline message", "alert"])
@WeaveChanged("0.2.0", "Tone ink on the tinted ground, a live-region message, and an icon on the first line")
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
    val space = Weave.space
    val firstStyle = if (title != null) Weave.type.bodyStrong else Weave.type.callout
    val line = with(LocalDensity.current) {
        val measure = if (firstStyle.lineHeight.isSp) firstStyle.lineHeight else firstStyle.fontSize
        measure.toDp()
    }
    val action = if (actionText != null && onAction != null) actionText to onAction else null
    WeaveSurface(modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = ground, contentColor = ink) {
        Row(
            Modifier.fillMaxWidth().padding(space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(space.space3),
        ) {
            val icon = when (tone) {
                WeaveTone.Success -> Weave.icons.check
                WeaveTone.Warning, WeaveTone.Danger -> Weave.icons.warning
                else -> Weave.icons.info
            }
            // Centres on the first line of text, so a wrapped message still starts beside the icon.
            Box(Modifier.align(Alignment.Top).heightIn(min = line), contentAlignment = Alignment.Center) {
                WeaveIcon(icon, contentDescription = null, tint = ink)
            }
            Column(Modifier.weight(1f)) {
                WeaveVisible(title) { WeaveText(it, style = Weave.type.bodyStrong) }
                WeaveText(message, Modifier.weaveLiveRegion(), style = Weave.type.callout)
            }
            WeaveRowSlot(action) { (text, click) -> WeaveButton(text, click, kind = WeaveButtonKind.Text) }
            WeaveRowSlot(onDismiss) { dismiss ->
                WeaveIconButton(Weave.icons.close, "Dismiss", dismiss, ground = false, tint = ink)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveBannerPreview() {
    WeavePreview { WeaveBanner("You're offline. Changes sync when you reconnect.", tone = WeaveTone.Warning) }
}
