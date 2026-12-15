package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden

/**
 * A detail page: a top bar with Back, the screen's actions and an overflow menu; an optional hero; lazily laid out
 * sections; an optional sticky action bar; and Loading, Empty, Error, Content and Offline states.
 *
 * The template puts finished parts together and adds no look of its own. [content] is a [LazyListScope]: each item
 * you add is one section, separated from the next by `Weave.space.sectionGap`. The list, the hero and the states are
 * capped at `Weave.size.contentMaxWidth` and centred from Medium width on while the screen's ground fills the window.
 * Items with no horizontal inset of their own (prose, plain rows) carry `Modifier.padding(horizontal = Weave.space.screenGutter)`;
 * components such as `WeaveDetailGroup`, `WeaveSectionHeader` and `WeaveListRow` bring their own.
 *
 * With a [hero], the bar's title is hidden from TalkBack while the hero's own heading (for example a
 * `WeaveHeroHeader`'s title) is on screen and fades in once that heading has scrolled under the bar; a hero with no
 * heading falls back to the hero's bottom edge. It fades out again when the hero returns, and while the bar shows the
 * title the hero is hidden from TalkBack so the title is said once. Without a [hero] the title is there from the
 * start. The bar is the same node in every status and Back works in every status. When [menu] is given, a "More
 * actions" icon button opens it; call the `dismiss` passed to [menu] before the action runs.
 *
 * The screen states show, in order:
 * - Loading: [skeleton] fills the content; the bar, its title and Back are there; [bottomBar] is hidden.
 * - Empty: "Nothing here yet" with "This page has no content yet."
 * - Error: "Couldn't load this page" with "Check your connection and try again." and [onRetry].
 * - Offline: the loaded content stays readable with a warning banner above it; scroll position is kept across
 *   Content, Offline, Content.
 * - Content: [hero] (when given) and [content].
 *
 * Changing between Loading, Empty, Error and Content cross-fades. [bottomBar] is shown only while there is content
 * to act on (Content and Offline); it sits above the navigation bar and keyboard, and the last section scrolls
 * clear of it. Safe-drawing horizontal insets and, when the bar is absent, bottom and keyboard insets are applied
 * once around the content.
 *
 * @param title the screen's title, shown in the top bar; with a [hero] it appears once the hero's heading has scrolled under the bar.
 * @param modifier applied to the screen.
 * @param onBack called by the Back button; null hides the button.
 * @param status what the screen is doing; drives the body and whether [bottomBar] shows.
 * @param onRetry called by the Retry button in the Error state.
 * @param hero the header at the top of the loaded content, usually a `WeaveHeroHeader`; null shows no hero and keeps the bar title visible from the start.
 * @param actions the bar's actions at the end of the row, before the overflow button.
 * @param menu the items of the "More actions" menu; null hides the button. Its `dismiss` closes the menu before the action runs.
 * @param bottomBar a sticky bar under the content, usually a `WeaveBottomActionBar`; null or Loading/Empty/Error shows none.
 * @param skeleton the content's shape shown while Loading, usually a `WeaveSkeleton`; empty shows a blank body.
 * @param content the lazy sections of the loaded page, each separated by `sectionGap`.
 */
@WeaveTemplate(
    WeaveTemplateKind.Detail,
    since = "0.2.0",
    keywords = ["detail screen", "detail page", "record", "task", "expense", "hero", "bottom action bar", "inline classes"],
)
@Composable
public fun WeaveDetailScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    status: WeaveScreenStatus = WeaveScreenStatus.Content,
    onRetry: () -> Unit = {},
    hero: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    skeleton: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val motion = Weave.motion
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(collapsible = false, atTop = { !listState.canScrollBackward })
    var menuOpen by remember { mutableStateOf(false) }
    val hasHero = hero != null
    val inContent = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
    val view = LocalView.current
    val heroGeometry = remember { HeroGeometry() }
    var heroSize by remember { mutableStateOf(IntSize.Zero) }
    var barBottomPx by remember { mutableIntStateOf(0) }
    var heroTitleUnder by remember { mutableStateOf(false) }
    val heroItemGone by remember(hasHero) {
        derivedStateOf {
            if (!hasHero) {
                false
            } else {
                val info = listState.layoutInfo
                val visible = info.visibleItemsInfo
                if (visible.isEmpty()) {
                    false
                } else {
                    val heroItem = visible.firstOrNull { it.index == 0 }
                    if (heroItem != null) heroItem.offset + heroItem.size <= 0 else visible.first().index > 0
                }
            }
        }
    }
    // Whether the hero's own heading has passed under the bar. The heading is measured inside the hero once per
    // hero size (so a hero that grows above or below its title is handled), then compared with the bar's bottom
    // from the hero's live position; a jump that disposes the hero item counts as under.
    fun updateHeroUnder() {
        if (!hasHero || !inContent) return
        val top = barBottomPx
        val geo = heroGeometry
        if (top <= 0 || geo.heightPx <= 0) return
        val bottomOfTitle = geo.topPx + if (geo.hasTitle) geo.titleBottomOffsetPx else geo.heightPx.toFloat()
        val under = bottomOfTitle <= top.toFloat()
        if (under != heroTitleUnder) heroTitleUnder = under
    }
    LaunchedEffect(heroSize) {
        val geo = heroGeometry
        val bounds = geo.bounds
        if (geo.heightPx > 0) {
            val root = (view as? RootForTest)?.semanticsOwner?.rootSemanticsNode
            val heading = if (root != null && bounds.height > 0f) root.findFirstHeadingInside(bounds) else null
            if (heading != null) {
                geo.titleBottomOffsetPx = heading.boundsInRoot.bottom - bounds.top
                geo.hasTitle = true
            } else {
                geo.titleBottomOffsetPx = bounds.height
                geo.hasTitle = false
            }
            updateHeroUnder()
        }
    }
    val heroScrolledUnder = hasHero && (heroItemGone || heroTitleUnder)
    val titleTarget = !hasHero || !inContent || heroScrolledUnder
    // A restored scroll keeps the title in the state it was in before the rotation instead of fading it in again.
    var savedTitleTarget by rememberSaveable { mutableStateOf(false) }
    val startShown = titleTarget || (savedTitleTarget && hasHero && inContent)
    val titleAlpha = remember { Animatable(if (startShown) 1f else 0f) }
    LaunchedEffect(titleTarget) {
        savedTitleTarget = titleTarget
        if (titleAlpha.value != (if (titleTarget) 1f else 0f)) {
            titleAlpha.animateTo(if (titleTarget) 1f else 0f, motion.enter())
        }
    }
    val titleHidden = hasHero && inContent && !heroScrolledUnder
    LaunchedEffect(menu == null) { if (menu == null) menuOpen = false }
    val bodyStatus = if (status == WeaveScreenStatus.Offline) WeaveScreenStatus.Content else status
    val barShown = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
    val contentInset = if (barShown && bottomBar != null) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    } else {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    }
    val onHeroPlaced: (LayoutCoordinates) -> Unit = { coordinates ->
        val geo = heroGeometry
        geo.topPx = coordinates.positionInRoot().y
        geo.bounds = coordinates.boundsInRoot()
        geo.heightPx = coordinates.size.height
        updateHeroUnder()
        if (coordinates.size != geo.size) {
            geo.size = coordinates.size
            heroSize = coordinates.size
        }
    }

    WeaveScaffold(
        modifier = modifier,
        topBar = {
            DetailTopBar(
                title = title,
                onBack = onBack,
                actions = actions,
                menu = menu,
                scrolledUnder = scroll.scrolledUnder && inContent,
                titleHidden = titleHidden,
                titleAlpha = { titleAlpha.value },
                onBounds = {
                    barBottomPx = it
                    updateHeroUnder()
                },
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
            )
        },
        bottomBar = {
            WeaveVisible(bottomBar.takeIf { barShown }) { it() }
        },
    ) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(contentInset)) {
            AnimatedContent(
                targetState = bodyStatus,
                modifier = Modifier.fillMaxSize().weaveContentWidth(),
                transitionSpec = { motion.fadeThrough() },
                label = "weave-detail-body",
            ) { shown ->
                Box(Modifier.fillMaxSize().weaveHidden(shown != bodyStatus)) {
                    when (shown) {
                        WeaveScreenStatus.Loading -> DetailLoading(skeleton)
                        WeaveScreenStatus.Empty -> DetailMessage {
                            WeaveEmptyState(
                                "Nothing here yet",
                                message = "This page has no content yet.",
                                icon = Weave.icons.folder,
                            )
                        }
                        WeaveScreenStatus.Error -> DetailMessage {
                            WeaveErrorState(
                                title = "Couldn't load this page",
                                message = "Check your connection and try again.",
                                onRetry = onRetry,
                            )
                        }
                        WeaveScreenStatus.Content -> DetailContent(
                            offline = status == WeaveScreenStatus.Offline,
                            listState = listState,
                            scrollConnection = scroll.nestedScrollConnection,
                            hero = hero,
                            content = content,
                            heroScrolledUnder = heroScrolledUnder,
                            onHeroPlaced = onHeroPlaced,
                        )
                        WeaveScreenStatus.Offline -> DetailContent(
                            offline = true,
                            listState = listState,
                            scrollConnection = scroll.nestedScrollConnection,
                            hero = hero,
                            content = content,
                            heroScrolledUnder = heroScrolledUnder,
                            onHeroPlaced = onHeroPlaced,
                        )
                    }
                }
            }
        }
    }
}

/** The screen's top bar: Back, a title that can hide from TalkBack and fade, actions and the More actions menu. */
@Composable
private fun DetailTopBar(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)?,
    scrolledUnder: Boolean,
    titleHidden: Boolean,
    titleAlpha: () -> Float,
    onBounds: (Int) -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
) {
    val c = Weave.colors
    val borders = Weave.style.elevation == WeaveElevation.Borders
    val hairline = Weave.stroke.hairline
    val edge = animateWeaveColor(if (scrolledUnder) c.border else c.border.copy(alpha = 0f))
    val hairlineModifier = if (!borders) {
        Modifier
    } else {
        Modifier.drawWithContent {
            drawContent()
            val width = hairline.toPx()
            val y = size.height - width / 2f
            drawLine(edge.value, Offset(0f, y), Offset(size.width, y), strokeWidth = width)
        }
    }
    WeaveSurface(
        Modifier
            .fillMaxWidth()
            .onGloballyPositioned { onBounds(it.boundsInRoot().bottom.toInt()) }
            .then(hairlineModifier),
        ground = if (scrolledUnder) c.surface else c.background,
        propagateMinConstraints = true,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = Weave.size.touchMin + Weave.space.space2)
                .padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
            Box(
                Modifier.weight(1f).padding(horizontal = Weave.space.space2),
                contentAlignment = Alignment.CenterStart,
            ) {
                WeaveText(
                    title,
                    modifier = Modifier
                        .weaveHeading()
                        .weaveHidden(titleHidden)
                        .graphicsLayer { alpha = titleAlpha().coerceIn(0f, 1f) },
                    style = Weave.type.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                actions()
                val slot = menu
                if (slot != null) {
                    Box {
                        WeaveIconButton(Weave.icons.more, "More actions", { onMenuOpenChange(true) })
                        WeaveMenu(expanded = menuOpen, onDismiss = { onMenuOpenChange(false) }) {
                            slot.invoke(this, { onMenuOpenChange(false) })
                        }
                    }
                }
            }
        }
    }
}

/** The loaded body: the offline banner when needed, the optional hero and the lazy sections. */
@Composable
private fun DetailContent(
    offline: Boolean,
    listState: LazyListState,
    scrollConnection: NestedScrollConnection,
    hero: (@Composable () -> Unit)?,
    content: LazyListScope.() -> Unit,
    heroScrolledUnder: Boolean,
    onHeroPlaced: (LayoutCoordinates) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        WeaveVisible(Unit.takeIf { offline }, Modifier.fillMaxWidth()) {
            WeaveBanner(
                message = "You're offline. Showing what was loaded before.",
                modifier = Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2),
                tone = WeaveTone.Warning,
                title = "Offline",
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxWidth().weight(1f).nestedScroll(scrollConnection),
            verticalArrangement = Arrangement.spacedBy(Weave.space.sectionGap),
            contentPadding = PaddingValues(bottom = Weave.space.sectionGap),
        ) {
            if (hero != null) {
                item(key = "headline", contentType = "hero") {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weaveHidden(heroScrolledUnder)
                            .onGloballyPositioned(onHeroPlaced),
                    ) { hero() }
                }
            }
            content()
        }
    }
}

/** While loading, the skeleton slot fills the content and can scroll when its shape is taller than the window. */
@Composable
private fun DetailLoading(skeleton: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = Weave.space.space4),
    ) { skeleton() }
}

/** Empty and Error sit in a lazy item so they take their full height and scroll in a short window. */
@Composable
private fun DetailMessage(content: @Composable () -> Unit) {
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "state", contentType = "state") { content() }
    }
}

/** The hero's measured bounds and its heading's distance below its top, kept off composition state. */
private class HeroGeometry {
    var topPx: Float = 0f
    var heightPx: Int = 0
    var bounds: Rect = Rect.Zero
    var size: IntSize = IntSize.Zero
    var titleBottomOffsetPx: Float = 0f
    var hasTitle: Boolean = false
}

/** The topmost heading whose top lies inside [hero]'s box: the hero's own title when it sets one. */
private fun SemanticsNode.findFirstHeadingInside(hero: Rect): SemanticsNode? {
    var found: SemanticsNode? = null
    var foundTop = Float.MAX_VALUE
    fun visit(node: SemanticsNode) {
        if (node.config.getOrNull(SemanticsProperties.Heading) != null) {
            val b = node.boundsInRoot
            if (b.width > 0f && b.height > 0f && b.top >= hero.top && b.top <= hero.bottom &&
                b.left >= hero.left - 1f && b.right <= hero.right + 1f
            ) {
                if (b.top < foundTop) {
                    foundTop = b.top
                    found = node
                }
            }
        }
        node.children.forEach(::visit)
    }
    visit(this)
    return found
}

@Preview
@Composable
private fun WeaveDetailScreenPreview() {
    WeavePreview {
        WeaveDetailScreen(
            title = "Kitchen renovation",
            onBack = {},
            actions = { WeaveIconButton(Weave.icons.edit, "Edit", {}) },
            menu = { dismiss ->
                com.muthukumar.weave.components.WeaveMenuItem("Delete", { dismiss() }, icon = Weave.icons.delete, danger = true)
            },
            bottomBar = {
                WeaveBottomBarPreview()
            },
            content = {
                item(key = "intro") { WeaveText("Waiting on the countertop quote.", Modifier.padding(horizontal = Weave.space.screenGutter)) }
            },
        )
    }
}

@Composable
private fun WeaveBottomBarPreview() {
    com.muthukumar.weave.components.WeaveBottomActionBar {
        WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
        WeaveButton("Mark done", {})
    }
}
