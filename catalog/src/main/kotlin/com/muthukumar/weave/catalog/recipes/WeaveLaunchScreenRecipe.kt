package com.muthukumar.weave.catalog.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.templates.WeaveLaunchScreen
import com.muthukumar.weave.weaveHeading
import kotlinx.coroutines.delay

/** The recipe's fake cold-start loading time; a real app sets `ready` when its first data is ready. */
internal const val LAUNCH_LOAD_MILLIS = 1_200L

/**
 * Recipe: a branded launch hand-off for Seva, a household budget app. The brand sits centred on the theme
 * background while the recipe's fake loading timer runs, then cross-fades to a simple warm home greeting. The
 * loading time lives here in the recipe, never in the template.
 */
@Composable
internal fun WeaveLaunchScreenRecipe() {
    var ready by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LAUNCH_LOAD_MILLIS)
        ready = true
    }
    WeaveLaunchScreen(
        ready = ready,
        brand = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Weave.space.space4),
            ) {
                WeaveSurface(
                    Modifier.size(Weave.size.avatarXl),
                    shape = Weave.shapes.control,
                    ground = Weave.colors.accentSubtle,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveIcon(
                        Weave.icons.wallet,
                        contentDescription = null,
                        tint = Weave.colors.accent,
                        size = Weave.size.iconXl,
                    )
                }
                WeaveText("Seva", style = Weave.type.display)
            }
        },
        content = {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space4),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                WeaveText(
                    "Good morning, Ananya",
                    Modifier.weaveHeading(),
                    style = Weave.type.headline,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(Weave.space.space2))
                WeaveText(
                    "₹18,500 left to spend this month.",
                    style = Weave.type.body,
                    color = Weave.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        },
    )
}
