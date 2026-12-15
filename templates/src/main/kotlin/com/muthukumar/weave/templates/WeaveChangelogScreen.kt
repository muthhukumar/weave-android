package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveBanner
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveMarkdown
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import java.time.LocalDate

/**
 * One release in a [WeaveChangelogScreen]: its version, the day it shipped, its highlight bullets and optional
 * Markdown notes.
 *
 * @param version the release's version, such as "2.4.0"; a release whose version equals the screen's `current` gets the "Installed" badge.
 * @param date the day the release shipped, printed through [WeaveFormat].
 * @param highlights the release's short points, each drawn as a bullet that wraps under its own words; empty shows no bullets.
 * @param markdown optional Markdown notes shown under the bullets, often with a link to the full notes; null shows none.
 */
@Immutable
public data class WeaveRelease(
    val version: String,
    val date: LocalDate,
    val highlights: List<String>,
    val markdown: String? = null,
)

/**
 * A "What's new" changelog screen: a list of releases newest first, each with its version and date as a heading for
 * TalkBack, highlight bullets, optional Markdown notes and an "Installed" badge on the current version. When
 * [onUpdate] is given, an "Update available" banner with an "Update" action sits above the releases and scrolls with
 * them.
 *
 * The template puts finished parts together and adds no look of its own. [releases] are shown in the order given —
 * the app puts the newest first; the template never sorts them. A release's date is printed through
 * [WeaveFormat.relativeDate]. Highlights are bullets whose wrapped lines start under the highlight's own text, not
 * under the bullet. [WeaveRelease.markdown] is rendered through [WeaveMarkdown] under the highlights; the Markdown
 * is parsed once per text, so a long (20,000-letter) release note doesn't reparse while the list scrolls. Tapping a
 * Markdown link opens it through the platform's URI handler; an address the phone cannot open does nothing instead
 * of crashing.
 *
 * The release whose [WeaveRelease.version] equals [current] gets the "Installed" badge in its heading. The badge
 * arrives and leaves with the theme's motion when [current] changes. Two releases with the same version, or two
 * highlights with the same words, each keep their own place and never crash. An empty [releases] list shows the
 * empty state.
 *
 * When [onUpdate] is non-null, the "Update available" [WeaveBanner] is the first item of the list, so it scrolls
 * away with the releases. When [onUpdate] becomes null or non-null while the screen is open, the banner expands in or
 * collapses out with the theme's motion and the list keeps its place. Its action calls [onUpdate]; a tap while the
 * banner is leaving does nothing.
 *
 * Safe-drawing horizontal and bottom insets (including the keyboard and cutout) are applied once around the list;
 * the top bar pads itself. The list is capped at `Weave.size.contentMaxWidth` and centred from Medium width on while
 * the screen's ground fills the window, and its scroll position survives rotation.
 *
 * @param releases the releases in reading order, newest first; the template does not sort them.
 * @param modifier applied to the outer screen.
 * @param onBack called by the Back button; null hides the button.
 * @param current the installed version; a release with this version shows the "Installed" badge. Null shows no badge.
 * @param onUpdate when given, shows the "Update available" banner with its "Update" action calling this; null hides the banner.
 */
@WeaveTemplate(
    WeaveTemplateKind.Settings,
    since = "0.2.0",
    keywords = ["changelog", "what's new", "release notes", "version history", "updates", "app update", "releases"],
)
@Composable
public fun WeaveChangelogScreen(
    releases: List<WeaveRelease>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    current: String? = null,
    onUpdate: (() -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val scroll = rememberWeaveScrollBehavior(collapsible = false, atTop = { !listState.canScrollBackward })
    val uriHandler = LocalUriHandler.current
    val openUrl: (String) -> Unit = remember(uriHandler) {
        { url ->
            try {
                uriHandler.openUri(url)
            } catch (_: IllegalArgumentException) {
                // The phone has no app that can open this address: leave it alone instead of crashing.
            }
        }
    }
    val indexedReleases by remember(releases) { derivedStateOf { releases.withIndex().toList() } }
    val latestUpdate by rememberUpdatedState(onUpdate)

    WeaveScaffold(
        modifier = modifier,
        topBar = {
            WeaveTopBar(title = "What's new", onBack = onBack, scrollBehavior = scroll)
        },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .weaveContentWidth()
                    .nestedScroll(scroll.nestedScrollConnection),
                contentPadding = PaddingValues(top = Weave.space.space2, bottom = Weave.space.sectionGap),
            ) {
                item(key = "changelog-update", contentType = "banner") {
                    WeaveVisible(
                        if (onUpdate != null) true else null,
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2),
                    ) {
                        WeaveBanner(
                            message = "A newer version is ready to install.",
                            title = "Update available",
                            actionText = "Update",
                            onAction = { if (onUpdate != null) latestUpdate?.invoke() },
                        )
                    }
                }
                if (indexedReleases.isEmpty()) {
                    item(key = "changelog-empty", contentType = "empty") {
                        WeaveEmptyState(
                            title = "Nothing new yet",
                            modifier = Modifier.fillParentMaxSize(),
                            message = "You're on the latest version. Release notes will appear here when a new version ships.",
                            icon = Weave.icons.history,
                        )
                    }
                } else {
                    indexedReleases.forEach { indexed ->
                        val release = indexed.value
                        item(
                            key = "release-${indexed.index}-${release.version}",
                            contentType = "release",
                        ) {
                            ReleaseNotes(
                                release = release,
                                current = current,
                                openUrl = openUrl,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One release: its heading, bullets and Markdown notes. */
@Composable
private fun ReleaseNotes(
    release: WeaveRelease,
    current: String?,
    openUrl: (String) -> Unit,
) {
    val motion = Weave.motion
    val installed = current != null && release.version == current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space3),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .weaveHeading()
                .semantics(mergeDescendants = true) {},
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                WeaveText(
                    release.version,
                    Modifier.weight(1f, fill = false),
                    style = Weave.type.title,
                )
                AnimatedVisibility(
                    visible = installed,
                    enter = fadeIn(motion.enter()) + expandHorizontally(motion.snappy()),
                    exit = fadeOut(motion.enter()) + shrinkHorizontally(motion.snappy()),
                    label = "weave-changelog-installed",
                ) {
                    WeaveBadge(
                        "Installed",
                        Modifier
                            .padding(start = Weave.space.space2)
                            .weaveHidden(!installed),
                        tone = WeaveTone.Accent,
                    )
                }
            }
            WeaveText(
                WeaveFormat.relativeDate(release.date),
                Modifier.padding(top = Weave.space.space1),
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
        }
        if (release.highlights.isNotEmpty()) {
            Spacer(Modifier.height(Weave.space.space3))
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                WeaveForEach(release.highlights.withIndex().toList(), key = { it.index }) { (_, highlight) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        WeaveText(
                            "•",
                            Modifier.padding(end = Weave.space.space2),
                            style = Weave.type.body,
                            color = Weave.colors.textSecondary,
                        )
                        WeaveText(highlight, Modifier.weight(1f), style = Weave.type.body)
                    }
                }
            }
        }
        val markdown = release.markdown
        if (!markdown.isNullOrBlank()) {
            WeaveMarkdown(
                markdown,
                Modifier
                    .fillMaxWidth()
                    .padding(top = Weave.space.space3),
                onLinkClick = { openUrl(it) },
            )
        }
    }
}

@Preview
@Composable
private fun WeaveChangelogScreenPreview() {
    WeavePreview {
        WeaveChangelogScreen(
            releases = listOf(
                WeaveRelease(
                    version = "2.4.0",
                    date = LocalDate.of(2025, 12, 10),
                    highlights = listOf("Offline receipts sync when you reconnect.", "Tamil and Hindi voice entry."),
                    markdown = "Small fixes and performance work. [Full notes](https://example.com/releases/2.4.0)",
                ),
                WeaveRelease(
                    version = "2.3.0",
                    date = LocalDate.of(2025, 11, 18),
                    highlights = listOf("Monthly budget alerts in ₹."),
                ),
            ),
            onBack = {},
            current = "2.3.0",
            onUpdate = {},
        )
    }
}
