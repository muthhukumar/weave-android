package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * One full-page state in a scrollable container. The viewport height is the minimum height passed to the state
 * block, so [com.muthukumar.weave.components.WeaveStateLayout]'s 40% placement applies in a tall window and a block
 * taller than the window grows and scrolls in full.
 */
@Composable
internal fun WeaveStatePage(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        propagateMinConstraints = true,
    ) {
        content()
    }
}
