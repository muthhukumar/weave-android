package com.muthukumar.weave.components.internal

import androidx.compose.runtime.staticCompositionLocalOf
import com.muthukumar.weave.components.SelectionGroup

/** The single-choice group of the [WeaveChipRow] a chip sits in, if any. */
internal val LocalChipSelection = staticCompositionLocalOf<SelectionGroup?> { null }
