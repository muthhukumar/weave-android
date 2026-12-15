package com.muthukumar.weave.components

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.relocation.BringIntoViewModifierNode
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A single-choice row of search scopes (for example "All", "Tasks 12", "Notes 3") that sits under a search field.
 * The chosen chip is lit; tapping it again does nothing.
 *
 * Give each scope's [label] and optional [count]; the count sits after the name as "Tasks 12" and a screen reader
 * reads it once as "Tasks, 12". A null count is left out, zero is shown. If [selected] is not in [scopes], no chip is
 * selected and nothing crashes. When [selected] changes from outside the component (the app picks a scope), the
 * chip is scrolled into view.
 *
 * Use it for the scopes above a search result list. Don't use it for saved filters that can be renamed or deleted —
 * use [WeaveSavedViews] instead.
 *
 * @param scopes the choices, in order.
 * @param selected the chosen scope, by value; may be absent.
 * @param onSelect called with the tapped scope when it is not already chosen.
 * @param label the visible name of a scope.
 * @param modifier applied to the chip row.
 * @param count the number shown after a scope's name, or null to show no number (zero is shown as "0").
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["search scopes", "filters", "chips", "single choice", "segments", "search"],
)
@Composable
public fun <T> WeaveSearchScopes(
    scopes: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    count: (T) -> Int? = { null },
) {
    val own = remember { OwnScroll() }
    WeaveChipRow(modifier.then(OwnScrollElement(own)), singleChoice = true) {
        scopes.forEachIndexed { index, scope ->
            key(index) {
                val bring = remember { BringIntoViewRequester() }
                val isSelected = scope == selected
                LaunchedEffect(isSelected) {
                    if (isSelected) own.only { bring.bringIntoView() }
                }
                WeaveChip(
                    text = label(scope),
                    selected = isSelected,
                    onClick = { if (!isSelected) onSelect(scope) },
                    modifier = Modifier.bringIntoViewRequester(bring).testTag("weave-scope-$index"),
                    count = count(scope),
                )
            }
        }
    }
}

/** Whether the row is scrolling to its own chosen chip just now. */
private class OwnScroll {
    var running = false

    suspend fun only(scroll: suspend () -> Unit) {
        running = true
        try {
            scroll()
        } finally {
            running = false
        }
    }
}

/**
 * Ends the row's own scrolling at the row: the chosen chip comes into view sideways, the page around it stays where the
 * person left it. What the focus asks for goes on to the page.
 */
private data class OwnScrollElement(val own: OwnScroll) : ModifierNodeElement<OwnScrollNode>() {
    override fun create(): OwnScrollNode = OwnScrollNode(own)

    override fun update(node: OwnScrollNode) {
        node.own = own
    }
}

private class OwnScrollNode(var own: OwnScroll) : Modifier.Node(), BringIntoViewModifierNode {
    override suspend fun bringIntoView(childCoordinates: LayoutCoordinates, boundsProvider: () -> Rect?) {
        if (own.running) return
        bringIntoView { boundsProvider()?.translate(requireLayoutCoordinates().localPositionOf(childCoordinates, Offset.Zero)) }
    }
}

@Preview
@Composable
private fun WeaveSearchScopesPreview() {
    WeavePreview {
        WeaveSearchScopes(
            scopes = listOf("All", "Tasks", "Notes"),
            selected = "Tasks",
            onSelect = {},
            label = { it },
            count = { if (it == "All") 24 else if (it == "Tasks") 12 else 3 },
        )
    }
}
