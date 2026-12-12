package com.muthukumar.weave

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * The resting track of anything that fills up: progress bars and rings, sliders, the empty part of a chart. At least
 * 1.25:1 on the page, on cards and on sheets in every mode. Dark modes use `border`; light ones `skeleton`, because a
 * light theme's border can be too faint on a tinted page (Quill).
 */
@Composable
@ReadOnlyComposable
public fun weaveTrackColor(): Color = if (Weave.mode.isDark) Weave.colors.border else Weave.colors.skeleton
