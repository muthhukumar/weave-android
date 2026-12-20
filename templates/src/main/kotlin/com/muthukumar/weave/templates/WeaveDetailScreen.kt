package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveBottomActionBar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveDetailGroup
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveErrorState
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveMenu
import com.muthukumar.weave.components.WeaveMenuAnchor
import com.muthukumar.weave.components.WeaveMenuItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSkeletonGroup
import com.muthukumar.weave.components.WeaveSkeletonHeader
import com.muthukumar.weave.components.WeaveSkeletonRow
import com.muthukumar.weave.components.WeaveSkeletonSectionHeader
import com.muthukumar.weave.components.WeaveSkeletonText
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHidden

/**
 * A detail page: a top bar with Back, the screen's actions and an overflow menu; an optional hero; lazily laid out
 * sections; an optional sticky action bar; and Loading, Empty, Error, Content and Offline states.
 *
 * The template puts finished parts together and adds no look of its own. [content] is a [LazyListScope]: each item
 * you add is one section, separated from the next by `Weave.space.sectionGap`. The list, the hero and the states are
 * capped at `Weave.size.contentMaxWidth` and centred from Medium width on while the screen's ground fills the window.
 * [content] is handed the full width. Everything in the content carries `screenGutter`: give each item that shows
 * content `Modifier.padding(horizontal = Weave.space.screenGutter)` so prose, meta chips, titles, stats, buttons and
 * the outer edges of every card or group start and end on the gutter. Full-bleed media, such as a cover, is the one
 * thing that takes the full width. A `WeaveSectionHeader` above a card goes inside the same gutter padding as the
 * card, so its text lines up with the text inside the card's rows (gutter + `space4`); a header above prose sits on
 * the gutter with the prose below it (its own start inset is the gutter, so the header needs no extra padding).
 *
 * With a [hero], the bar's title is hidden from TalkBack while the hero's own heading (for example a
 * `WeaveHeroHeader`'s title) is on screen and fades in once that heading has scrolled under the bar; beside a hero
 * with no heading the bar always shows it. It fades out again when the hero returns, so
 * TalkBack says the title once; what else the hero holds stays reachable. Without a [hero] the title is there from the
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
 * @param skeleton an optional custom shape shown while Loading; null shows the built-in skeleton shapes that
 *   follow the detail layout and share one highlight clock.
 * @param content the lazy sections of the loaded page, each separated by `sectionGap`.
 */
@WeaveTemplate(
    WeaveTemplateKind.Detail,
    since = "0.2.0",
    keywords = ["detail screen", "detail page", "record", "task", "expense", "hero", "bottom action bar"],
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
    skeleton: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val motion = Weave.motion
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(collapsible = false, atTop = { !listState.canScrollBackward })
    var menuOpen by remember { mutableStateOf(false) }
    val hasHero = hero != null
    val inContent = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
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
    val heroTitle = rememberHeroTitle(inHero = hasHero && inContent, gone = heroItemGone)
    LaunchedEffect(menu == null) { if (menu == null) menuOpen = false }
    val bodyStatus = if (status == WeaveScreenStatus.Offline) WeaveScreenStatus.Content else status
    val barShown = status == WeaveScreenStatus.Content || status == WeaveScreenStatus.Offline
    val contentInset = if (barShown && bottomBar != null) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    } else {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    }
    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
        topBar = {
            WeaveTopBar(
                title = title,
                modifier = heroTitle.bar,
                onBack = onBack,
                actions = {
                    actions()
                    if (menu != null) {
                        Box {
                            WeaveIconButton(Weave.icons.more, "More actions", { menuOpen = true })
                            WeaveMenu(
                                expanded = menuOpen,
                                onDismiss = { menuOpen = false },
                                anchor = WeaveMenuAnchor.FlatIconButton,
                                alignment = Alignment.End,
                            ) { menu { menuOpen = false } }
                        }
                    }
                },
                scrollBehavior = scroll,
                titleAlpha = heroTitle.alpha,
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
                            scroll = scroll,
                            hero = hero,
                            content = content,
                            heroTitle = heroTitle,
                        )
                        WeaveScreenStatus.Offline -> DetailContent(
                            offline = true,
                            listState = listState,
                            scroll = scroll,
                            hero = hero,
                            content = content,
                            heroTitle = heroTitle,
                        )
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
    scroll: WeaveScrollBehavior,
    hero: (@Composable () -> Unit)?,
    content: LazyListScope.() -> Unit,
    heroTitle: HeroTitle,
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
            modifier = Modifier.fillMaxWidth().weight(1f).nestedScroll(scroll.nestedScrollConnection),
            verticalArrangement = Arrangement.spacedBy(Weave.space.sectionGap),
            contentPadding = PaddingValues(bottom = Weave.space.sectionGap),
        ) {
            if (hero != null) {
                item(key = HERO_KEY, contentType = "hero") {
                    Box(Modifier.fillMaxWidth().then(heroTitle.hero)) { hero() }
                }
            }
            content()
        }
    }
}

/** While loading, the skeleton slot fills the content and can scroll when its shape is taller than the window. */
@Composable
private fun DetailLoading(skeleton: (@Composable () -> Unit)?) {
    Box(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Weave.space.sectionGap),
    ) {
        if (skeleton != null) {
            skeleton()
        } else {
            WeaveSkeletonGroup(Modifier.fillMaxSize()) {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.sectionGap),
                ) {
                    WeaveSkeletonHeader(cover = false, leading = false, stats = 0, actions = 0)
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveSkeletonSectionHeader(Modifier.testTag("weave-detail-section-skeleton"))
                        WeaveGroup(Modifier.testTag("weave-detail-skeleton-group-0")) {
                            item { WeaveSkeletonRow(Modifier.testTag("weave-detail-skeleton-row-0"), index = 0, leading = false, detail = true) }
                            item { WeaveSkeletonRow(Modifier.testTag("weave-detail-skeleton-row-1"), index = 1, leading = false, detail = true) }
                            item { WeaveSkeletonRow(Modifier.testTag("weave-detail-skeleton-row-2"), index = 2, leading = false, detail = true) }
                        }
                    }
                    WeaveSkeletonText(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                        lines = 3,
                    )
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveGroup(Modifier.testTag("weave-detail-skeleton-group-1")) {
                            item { WeaveSkeletonRow(Modifier.testTag("weave-detail-skeleton-row-3"), index = 3, leading = false, detail = true) }
                        }
                    }
                }
            }
        }
    }
}

/** Empty and Error sit in a lazy item so they take their full height and scroll in a short window. */
@Composable
private fun DetailMessage(content: @Composable () -> Unit) {
    WeaveStatePage(Modifier.fillMaxSize()) { content() }
}

/** The caller's own keys share the list with this one. */
private const val HERO_KEY = "com.muthukumar.weave.templates.WeaveDetailScreen.hero"

@Preview
@Composable
private fun WeaveDetailScreenPreview() {
    WeavePreview {
        WeaveDetailScreen(
            title = "Kitchen renovation",
            onBack = {},
            actions = { WeaveIconButton(Weave.icons.edit, "Edit", {}) },
            menu = { dismiss ->
                WeaveMenuItem("Delete", { dismiss() }, icon = Weave.icons.delete, danger = true)
            },
            bottomBar = {
                WeaveBottomBarPreview()
            },
            content = {
                item(key = "details") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                        WeaveSectionHeader("Details")
                        WeaveDetailGroup {
                            row("Paid to", "Kumar Traders")
                            row("Amount", "₹18,500", emphasis = true)
                        }
                    }
                }
                item(key = "intro") {
                    Column(Modifier.fillMaxWidth()) {
                        WeaveSectionHeader("Notes")
                        WeaveText(
                            "Waiting on the countertop quote.",
                            Modifier.fillMaxWidth().padding(horizontal = Weave.space.screenGutter),
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun WeaveBottomBarPreview() {
    WeaveBottomActionBar {
        WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
        WeaveButton("Mark done", {})
    }
}
