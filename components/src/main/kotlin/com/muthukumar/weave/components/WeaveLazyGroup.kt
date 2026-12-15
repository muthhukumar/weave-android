package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.muthukumar.weave.LocalGroupPosition
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupPosition
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveZ
import com.muthukumar.weave.animateWeaveItem
import kotlinx.coroutines.launch

/**
 * The key a lazy group or section gives one of its rows: the caller's [key] and the row's own key, together, so the
 * same item may appear in two groups of one list. A string is what Compose can restore across process death; the two
 * parts are joined by a character no key uses in practice, so a group's rows can never collide with another group's.
 */
private const val KEY_SEPARATOR = "\u0000"

/** Key of one row of the lazy group [group]; [item] is the row's own key. */
private fun rowKey(group: Any, item: Any): String = group.toString() + KEY_SEPARATOR + item.toString()

/** Key of the header of the lazy section [section]. */
private fun headerKey(section: Any): String = section.toString() + KEY_SEPARATOR + "header"

/** The content type of a group row: every group shares it, so a row's slot is reused as the list scrolls. */
private const val GROUP_ITEM_TYPE = "weave-group-item"

/** The content type of a section header. */
private const val SECTION_HEADER_TYPE = "weave-section-header"

/**
 * The items of one [WeaveGroup], as rows of a lazy list: one lazy item per element, with the group's outer corners on
 * the first and the last row and a [separator] between them, so a long grouped list looks exactly like the same rows
 * in a [WeaveGroup] and only composes what is on screen.
 *
 * Rows draw square inside the group ([com.muthukumar.weave.weaveItemShape]) and the first, middle and last one get
 * their corners from the group, which moves them with motion when the ends change: the row that becomes last rounds
 * while a removed neighbour fades, and the row that stops being last squares off as another arrives below it.
 *
 * Apply the list's horizontal gutter with `contentPadding`, never per row, so a row's corner is cut by the same edge
 * as its group's. A group adds no room above or below itself, exactly as [WeaveGroup] does not: leave a spacer item
 * (or the next section's header, which has its own) between two groups.
 *
 * ```
 * LazyColumn(contentPadding = PaddingValues(horizontal = Weave.space.screenGutter)) {
 *     weaveGroup(key = "invoices", items = invoices, itemKey = { it.id }) { invoice ->
 *         WeaveListRow(invoice.title, value = WeaveFormat.amount(invoice.amount, "INR"), onClick = { open(invoice) })
 *     }
 * }
 * ```
 *
 * Use it for grouped rows in a lazy list. Don't use it for a handful of rows that always fit — use [WeaveGroup].
 *
 * @param key the group's own key; it is unique in the list and is combined with [itemKey] to key the rows, so two
 *   groups may hold the same item.
 * @param items the rows, in order.
 * @param itemKey a key for one element, unique inside this group and stable across updates (an id, never the index).
 * @param separator a gap between rows, or hairline dividers, exactly as in [WeaveGroup].
 * @param dividerInset start inset of dividers, to line up with text after a leading icon; full width by default.
 * @param itemContent one row. The group animates its place already: don't add `Modifier.animateWeaveItem`.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.2.0", keywords = ["grouped list", "lazy list", "group", "rows", "sections"])
public fun <T> LazyListScope.weaveGroup(
    key: Any,
    items: List<T>,
    itemKey: (T) -> Any,
    separator: WeaveGroupSeparator = WeaveGroupSeparator.Gap,
    dividerInset: Dp = 0.dp,
    itemContent: @Composable LazyItemScope.(T) -> Unit,
) {
    items.forEachIndexed { index, item ->
        item(key = rowKey(key, itemKey(item)), contentType = GROUP_ITEM_TYPE) {
            WeaveGroupRow(index, items.size, separator, dividerInset) { itemContent(item) }
        }
    }
}

/**
 * One row of a lazy group: the separator above it, then the row inside the group's corners for its [index]. The
 * corners are read while drawing, so the row that becomes last rounds over a few frames instead of in one.
 */
@Composable
private fun LazyItemScope.WeaveGroupRow(
    index: Int,
    count: Int,
    separator: WeaveGroupSeparator,
    dividerInset: Dp,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val position = groupPosition(index, count)
    val corners = remember { GroupCorners(position) }
    val top = if (position == WeaveGroupPosition.Top || position == WeaveGroupPosition.Single) 1f else 0f
    val bottom = if (position == WeaveGroupPosition.Bottom || position == WeaveGroupPosition.Single) 1f else 0f
    // Nothing animates when a row first appears: it starts at the corners it already has.
    LaunchedEffect(top, bottom) {
        launch { corners.top.animateTo(top, motion.gentle()) }
        launch { corners.bottom.animateTo(bottom, motion.gentle()) }
    }
    val container = Weave.shapes.container
    Column(Modifier.animateWeaveItem(this, motion)) {
        // A gap leaves the page between two cards; a divider is a line on the group's own ground, drawn inside it, so
        // the hairline's ends are cut by the group's edge exactly as they are in WeaveGroup.
        if (index > 0 && separator == WeaveGroupSeparator.Gap) Spacer(Modifier.height(Weave.space.space05))
        WeaveSurface(
            Modifier.fillMaxWidth().graphicsLayer {
                val roundTop = corners.top.value
                val roundBottom = corners.bottom.value
                val cut = roundTop > 0f || roundBottom > 0f
                clip = cut
                if (cut) {
                    val box = Size(size.width, size.height)
                    val topStart = container.topStart.toPx(box, this) * roundTop
                    val topEnd = container.topEnd.toPx(box, this) * roundTop
                    val bottomStart = container.bottomStart.toPx(box, this) * roundBottom
                    val bottomEnd = container.bottomEnd.toPx(box, this) * roundBottom
                    shape = RoundedCornerShape(topStart.toDp(), topEnd.toDp(), bottomEnd.toDp(), bottomStart.toDp())
                } else {
                    shape = RectangleShape
                }
            },
            // The group's ground: a row of a group is transparent and sits on the group's surface, as in WeaveGroup.
            ground = Weave.colors.surface,
        ) {
            Column {
                if (index > 0 && separator == WeaveGroupSeparator.Divider) WeaveDivider(inset = dividerInset)
                CompositionLocalProvider(LocalGroupPosition provides position) { content() }
            }
        }
    }
}

/** Where row [index] of [count] rows sits in its group: the corners it rounds. */
private fun groupPosition(index: Int, count: Int): WeaveGroupPosition = when {
    count == 1 -> WeaveGroupPosition.Single
    index == 0 -> WeaveGroupPosition.Top
    index == count - 1 -> WeaveGroupPosition.Bottom
    else -> WeaveGroupPosition.Middle
}

/** How round the top and bottom of one row of a lazy group are, 0 to 1, animated as the row's place changes. */
private class GroupCorners(position: WeaveGroupPosition) {
    val top = Animatable(if (position == WeaveGroupPosition.Top || position == WeaveGroupPosition.Single) 1f else 0f)
    val bottom = Animatable(if (position == WeaveGroupPosition.Bottom || position == WeaveGroupPosition.Single) 1f else 0f)
}

/**
 * One section of a lazy list: a [WeaveSectionHeader] and its rows, or only the header while it is collapsed.
 *
 * Collapsing is the caller's state: keep [collapsed] in `rememberSaveable` (or in the screen's state) and pass the
 * value the header asks for back in [onCollapsedChange]. Rows are removed from the list, not hidden, so a closed
 * section of a long list costs nothing; the rows leaving fade and what is below them moves up into their place. A
 * sticky header stays at the top of the list while its rows scroll under it. Pass the list's [state] with it: closing a
 * section from the middle of its rows then leaves the reader at its header. Without it Compose keeps the place by
 * number, which is now somewhere in a later section.
 *
 * A sticky header has the page's ground (`background`) and covers the rows under it completely; the next section's
 * header pushes it away. Keep the list's horizontal gutter in `contentPadding`, so the header and the rows share one
 * edge and the header's ground reaches it.
 *
 * ```
 * var closed by rememberSaveable { mutableStateOf(false) }
 * val list = rememberLazyListState()
 * LazyColumn(state = list, contentPadding = PaddingValues(horizontal = Weave.space.screenGutter)) {
 *     weaveSection(
 *         key = "today",
 *         title = "Today",
 *         sticky = true,
 *         collapsed = closed,
 *         onCollapsedChange = { closed = it },
 *         count = tasks.size,
 *         state = list,
 *     ) {
 *         weaveGroup("today", tasks, { it.id }) { row -> WeaveListRow(row.title) }
 *     }
 * }
 * ```
 *
 * Use it for lists long enough to group, sort or close; a handful of sections on a settings screen may be plain
 * [WeaveSectionHeader]s in a column.
 *
 * @param key the section's own key; it is unique in the list and the header's key comes from it.
 * @param title the heading.
 * @param sticky true pins the header at the top of the list while its section scrolls under it.
 * @param collapsed null (the default) keeps the section open and the header a plain heading; true or false make it
 *   collapse and expand, and the header says which.
 * @param onCollapsedChange called with the state the header asks for when it is tapped; null makes a closed section
 *   that cannot be opened.
 * @param count how many rows the section holds, shown after the title and formatted with
 *   [com.muthukumar.weave.WeaveFormat] ("1,234"); it rolls when it changes.
 * @param trailing a slot at the end of the header, before its chevron: a total, a short action label's neighbour.
 * @param state the list's own state, for a [sticky] section that closes: see above. Null for any other section.
 * @param content the section's rows, composed only while it is open. Give each one a stable key and
 *   `Modifier.animateWeaveItem` ([weaveGroup] does both).
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.2.0", keywords = ["section", "sticky header", "collapsible", "list", "grouped list"])
public fun LazyListScope.weaveSection(
    key: Any,
    title: String,
    sticky: Boolean = false,
    collapsed: Boolean? = null,
    onCollapsedChange: ((Boolean) -> Unit)? = null,
    count: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
    state: LazyListState? = null,
    content: LazyListScope.() -> Unit,
) {
    // Closing takes the rows out from under a pinned header, and the header with them: the list goes to it first.
    val change = onCollapsedChange?.let { tell ->
        { close: Boolean ->
            val header = state?.layoutInfo?.visibleItemsInfo?.firstOrNull { it.key == headerKey(key) }?.index
            if (close && sticky && header != null && header < state.firstVisibleItemIndex) state.requestScrollToItem(header)
            tell(close)
        }
    }
    // A sticky header needs a ground of its own: the rows under it would otherwise be read through it.
    val header: @Composable () -> Unit = {
        WeaveSurface(
            Modifier.fillMaxWidth().zIndex(WeaveZ.sticky),
            ground = Weave.colors.background,
        ) {
            WeaveSectionHeader(
                title,
                collapsed = collapsed,
                onCollapsedChange = change,
                count = count,
                trailing = trailing,
            )
        }
    }
    if (sticky) {
        stickyHeader(key = headerKey(key), contentType = SECTION_HEADER_TYPE) { header() }
    } else {
        item(key = headerKey(key), contentType = SECTION_HEADER_TYPE) {
            // A header that is not pinned moves with the rows around it when a section above closes, rather than jumping.
            Box(Modifier.animateWeaveItem(this, Weave.motion)) { header() }
        }
    }
    // Collapsed takes out the rows themselves: a closed section of ten thousand rows costs nothing, on or off screen.
    if (collapsed != true) content()
}
