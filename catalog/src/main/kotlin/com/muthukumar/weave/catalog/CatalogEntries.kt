package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveDivider
import com.muthukumar.weave.components.WeaveImage
import com.muthukumar.weave.components.WeaveVisible
// weave:catalog-imports (newComponent adds imports above this line)

/** One component in the catalog app. */
internal class CatalogEntry(val name: String, val category: WeaveCategory, val content: @Composable () -> Unit)

/** Every Weave component. `./gradlew newComponent` adds entries; the Phase 4 browser is built on this list. */
internal val catalogEntries: List<CatalogEntry> = listOf(
    CatalogEntry("WeaveText", WeaveCategory.Text) { WeaveText("The quick brown fox", style = Weave.type.title) },
    CatalogEntry("WeaveIcon", WeaveCategory.Display) { WeaveIcon(Weave.icons.search, contentDescription = "Search") },
    CatalogEntry("WeaveDivider", WeaveCategory.Layout) { WeaveDivider() },
    CatalogEntry("WeaveImage", WeaveCategory.Display) {
        WeaveImage(rememberVectorPainter(Weave.icons.photo), contentDescription = null, Modifier.size(Weave.size.rowComfortable * 2))
    },
    CatalogEntry("WeaveVisible", WeaveCategory.Layout) { WeaveVisible("Shown while the value is set") { WeaveText(it) } },
    // weave:catalog-entries (newComponent adds entries above this line)
)
