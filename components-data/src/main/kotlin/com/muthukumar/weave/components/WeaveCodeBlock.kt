package com.muthukumar.weave.components

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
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
                Box(
                    Modifier.fillMaxWidth().padding(end = Weave.size.touchMin).heightIn(min = Weave.size.touchMin),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CodeText(code, Modifier.fillMaxWidth())
                }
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
    val scrollable by remember { derivedStateOf { scroll.maxValue > 0 } }
    val canStart = remember { derivedStateOf { scroll.value > 0 } }
    val canEnd = remember { derivedStateOf { scroll.maxValue > 0 && scroll.value < scroll.maxValue } }
    val fadeModifier = if (scrollable) {
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val fadePx = fadeLength.toPx().coerceIn(0f, size.width / 2f)
                val opaque = ground.copy(alpha = 1f)
                val clear = opaque.copy(alpha = 0f)
                val fromStart = Brush.horizontalGradient(0f to clear, 1f to opaque, startX = 0f, endX = fadePx)
                val fromEnd = Brush.horizontalGradient(0f to opaque, 1f to clear, startX = size.width - fadePx, endX = size.width)
                onDrawWithContent {
                    drawContent()
                    if (canEnd.value) {
                        drawRect(
                            brush = fromEnd,
                            topLeft = Offset(size.width - fadePx, 0f),
                            size = Size(fadePx, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    if (canStart.value) {
                        drawRect(
                            brush = fromStart,
                            topLeft = Offset(0f, 0f),
                            size = Size(fadePx, size.height),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                }
            }
    } else {
        Modifier
    }
    Box(modifier) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier
                    .padding(horizontal = Weave.space.space3, vertical = Weave.space.space3)
                    .fillMaxWidth()
                    .then(fadeModifier)
                    .horizontalScroll(scroll),
            ) {
                WeaveText(code, style = Weave.type.mono)
            }
        }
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
                    contentDescription = label,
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
