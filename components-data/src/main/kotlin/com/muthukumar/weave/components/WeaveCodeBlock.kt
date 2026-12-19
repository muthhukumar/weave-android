package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The copy icon's press scale, matching an icon button. */
private const val COPY_PRESS_SCALE = 0.88f

/**
 * A block of code: mono type on a raised ground, scrolling sideways for long lines with a soft edge fade only on
 * the side where more content lies, and a copy button that swaps its icon through. With a language, a header
 * shows the language and the copy button above a divider; without one, a compact form places the button at the
 * top end without a header or divider and never over readable code.
 *
 * @param code the code.
 * @param modifier applied to the block.
 * @param language an optional language label ("kotlin").
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Compact form without language (no header or divider, button at top end clear of code); animated copy icon; " +
        "soft edge fade on the side with more content",
)
@Composable
public fun WeaveCodeBlock(code: String, modifier: Modifier = Modifier, language: String? = null) {
    val ground = Weave.colors.surfaceRaised
    WeaveSurface(
        modifier.fillMaxWidth(),
        shape = Weave.shapes.container,
        ground = ground,
        lift = WeaveLift.Raised,
        propagateMinConstraints = true,
    ) {
        if (!language.isNullOrBlank()) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = Weave.space.space3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeaveText(
                        language,
                        Modifier.weight(1f),
                        style = Weave.type.caption,
                        color = Weave.colors.textSecondary,
                        maxLines = 1,
                    )
                    CopyAction(code)
                }
                WeaveDivider()
                CodeText(code, Modifier.fillMaxWidth())
            }
        } else {
            Box(Modifier.fillMaxWidth()) {
                CodeText(code, Modifier.fillMaxWidth().padding(end = Weave.size.touchMin))
                CopyAction(code, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@Composable
private fun CodeText(code: String, modifier: Modifier) {
    val scroll = rememberScrollState()
    val ground = Weave.colors.surfaceRaised
    val fadeLength = Weave.space.space6
    Box(modifier) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scroll)
                    .padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
            ) {
                WeaveText(code, style = Weave.type.mono)
            }
        }
        Box(
            Modifier.matchParentSize().drawWithCache {
                val fadePx = fadeLength.toPx()
                val startBrush = Brush.horizontalGradient(
                    listOf(ground, ground.copy(alpha = 0f)),
                    startX = 0f,
                    endX = fadePx,
                )
                val endBrush = Brush.horizontalGradient(
                    listOf(ground.copy(alpha = 0f), ground),
                    startX = size.width - fadePx,
                    endX = size.width,
                )
                onDrawBehind {
                    if (scroll.maxValue > 0 && scroll.value < scroll.maxValue) {
                        drawRect(endBrush, Offset(size.width - fadePx, 0f), Size(fadePx, size.height))
                    }
                    if (scroll.value > 0) {
                        drawRect(startBrush, Offset(0f, 0f), Size(fadePx, size.height))
                    }
                }
            },
        )
    }
}

/** The code block's copy button: copies [code], swaps to a check through a fade, then returns after a moment. */
@Composable
private fun CopyAction(code: String, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    val motion = Weave.motion
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(Weave.timing.confirmHold)
            copied = false
        }
    }
    val source = remember { MutableInteractionSource() }
    val label = if (copied) "Copied" else "Copy code"
    val copy = {
        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Code", code))) }
        haptics.confirm()
        copied = true
    }
    Box(
        modifier
            .size(Weave.size.touchMin)
            .semantics { contentDescription = label }
            .weaveInteractive(WeaveAction.Click(copy, label = label), source),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(Weave.size.controlSm),
            shape = Weave.shapes.pill,
            ground = Color.Transparent,
            contentColor = Weave.colors.textSecondary,
            contentAlignment = Alignment.Center,
            interaction = remember(source) {
                WeaveInteraction(source, WeaveIndication.PressScale, pressScale = COPY_PRESS_SCALE)
            },
        ) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = { motion.fadeThrough() },
                contentAlignment = Alignment.Center,
                label = "weave-code-copy",
            ) { done ->
                WeaveIcon(
                    if (done) Weave.icons.check else Weave.icons.copy,
                    contentDescription = null,
                    size = Weave.size.iconSm,
                    tint = Weave.colors.textSecondary,
                )
            }
        }
    }
}

@Preview
@Composable
private fun WeaveCodeBlockPreview() {
    WeavePreview { WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin") }
}
