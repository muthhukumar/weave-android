package com.muthukumar.weave

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * The ink content draws in: the theme's `text` at the root; a [WeaveSurface] provides its own content colour.
 * Read it with `Weave.contentColor`. Weave's own, not Material's `LocalContentColor`.
 */
public val LocalWeaveContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Unspecified }

/** The text style content inherits: `type.body` at the root; a [WeaveSurface] may set another. Read it with `Weave.textStyle`. */
public val LocalWeaveTextStyle: ProvidableCompositionLocal<TextStyle> = compositionLocalOf { TextStyle.Default }
