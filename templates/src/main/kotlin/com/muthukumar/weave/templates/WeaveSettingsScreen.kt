package com.muthukumar.weave.templates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSearchField
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth

/**
 * A settings screen: a top bar with Back and an optional search field over lazily laid out sections the app builds
 * from `weaveSection`, `weaveGroup` and `WeaveListRow`.
 *
 * The template puts finished parts together and adds no look of its own. [content] is a [LazyListScope]: the
 * template owns the top bar, the search field, scroll behaviour, insets and the reading width, and the app owns the
 * rows. The list applies `Weave.space.screenGutter` as its horizontal content padding, so items that bring their own
 * text inset (grouped `WeaveListRow`s, `WeaveSectionHeader`, `WeaveConnectionRow`) line up; don't pad them
 * horizontally yourself.
 *
 * **Search.** With [onQueryChange] the top bar carries a [WeaveSearchField]. The template can't filter an arbitrary
 * [LazyListScope], so the app filters its sections and rows by [query] as it builds the content; when nothing matches,
 * emit an empty-state item as usual. Typing keeps the field's focus and the keyboard while the rows change, also when
 * no row is left. When [query] is non-blank, the Back button and system Back clear it first (through [onQueryChange]
 * with `""`); only a blank search lets Back call [onBack].
 *
 * **Insets and reading width.** Rows scroll behind the navigation bar and the last one stops clear of it; the list ends
 * at the keyboard and beside a cutout; the top bar pads itself. The content is capped at `Weave.size.contentMaxWidth`
 * and centred from Medium width on while the screen's ground fills the window. The list keeps its scroll position
 * across rotation.
 *
 * @param title the screen title in the top bar.
 * @param modifier applied to the outer screen.
 * @param onBack called by the Back button; null hides the button.
 * @param query the current search text; null or blank means no search. The app filters [content] with it.
 * @param onQueryChange when given, shows the search field in the top bar and calls it with the new text.
 * @param content the screen's lazy sections and rows, already filtered by [query]; each item's horizontal padding is
 *   the list's own `Weave.space.screenGutter` content padding.
 */
@WeaveTemplate(
    WeaveTemplateKind.Settings,
    since = "0.2.0",
    keywords = ["settings", "preferences", "settings screen", "search settings", "account settings", "toggle rows"],
)
@Composable
public fun WeaveSettingsScreen(
    modifier: Modifier = Modifier,
    title: String = "Settings",
    onBack: (() -> Unit)? = null,
    query: String? = null,
    onQueryChange: ((String) -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(collapsible = false, atTop = { !listState.canScrollBackward })
    val searchActive = !query.isNullOrBlank() && onQueryChange != null
    val enabled = searchActive || onBack != null
    val latestQueryChange by rememberUpdatedState(onQueryChange)
    val latestBack by rememberUpdatedState(onBack)
    val clearOrBack: () -> Unit = {
        if (searchActive) latestQueryChange?.invoke("") else latestBack?.invoke()
    }
    BackHandler(enabled) { clearOrBack() }

    WeaveScaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier,
        topBar = {
            WeaveTopBar(
                title = title,
                onBack = if (onBack == null) null else clearOrBack,
                search = if (onQueryChange != null) {
                    {
                        WeaveSearchField(
                            query = query.orEmpty(),
                            onQueryChange = onQueryChange,
                        )
                    }
                } else {
                    null
                },
                scrollBehavior = scroll,
            )
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .settingsListInsets(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .weaveContentWidth()
                    .nestedScroll(scroll.nestedScrollConnection),
                contentPadding = settingsListPadding(Weave.space.screenGutter),
            ) { content() }
        }
    }
}

/** The room around a settings, about or changelog list: beside cutouts and above the keyboard, but not above the navigation bar. */
internal fun Modifier.settingsListInsets(): Modifier = composed {
    // The keyboard shortens the list instead of padding its end: a focused field then never scrolls under it.
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).union(WindowInsets.ime.only(WindowInsetsSides.Bottom)))
}

/** The padding inside such a list: its rows pass behind the navigation bar and the last one can be scrolled clear of it. */
@Composable
internal fun settingsListPadding(horizontal: Dp): PaddingValues {
    val density = LocalDensity.current
    val underKeyboard = WindowInsets.ime.getBottom(density)
    val bars = (WindowInsets.safeDrawing.getBottom(density) - underKeyboard).coerceAtLeast(0)
    return PaddingValues(
        start = horizontal,
        end = horizontal,
        top = Weave.space.space2,
        bottom = with(density) { bars.toDp() } + Weave.space.sectionGap,
    )
}

@Preview
@Composable
private fun WeaveSettingsScreenPreview() {
    WeavePreview {
        val firstTop = Weave.space.space0
        WeaveSettingsScreen(
            title = "Settings",
            onBack = {},
            query = "",
            onQueryChange = {},
        ) {
            weaveSection(key = "account", title = "Account", topSpace = firstTop) {
                weaveGroup(key = "account-rows", items = listOf("Ananya Iyer"), itemKey = { it }) { name ->
                    WeaveListRow(name, subtitle = "98765 43210", chevron = true, onClick = {})
                }
            }
            weaveSection(key = "appearance", title = "Appearance") {
                weaveGroup(key = "appearance-rows", items = listOf("Theme"), itemKey = { it }) { label ->
                    WeaveListRow(label, value = "System", chevron = true, onClick = {})
                }
            }
        }
    }
}
