package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveImage]. */
@Composable
internal fun WeaveImageDemo() {
    WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.rowComfortable * 2), tint = Weave.colors.textTertiary)
}
