package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.components.weaveGroup
import com.muthukumar.weave.components.weaveSection
import com.muthukumar.weave.rememberWeaveScrollBehavior
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading

/**
 * One open-source licence shown on [WeaveAboutScreen]: the library's name, its licence and, when it has one, the
 * page that opens when its row is tapped.
 *
 * @param name the library's name.
 * @param license the licence's name, such as "Apache 2.0".
 * @param url the licence's page; null makes the row plain text with no tap target.
 */
@Immutable
public data class WeaveLicense(
    val name: String,
    val license: String,
    val url: String? = null,
)

/**
 * An about screen: the app's icon, name and version, rows for the app's links, a lazy list of open-source licences
 * and an optional footer.
 *
 * The template puts finished parts together and adds no look of its own. The header is centred; a long [appName]
 * wraps under its own words and stays centred, so Tamil, Hindi and long English names never clip. Each link is one
 * `WeaveListRow` with a chevron and runs its callback. Each licence is a row showing its name and licence; a licence
 * with a [WeaveLicense.url] opens that address through the platform's URI handler, and one with no URL is plain
 * text — not a button. Opening an address the phone cannot handle (no browser installed) does nothing instead of
 * crashing. When two links or two licences share a name, each row still has its own key and the screen does not
 * crash. The licence list is lazy, so a screen with hundreds of licences composes only the rows on screen.
 *
 * With [onCopyVersion] the version is one tap target at least 48 dp tall: a tap or a long press plays the confirm
 * haptic and calls [onCopyVersion] once. The template never touches the clipboard; copy it in the callback. Without
 * [onCopyVersion] the version is plain text. The icon and the footer arrive and leave with the theme's motion.
 *
 * Safe-drawing horizontal and bottom insets (including the keyboard and cutout) are applied once around the list;
 * the top bar pads itself. The list is capped at `Weave.size.contentMaxWidth` and centred from Medium width on while
 * the screen's ground fills the window, and its scroll position survives rotation.
 *
 * @param appName the app's name, shown centred under the icon; it wraps instead of clipping.
 * @param version the version text, such as "2.4.0"; with [onCopyVersion] it becomes a copy target.
 * @param modifier applied to the outer screen.
 * @param onBack called by the Back button; null hides the button.
 * @param icon the app's icon, usually a `WeaveIconTile` or an app logo; null leaves it out.
 * @param links the labelled actions in the Links section, in order; each opens its own callback.
 * @param licenses the open-source licences, in order; a licence without a URL is not tappable.
 * @param onCopyVersion called once on a tap or long press of the version, after the confirm haptic; null keeps the version plain text.
 * @param footer a small line under the licences, such as "Made in Chennai"; null leaves it out.
 */
@WeaveTemplate(
    WeaveTemplateKind.Settings,
    since = "0.2.0",
    keywords = ["about", "about screen", "app info", "version", "licences", "licenses", "open source", "credits"],
)
@Composable
public fun WeaveAboutScreen(
    appName: String,
    version: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    links: List<Pair<String, () -> Unit>> = emptyList(),
    licenses: List<WeaveLicense> = emptyList(),
    onCopyVersion: (() -> Unit)? = null,
    footer: String? = null,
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
    val indexedLinks by remember(links) { derivedStateOf { links.withIndex().toList() } }
    val indexedLicenses by remember(licenses) { derivedStateOf { licenses.withIndex().toList() } }
    val latestCopy by rememberUpdatedState(onCopyVersion)

    WeaveScaffold(
        modifier = modifier,
        topBar = {
            WeaveTopBar(title = "About", onBack = onBack, scrollBehavior = scroll)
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
                contentPadding = PaddingValues(
                    start = Weave.space.screenGutter,
                    end = Weave.space.screenGutter,
                    top = Weave.space.space2,
                    bottom = Weave.space.sectionGap,
                ),
            ) {
                item(key = "about-header", contentType = "header") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = Weave.space.space6, bottom = Weave.space.space2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
                    ) {
                        WeaveVisible(icon) { it() }
                        WeaveText(
                            appName,
                            Modifier.fillMaxWidth().weaveHeading(),
                            style = Weave.type.headline,
                            textAlign = TextAlign.Center,
                        )
                        if (onCopyVersion != null) {
                            VersionCopy(version) { latestCopy?.invoke() }
                        } else {
                            WeaveText(
                                version,
                                Modifier.fillMaxWidth(),
                                style = Weave.type.callout,
                                color = Weave.colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                if (indexedLinks.isNotEmpty()) {
                    weaveSection(key = "about-links", title = "Links") {
                        weaveGroup(
                            key = "about-links-group",
                            items = indexedLinks,
                            itemKey = { it.index },
                        ) { (_, link) ->
                            WeaveListRow(
                                title = link.first,
                                chevron = true,
                                onClick = link.second,
                            )
                        }
                    }
                }
                if (indexedLicenses.isNotEmpty()) {
                    weaveSection(key = "about-licences", title = "Licences") {
                        weaveGroup(
                            key = "about-licences-group",
                            items = indexedLicenses,
                            itemKey = { it.index },
                        ) { (_, license) ->
                            val url = license.url
                            WeaveListRow(
                                title = license.name,
                                subtitle = license.license,
                                trailing = if (url != null) {
                                    {
                                        WeaveIcon(
                                            Weave.icons.external,
                                            contentDescription = null,
                                            tint = Weave.colors.textTertiary,
                                            size = Weave.size.iconSm,
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = if (url != null) {
                                    { openUrl(url) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
                item(key = "about-footer", contentType = "footer") {
                    WeaveVisible(footer) { text ->
                        WeaveText(
                            text,
                            Modifier
                                .fillMaxWidth()
                                .padding(top = Weave.space.space6, bottom = Weave.space.space2),
                            style = Weave.type.caption,
                            color = Weave.colors.textTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** The version as one 48 dp tap target: a tap or long press confirms with the haptic once and copies. */
@Composable
private fun VersionCopy(version: String, onCopy: () -> Unit) {
    val haptics = Weave.haptics
    val latest by rememberUpdatedState(onCopy)
    val copy = {
        haptics.confirm()
        latest()
    }
    WeaveSurface(
        WeaveAction.Click(onClick = copy),
        WeaveIndication.TonalRipple,
        Modifier
            .heightIn(min = Weave.size.touchMin)
            .widthIn(min = Weave.size.touchMin)
            .testTag(ABOUT_VERSION_TAG),
        shape = Weave.shapes.control,
        contentColor = Weave.colors.textSecondary,
        contentAlignment = Alignment.Center,
    ) {
        WeaveText(
            version,
            Modifier.padding(horizontal = Weave.space.space3, vertical = Weave.space.space2),
            style = Weave.type.callout,
            textAlign = TextAlign.Center,
        )
    }
}

/** Test tag of the version copy target, so the focus snapshot can find it. */
internal const val ABOUT_VERSION_TAG: String = "weave-about-version"

@Preview
@Composable
private fun WeaveAboutScreenPreview() {
    WeavePreview {
        WeaveAboutScreen(
            appName = "Seva",
            version = "2.4.0 (240)",
            onBack = {},
            icon = { WeaveIconTile(Weave.icons.sparkles) },
            links = listOf("Website" to {}, "Privacy policy" to {}),
            licenses = listOf(
                WeaveLicense("Kotlin", "Apache 2.0", "https://kotlinlang.org"),
                WeaveLicense("AndroidX", "Apache 2.0"),
            ),
            onCopyVersion = {},
            footer = "Made in Chennai, India",
        )
    }
}
