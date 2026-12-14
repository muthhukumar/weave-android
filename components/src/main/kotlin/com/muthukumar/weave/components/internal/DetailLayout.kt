package com.muthukumar.weave.components.internal

import androidx.compose.runtime.staticCompositionLocalOf
import com.muthukumar.weave.components.WeaveDetailLayout

/** The layout of the [WeaveDetailGroup] a [WeaveDetailRow] sits in; Stacked outside a group. */
internal val LocalWeaveDetailLayout = staticCompositionLocalOf { WeaveDetailLayout.Stacked }
