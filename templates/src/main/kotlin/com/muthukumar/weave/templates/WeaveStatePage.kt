package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave

/**
 * One full-page state in a scrollable lazy item. The viewport height is the minimum height passed to the state
 * block, so [com.muthukumar.weave.components.WeaveStateLayout]'s 40% placement applies in a tall window and a block
 * taller than the window grows and scrolls in full.
 */
@Composable
internal fun WeaveStatePage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val space = Weave.space
        val top = contentPadding.calculateTopPadding()
        val bottom = contentPadding.calculateBottomPadding()
        val viewportHeight = (maxHeight - top - bottom).coerceAtLeast(space.space0)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item(key = "weave-state-page", contentType = "state") {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = viewportHeight),
                    propagateMinConstraints = true,
                ) { content() }
            }
        }
    }
}
