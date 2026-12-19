package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/** Test tag of the focusable page wrapper; after a step it is the focused new page. */
internal const val SHEET_PAGE_TAG = "weave-sheet-page"

/**
 * Drill-in pages inside one sheet: pushing a page slides it in from the side while the sheet stays put;
 * popping slides back. Keep the stack in state and show its last page. Pass the sheet's `onBack` while there is more
 * than one page (`{ pages = pages.dropLast(1) }.takeIf { pages.size > 1 }`): its back button and system Back then pop
 * one page.
 *
 * Page titles shown in the sheet's header are [WeaveSheet]'s title, marked as a heading and shown as the window's
 * pane title. After a page change TalkBack's and keyboard focus move to the new page container, so a step is
 * announced on the new page instead of staying on the old page as it leaves.
 *
 * @param stack the pages, root first; its last entry is shown.
 * @param modifier applied to the page area.
 * @param page the content of one page.
 */
@WeaveComponent(
    WeaveCategory.Overlays,
    since = "0.1.0",
    keywords = ["sheet pages", "drill in", "wizard", "steps", "back stack", "bottom sheet"],
)
@WeaveChanged("0.2.0", "Moves focus to the new page after a step; the page title stays the sheet's heading")
@Composable
public fun <T : Any> WeaveSheetPages(stack: List<T>, modifier: Modifier = Modifier, page: @Composable (T) -> Unit) {
    val motion = Weave.motion
    val latestStack by rememberUpdatedState(stack)
    val lastFocused = remember { mutableStateOf(stack.size to stack.lastOrNull()) }
    AnimatedContent(
        stack,
        modifier,
        // The sheet animates its own height once on gentle; the page content must not carry a second size
        // animation, so the incoming page's full height is known in the same frame the content starts to change.
        transitionSpec = {
            val move = motion.sharedAxis(WeaveAxis.X, forward = targetState.size >= initialState.size)
            ContentTransform(
                targetContentEnter = move.targetContentEnter,
                initialContentExit = move.initialContentExit,
                targetContentZIndex = move.targetContentZIndex,
                sizeTransform = null,
            )
        },
        contentKey = { it.size to it.lastOrNull() },
        label = "weave-sheet-pages",
    ) { s ->
        val pageKey = s.size to s.lastOrNull()
        if (pageKey.second == null) return@AnimatedContent
        val requester = remember { FocusRequester() }
        val isTarget = s == latestStack
        var hasFocus by remember { mutableStateOf(false) }
        LaunchedEffect(isTarget, pageKey, s) {
            if (isTarget && pageKey != lastFocused.value) {
                withFrameNanos { }
                // A page that put the cursor in a field of its own keeps it, and the keyboard with it.
                if (!hasFocus) requester.requestFocus()
                lastFocused.value = pageKey
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusRequester(requester)
                .focusable()
                .testTag(SHEET_PAGE_TAG),
        ) {
            s.lastOrNull()?.let { page(it) }
        }
    }
}

@Preview
@Composable
private fun WeaveSheetPagesPreview() {
    WeavePreview { WeaveSheetPages(listOf("Settings", "Theme")) { WeaveText(it) } }
}
