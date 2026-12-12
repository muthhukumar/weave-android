package com.muthukumar.weave

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * The resting track of anything that fills up: progress bars and rings, sliders, the empty part of a chart. In a light
 * mode a raised surface is clear enough; in a dark one it nearly merges with the page, so the track takes the border
 * colour.
 */
@Composable
@ReadOnlyComposable
public fun weaveTrackColor(): Color = if (Weave.mode.isDark) Weave.colors.border else Weave.colors.surfaceRaised
