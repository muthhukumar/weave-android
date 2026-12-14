package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * The top of a screen: a round back button, the title (with an optional subtitle) and an action cluster.
 * With [largeTitle] the title is set large under the bar instead, for a screen's top level; it stays put
 * while the content scrolls (no collapsing). An optional [search] slot sits under it.
 *
 * @param title the screen title.
 * @param modifier applied to the bar.
 * @param subtitle a line under the title.
 * @param onBack shows a back button.
 * @param largeTitle shows the title large under the bar.
 * @param actions icon buttons at the end.
 * @param search a slot under the title, usually a [WeaveSearchField].
 * @param leading a slot before the title and subtitle, centred on both: a progress ring, an avatar.
 * @param titleLeading a slot on the title's own line, right before its text: a project's colour dot, a small icon.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    largeTitle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    search: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    titleLeading: (@Composable () -> Unit)? = null,
) {
    WeaveSurface(modifier.fillMaxWidth(), ground = Weave.colors.background, propagateMinConstraints = true) {
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
            WeaveVisible(leading.takeIf { !largeTitle }, Modifier.padding(start = Weave.space.space2)) { it() }
            Column(Modifier.weight(1f).padding(horizontal = Weave.space.space2)) {
                WeaveVisible(title.takeIf { !largeTitle }) { text ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                    }
                }
                WeaveVisible(subtitle.takeIf { !largeTitle }) {
                    WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        WeaveVisible(title.takeIf { largeTitle }) { text ->
            Row(
                Modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveVisible(leading, Modifier.padding(end = Weave.space.space3)) { it() }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.headline, maxLines = 2)
                    }
                    WeaveVisible(subtitle) { sub -> WeaveText(sub, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
                }
            }
        }
        WeaveVisible(search, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { it() }
    }
    }
}

@Preview
@Composable
private fun WeaveTopBarPreview() {
    WeavePreview { WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}) }
}
