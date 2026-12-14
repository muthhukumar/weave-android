package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A block of code: mono type on a raised ground, scrolling sideways for long lines, with the language
 * and a copy button in a header.
 *
 * @param code the code.
 * @param modifier applied to the block.
 * @param language an optional language label ("kotlin").
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeaveCodeBlock(code: String, modifier: Modifier = Modifier, language: String? = null) {
    WeaveSurface(modifier.fillMaxWidth(), shape = Weave.shapes.container, ground = Weave.colors.surfaceRaised, propagateMinConstraints = true) {
    Column {
        Row(Modifier.fillMaxWidth().padding(start = Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(language.orEmpty(), Modifier.weight(1f), style = Weave.type.caption, color = Weave.colors.textSecondary)
            CopyAction(code)
        }
        WeaveText(
            code,
            Modifier.horizontalScroll(rememberScrollState()).padding(start = Weave.space.space3, end = Weave.space.space3, bottom = Weave.space.space3),
            style = Weave.type.mono,
        )
    }
    }
}

/** The code block's copy button: copies [code] and shows a check for a moment. */
@Composable
private fun CopyAction(code: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_HOLD_MS)
            copied = false
        }
    }
    WeaveIconButton(
        if (copied) Weave.icons.check else Weave.icons.copy,
        if (copied) "Copied" else "Copy code",
        onClick = {
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Code", code))) }
            haptics.confirm()
            copied = true
        },
        tint = Weave.colors.textSecondary,
        ground = false,
    )
}

/** How long the check stays before the copy icon returns. Not motion: a reading pause. */
private const val COPIED_HOLD_MS = 1_800L

@Preview
@Composable
private fun WeaveCodeBlockPreview() {
    WeavePreview { WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin") }
}
