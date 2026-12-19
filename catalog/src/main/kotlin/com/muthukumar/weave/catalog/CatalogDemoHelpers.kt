package com.muthukumar.weave.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveText

/**
 * The content of one component's demo: its sections, one under the other. The catalog page brings the gutter and
 * the scrolling, so a demo never scrolls by itself.
 *
 * @param content the sections.
 */
@Composable
internal fun DemoColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3), content = content)
}

/**
 * One group of a demo under its own heading: "Variants", "Sizes", "States", "Slots", "Adaptive", "Motion".
 *
 * @param title the heading; short, in sentence case.
 * @param content the group.
 */
@Composable
internal fun DemoSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        WeaveText(
            title.uppercase(),
            Modifier.padding(top = Weave.space.space2),
            style = Weave.type.overline,
            color = Weave.colors.textSecondary,
        )
        content()
    }
}

/** A button that opens an overlay demo; [overlay] gets whether it is open and how to close it. */
@Composable
internal fun OverlayDemo(label: String, overlay: @Composable (open: Boolean, close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    WeaveButton(label, { open = true }, kind = WeaveButtonKind.Secondary)
    overlay(open) { open = false }
}

/**
 * A small phone screen for screen-level demos (scaffold, bars, drawer): the screen's own ground, rounded,
 * with the device's system bars taken out so the demo is not padded by the real status bar.
 */
@Composable
internal fun ScreenFrame(height: Dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .consumeWindowInsets(WindowInsets.systemBars)
            .clip(Weave.shapes.container)
            .background(Weave.colors.background)
            .border(Dp.Hairline, Weave.colors.border, Weave.shapes.container),
    ) { content() }
}

/** A menu-like card to show menu items on, as they sit inside a [com.muthukumar.weave.components.WeaveMenu]. */
@Composable
internal fun MenuCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .width(Weave.space.space18 * 3)
            .clip(Weave.shapes.container)
            .background(Weave.colors.surfaceOverlay)
            .border(Dp.Hairline, Weave.colors.border, Weave.shapes.container)
            .padding(Weave.space.space1),
        content = content,
    )
}

/** How long the pull-to-refresh demo pretends to load. */
internal const val REFRESH_DEMO_MS = 1_200L
