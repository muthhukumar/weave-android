package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Copies [text] to the clipboard. The button flips to "Copied" with a check, then back after a moment.
 *
 * @param text what to copy.
 * @param modifier applied to the button.
 * @param label the resting label.
 * @param copiedLabel the label shown after copying.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@Composable
public fun WeaveCopyButton(
    text: String,
    modifier: Modifier = Modifier,
    label: String = "Copy",
    copiedLabel: String = "Copied",
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    val motion = Weave.motion
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_HOLD_MS)
            copied = false
        }
    }
    WeaveSurface(
        WeaveAction.Click({
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, text))) }
            haptics.confirm()
            copied = true
        }),
        WeaveIndication.PressScale,
        modifier.heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        contentColor = Weave.colors.textSecondary,
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(copied, Modifier.padding(horizontal = Weave.space.space3), transitionSpec = { motion.fadeThrough() }, label = "weave-copy") { done ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveIcon(
                    if (done) Weave.icons.check else Weave.icons.copy,
                    contentDescription = null,
                    tint = Weave.colors.textSecondary,
                    size = Weave.size.iconSm,
                )
                WeaveText(if (done) copiedLabel else label, style = Weave.type.label, color = Weave.colors.textSecondary)
            }
        }
    }
}

/** How long "Copied" stays before the button flips back. Not motion: a reading pause. */
private const val COPIED_HOLD_MS = 1_800L

@Preview
@Composable
private fun WeaveCopyButtonPreview() {
    WeavePreview { WeaveCopyButton("npm install weave") }
}
