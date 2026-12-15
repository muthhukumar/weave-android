package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveProgressBar
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.templates.WeaveStatusKind
import com.muthukumar.weave.templates.WeaveStatusScreen
import java.time.Instant

/**
 * Recipe: a gallery stepping through every [WeaveStatusKind] with the Previous and Next kind buttons above
 * the screen. The primary button steps the gallery forward; Back returns to the first kind, and the Error
 * page's secondary button ("Work offline") jumps to Offline.
 *
 * Rates are Indian sample data: the Error details name an api.saanvi.in host and the phone 98765 43210, and
 * the QuotaReached usage slot is a [WeaveProgressBar] at 92 % with "₹4,600 of ₹5,000 used". Arriving at
 * RateLimited starts a real countdown of [rateLimitMillis]; tests pass a short value (or 0) to shorten it.
 * Titles, messages and primary labels are the template's defaults, so the gallery shows them as an app
 * that passes nothing would.
 */
@Composable
internal fun WeaveStatusScreenRecipe(rateLimitMillis: Long = 30_000L) {
    val kinds = WeaveStatusKind.entries
    var index by rememberSaveable { mutableIntStateOf(0) }
    val kind = kinds[index % kinds.size]
    val retryAt = remember(kind) {
        if (kind == WeaveStatusKind.RateLimited) Instant.now().plusMillis(rateLimitMillis) else null
    }

    fun goTo(next: WeaveStatusKind) {
        index = kinds.indexOf(next)
    }

    Column(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space1),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveButton(
                    text = "Previous",
                    onClick = { index = (index - 1 + kinds.size) % kinds.size },
                    kind = WeaveButtonKind.Text,
                )
                WeaveText(
                    text = kind.name + " · " + (index % kinds.size + 1) + " of " + kinds.size,
                    style = Weave.type.label,
                    color = Weave.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                WeaveButton(
                    text = "Next kind",
                    onClick = { index = (index + 1) % kinds.size },
                    kind = WeaveButtonKind.Text,
                )
            }
        }
        WeaveStatusScreen(
            kind = kind,
            modifier = Modifier.fillMaxWidth().weight(1f),
            details = if (kind == WeaveStatusKind.Error) {
                "UnknownHostException: api.saanvi.in · GET /tasks · 98765 43210"
            } else {
                null
            },
            onPrimary = { index = (index + 1) % kinds.size },
            secondaryText = if (kind == WeaveStatusKind.Error) "Work offline" else null,
            onSecondary = if (kind == WeaveStatusKind.Error) ({ goTo(WeaveStatusKind.Offline) }) else null,
            onBack = { index = 0 },
            retryAt = retryAt,
            usage = if (kind == WeaveStatusKind.QuotaReached) {
                {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveProgressBar(0.92f, label = "Monthly usage", showValue = true)
                        WeaveText(
                            text = "₹4,600 of ₹5,000 used · resets 1 Jan",
                            modifier = Modifier.fillMaxWidth(),
                            style = Weave.type.caption,
                            color = Weave.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}