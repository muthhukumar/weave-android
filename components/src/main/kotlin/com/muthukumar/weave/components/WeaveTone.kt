package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveStatus

/** The tone of a [WeaveBanner] or [WeaveBadge]. */
public enum class WeaveTone { Neutral, Accent, Info, Success, Warning, Danger }

/** A tone's two colours: the tinted [ground] and the [content] (text, icon) drawn on it. */
@Immutable
public data class WeaveToneColors(val ground: Color, val content: Color)

/**
 * This tone's ground and content colours in the current theme (banners, badges, status rows).
 *
 * [WeaveToneColors.ground] is the tinted ground; [WeaveToneColors.content] is the `*Text` ink, which reads at
 * 4.5:1 on that ground and on every surface. A solid fill (a count badge, a swipe action) uses the status
 * colour itself, with [contentOn][com.muthukumar.weave.contentOn] as its ink.
 */
@Composable
@ReadOnlyComposable
public fun WeaveTone.colors(): WeaveToneColors {
    val c = Weave.colors
    return when (this) {
        WeaveTone.Neutral -> WeaveToneColors(c.surfaceRaised, c.textSecondary)
        WeaveTone.Accent -> WeaveToneColors(c.accentSubtle, c.accentText)
        WeaveTone.Info -> WeaveToneColors(c.infoSubtle, c.infoText)
        WeaveTone.Success -> WeaveToneColors(c.successSubtle, c.successText)
        WeaveTone.Warning -> WeaveToneColors(c.warningSubtle, c.warningText)
        WeaveTone.Danger -> WeaveToneColors(c.dangerSubtle, c.dangerText)
    }
}

/**
 * The status's tone: idle and cancelled are neutral, pending and running informational, done a success, warning
 * and blocked a warning, failed a danger. Word, icon and tone always agree, so a status row never says "Failed"
 * in grey.
 *
 * It lives here rather than beside [WeaveStatus] because a tone is a component colour pair and foundation cannot
 * depend on components.
 */
public val WeaveStatus.tone: WeaveTone
    get() = when (this) {
        WeaveStatus.Idle, WeaveStatus.Cancelled -> WeaveTone.Neutral
        WeaveStatus.Pending, WeaveStatus.Running -> WeaveTone.Info
        WeaveStatus.Success -> WeaveTone.Success
        WeaveStatus.Warning, WeaveStatus.Blocked -> WeaveTone.Warning
        WeaveStatus.Failed -> WeaveTone.Danger
    }

/** The tone's strong fill: the status colour itself (neutral fills with `text`, accent with `accent`). */
@Composable
@ReadOnlyComposable
internal fun WeaveTone.fill(): Color {
    val c = Weave.colors
    return when (this) {
        WeaveTone.Neutral -> c.text
        WeaveTone.Accent -> c.accent
        WeaveTone.Info -> c.info
        WeaveTone.Success -> c.success
        WeaveTone.Warning -> c.warning
        WeaveTone.Danger -> c.danger
    }
}
