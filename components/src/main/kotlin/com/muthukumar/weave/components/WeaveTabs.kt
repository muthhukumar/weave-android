package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.rememberWeaveSelection
import com.muthukumar.weave.weaveInteractive

/**
 * Tabs across the top of a section, equal width, with an underline that slides to the selected tab (no
 * ripple: the underline moving, with a haptic tick, is the feedback).
 * Swap the content below with `AnimatedContent(selected, transitionSpec = { Weave.motion.sharedAxis(WeaveAxis.X, forward) })`.
 *
 * @param tabs the tab labels.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the row.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-tabs-indicator")
    val selection = rememberWeaveSelection(selected)
    Box(modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin)) {
        WeaveEqualWidthRow(Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin)) {
            WeaveForEach(tabs.withIndex().toList(), key = { it.index }) { (i, text) ->
                val source = remember { MutableInteractionSource() }
                // NoRipple: the underline sliding is the feedback; the ink hands over single-owner.
                Box(
                    Modifier
                        .heightIn(min = Weave.size.touchMin)
                        .weaveInteractive(
                            WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source,
                            // The tab cell is the shape a person aims at: the ring is drawn by it, in the control's corners so
                            // its curve never cuts into the underline.
                            focusShape = Weave.shapes.control,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveText(text, { selection.color(i, on = c.text, off = c.textSecondary) }, style = Weave.type.label, maxLines = 1)
                }
            }
        }
        WeaveDivider(Modifier.align(Alignment.BottomStart))
        WeaveSurface(
            Modifier.align(Alignment.BottomStart).cellMark(tabs.size, { position.value }).testTag(SELECTION_MARK_TAG).height(Weave.space.space05),
            ground = c.accent,
        ) {}
    }
}

@Preview
@Composable
private fun WeaveTabsPreview() {
    WeavePreview { WeaveTabs(listOf("Open", "Done"), 0, {}) }
}
