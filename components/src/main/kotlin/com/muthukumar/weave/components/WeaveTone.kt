package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.muthukumar.weave.Weave

/** The tone of a [WeaveBanner] or [WeaveBadge]. */
public enum class WeaveTone { Neutral, Accent, Info, Success, Warning, Danger }

/** A tone's two colours: the tinted [ground] and the [content] (text, icon) drawn on it. */
@Immutable
public data class WeaveToneColors(val ground: Color, val content: Color)

/** This tone's ground and content colours in the current theme (banners, badges, status rows). */
@Composable
@ReadOnlyComposable
public fun WeaveTone.colors(): WeaveToneColors {
    val c = Weave.colors
    return when (this) {
        WeaveTone.Neutral -> WeaveToneColors(c.surfaceRaised, c.textSecondary)
        WeaveTone.Accent -> WeaveToneColors(c.accentSubtle, c.accentText)
        WeaveTone.Info -> WeaveToneColors(c.infoSubtle, c.info)
        WeaveTone.Success -> WeaveToneColors(c.successSubtle, c.success)
        WeaveTone.Warning -> WeaveToneColors(c.warningSubtle, c.warning)
        WeaveTone.Danger -> WeaveToneColors(c.dangerSubtle, c.danger)
    }
}
