package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview

/** One point of a [WeaveOnboardingPage]. */
@Immutable
public data class WeaveBullet(val icon: ImageVector, val text: String)

/**
 * A full-screen onboarding or "what's new" page: an illustration, a large title, a few icon bullets
 * and a full-width call to action at the bottom.
 *
 * @param title the page title.
 * @param actionText the call to action's label.
 * @param onAction called by the call to action.
 * @param modifier applied to the page.
 * @param bullets the points, two to four.
 * @param illustration an optional picture at the top.
 * @param secondaryText an optional second, quieter action ("Not now").
 * @param onSecondary called by the second action.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveOnboardingPage(
    title: String,
    actionText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    bullets: List<WeaveBullet> = emptyList(),
    illustration: (@Composable () -> Unit)? = null,
    secondaryText: String? = null,
    onSecondary: () -> Unit = {},
) {
    Column(modifier.fillMaxSize().navigationBarsPadding().padding(Weave.space.screenGutter)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Weave.space.space5, Alignment.CenterVertically)) {
            WeaveVisible(illustration, Modifier.fillMaxWidth()) { it() }
            WeaveText(title, style = Weave.type.display)
            WeaveForEach(bullets, key = { it.text }) { b ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    WeaveIconTile(b.icon)
                    WeaveText(b.text, Modifier.weight(1f), color = Weave.colors.textSecondary)
                }
            }
        }
        WeaveButton(actionText, onAction, fullWidth = true, size = WeaveButtonSize.Large)
        WeaveVisible(secondaryText) {
            WeaveButton(
                it,
                onSecondary,
                Modifier.padding(top = Weave.space.space2),
                kind = WeaveButtonKind.Text,
                fullWidth = true,
                size = WeaveButtonSize.Large,
            )
        }
    }
}

@Preview
@Composable
private fun WeaveOnboardingPagePreview() {
    WeavePreview {
        WeaveOnboardingPage(
            "Plan your day",
            actionText = "Get started",
            onAction = {},
            bullets = listOf(WeaveBullet(Weave.icons.calendar, "See today at a glance"), WeaveBullet(Weave.icons.clock, "Reminders that fit")),
        )
    }
}
