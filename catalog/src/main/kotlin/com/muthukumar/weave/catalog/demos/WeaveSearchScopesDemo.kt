package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSearchScopes
import com.muthukumar.weave.components.WeaveText

private val demoScopeCounts: Map<String, Int?> = mapOf(
    "All" to 24,
    "Tasks" to 12,
    "Notes" to 3,
)

/** The catalog demo of [WeaveSearchScopes]: one row with counts and one without. */
@Composable
internal fun WeaveSearchScopesDemo() {
    var picked by remember { mutableStateOf("Tasks") }
    var plain by remember { mutableStateOf("All") }
    DemoColumn {
        DemoSection("With counts") {
            WeaveSearchScopes(
                scopes = listOf("All", "Tasks", "Notes"),
                selected = picked,
                onSelect = { picked = it },
                label = { it },
                count = { demoScopeCounts[it] },
            )
            WeaveText("Selected: $picked", style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
        DemoSection("Without counts") {
            WeaveSearchScopes(
                scopes = listOf("All", "Tasks", "Notes"),
                selected = plain,
                onSelect = { plain = it },
                label = { it },
            )
            WeaveText("Selected: $plain", style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
    }
}
