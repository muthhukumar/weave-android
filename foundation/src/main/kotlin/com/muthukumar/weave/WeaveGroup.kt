package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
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

    /**
     * An item that comes and goes with [visible] (a row shown only while a switch is on): it and the
     * separator above it expand and collapse together with `Weave.motion.expandCollapse()`, instead of
     * popping in. Give it a [key] when items before it are conditional too.
     */
    public fun animatedItem(visible: Boolean, key: Any? = null, content: @Composable () -> Unit) {
        if (visible) item(key, content)
    }
}

private class GroupItem(val key: Any?, val visible: Boolean?, val content: @Composable () -> Unit)

private class GroupItems : WeaveGroupScope {
    val items = mutableListOf<GroupItem>()
    override fun item(key: Any?, content: @Composable () -> Unit) {
        items += GroupItem(key, null, content)
    }
    override fun animatedItem(visible: Boolean, key: Any?, content: @Composable () -> Unit) {
        items += GroupItem(key, visible, content)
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
    val (enter, exit) = Weave.motion.expandCollapse()
    // Positions count the items that are (or are becoming) visible; one on its way out keeps Middle.
    val shown = items.filter { it.visible != false }
    Column(modifier.fillMaxWidth().clip(Weave.shapes.container)) {
        items.forEachIndexed { i, item ->
            key(item.key ?: i) {
                val at = shown.indexOf(item)
                val pos = if (at < 0) WeaveGroupPosition.Middle else position(at, shown.size)
                // A separator sits above an item only when something visible is above it.
                val separated = items.subList(0, i).any { it.visible != false }
                val body: @Composable () -> Unit = {
                    Column {
                        if (separated) {
                            when (separator) {
                                WeaveGroupSeparator.Gap -> Spacer(Modifier.height(gap))
                                WeaveGroupSeparator.Divider -> Box(Modifier.fillMaxWidth().background(colors.surface)) {
                                    Spacer(Modifier.padding(start = dividerInset).fillMaxWidth().height(hairline).background(colors.divider))
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().background(colors.surface)) {
                            CompositionLocalProvider(LocalGroupPosition provides pos) { item.content() }
                        }
                    }
                }
                val visible = item.visible
                if (visible == null) body() else AnimatedVisibility(visible, enter = enter, exit = exit, label = "weave-group-item") { body() }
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
