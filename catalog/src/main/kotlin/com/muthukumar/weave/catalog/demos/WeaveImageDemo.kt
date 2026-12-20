package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveImage

/** The catalog demo of [WeaveImage]: a tinted vector, loaded and still loading. */
@Composable
internal fun WeaveImageDemo() {
    val size = Weave.size.rowComfortable * 2
    val painter = rememberVectorPainter(Weave.icons.photo)
    val tint = Weave.colors.textTertiary
    DemoColumn {
        DemoSection("Loaded") {
            WeaveImage(painter, contentDescription = null, Modifier.size(size), tint = tint)
        }
        DemoSection("Loading") {
            WeaveImage(painter, contentDescription = null, Modifier.size(size), loaded = false, tint = tint)
        }
    }
}