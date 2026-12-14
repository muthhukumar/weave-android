package com.muthukumar.weave.components.internal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.muthukumar.weave.components.SelectionGroup

/** The single-owner selection shared by the [WeaveMenuItem]s of one open [WeaveMenu]. */
internal val LocalMenuSelection = staticCompositionLocalOf<SelectionGroup?> { null }
