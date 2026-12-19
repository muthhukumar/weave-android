package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Copies [text] to the clipboard. The button flips to "Copied" with a check, then back after a moment,
 * keeping one width so the row around it does not move.
 *
 * @param text what to copy.
 * @param modifier applied to the button.
 * @param label the resting label.
 * @param copiedLabel the label shown after copying.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.1.0")
@WeaveChanged("0.5.0", "Keeps one width when it flips between Copy and Copied.")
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
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val textStyle = Weave.type.label
    val widest = remember(measurer, density, textStyle, label, copiedLabel) {
        maxOf(
            measurer.measure(label, textStyle).size.width,
            measurer.measure(copiedLabel, textStyle).size.width,
        )
    }
    val minWidth = with(density) { widest.toDp() } + Weave.size.iconMd + Weave.space.space1 + Weave.space.space4 * 2
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(Weave.timing.confirmHold)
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
        AnimatedContent(
            copied,
            Modifier.widthIn(min = minWidth).padding(horizontal = Weave.space.space4),
            transitionSpec = { motion.fadeThrough() },
            label = "weave-copy",
        ) { done ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveIcon(
                    if (done) Weave.icons.check else Weave.icons.copy,
                    contentDescription = null,
                    tint = Weave.colors.textSecondary,
                    size = Weave.size.iconMd,
                )
                WeaveText(if (done) copiedLabel else label, style = Weave.type.label, color = Weave.colors.textSecondary)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveCopyButtonPreview() {
    WeavePreview { WeaveCopyButton("npm install weave") }
}
