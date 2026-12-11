package com.muthukumar.weave

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/** Where an item sits in a [WeaveGroupLayout]. */
public enum class WeaveGroupPosition { Single, Top, Middle, Bottom }

/** What separates the items of a [WeaveGroupLayout]. */
public enum class WeaveGroupSeparator {
    /** A thin gap of the ground behind the group: each item is its own card (iOS-style settings). */
    Gap,

    /** One continuous card with a hairline `divider` between items. */
    Divider,
}

/** The position of the item being composed in a [WeaveGroupLayout]; null outside a group. */
public val LocalGroupPosition: ProvidableCompositionLocal<WeaveGroupPosition?> = staticCompositionLocalOf { null }

/** Declares a [WeaveGroupLayout]'s items. Conditional items are fine: positions follow what is declared. */
public interface WeaveGroupScope {
    /** One item; [key] keeps its state when items before it come and go. */
    public fun item(key: Any? = null, content: @Composable () -> Unit)
}

private class GroupItems : WeaveGroupScope {
    val items = mutableListOf<Pair<Any?, @Composable () -> Unit>>()
    override fun item(key: Any?, content: @Composable () -> Unit) {
        items += key to content
    }
}

/**
 * Grouped items (settings rows, grouped cards) on the theme's surface. The group clips its outer corners
 * once (`Weave.shapes.container`) and draws its separators itself; each item draws square
 * ([weaveItemShape]), transparent, and knows its [LocalGroupPosition].
 *
 * @param modifier applied to the group.
 * @param separator a gap between items, or hairline dividers.
 * @param dividerInset start inset of dividers (e.g. to line up with the text after a leading icon); 0 is full width.
 * @param content the items: `item { WeaveListRow(…) }`.
 */
@Composable
public fun WeaveGroupLayout(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator = WeaveGroupSeparator.Gap,
    dividerInset: Dp = Dp(0f),
    content: WeaveGroupScope.() -> Unit,
) {
    val items = GroupItems().apply(content).items
    val colors = Weave.colors
    val hairline = with(LocalDensity.current) { 1f.toDp() }
    val gap = Weave.space.space05
    Column(modifier.fillMaxWidth().clip(Weave.shapes.container)) {
        items.forEachIndexed { i, (k, itemContent) ->
            key(k ?: i) {
                if (i > 0) {
                    when (separator) {
                        WeaveGroupSeparator.Gap -> Spacer(Modifier.height(gap))
                        WeaveGroupSeparator.Divider -> Box(Modifier.fillMaxWidth().background(colors.surface)) {
                            Spacer(Modifier.padding(start = dividerInset).fillMaxWidth().height(hairline).background(colors.divider))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().background(colors.surface)) {
                    CompositionLocalProvider(LocalGroupPosition provides position(i, items.size)) { itemContent() }
                }
            }
        }
    }
}

private fun position(index: Int, count: Int): WeaveGroupPosition = when {
    count == 1 -> WeaveGroupPosition.Single
    index == 0 -> WeaveGroupPosition.Top
    index == count - 1 -> WeaveGroupPosition.Bottom
    else -> WeaveGroupPosition.Middle
}

/**
 * The shape an item draws its ground and ripple in: square inside a [WeaveGroupLayout] (the group rounds the
 * outer corners), [standalone] outside one.
 */
@Composable
@ReadOnlyComposable
public fun weaveItemShape(standalone: Shape = Weave.shapes.control): Shape =
    if (LocalGroupPosition.current != null) RectangleShape else standalone
