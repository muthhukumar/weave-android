package com.muthukumar.weave.catalog

import androidx.compose.runtime.Composable
import com.muthukumar.weave.WeaveCategory
// weave:catalog-imports (newComponent adds imports above this line)

/** One component in the catalog app. */
internal class CatalogEntry(val name: String, val category: WeaveCategory, val content: @Composable () -> Unit)

/** Every Weave component. `./gradlew newComponent` adds entries; the Phase 4 browser is built on this list. */
internal val catalogEntries: List<CatalogEntry> = listOf(
    // weave:catalog-entries (newComponent adds entries above this line)
)
