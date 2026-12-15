package com.muthukumar.weave.catalog.demos

import androidx.activity.BackEventCompat
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.LocalWeaveAnimatedVisibilityScope
import com.muthukumar.weave.components.LocalWeaveSharedTransitionScope
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveSlider
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.rememberWeaveScreensState

/** The catalog demo of [WeaveScreens]: a stack, a hand-driven predictive back and shared bounds. */
@Composable
internal fun WeaveScreensDemo() {
    val screens = rememberWeaveScreensState("Inbox")
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    var progress by remember { mutableFloatStateOf(0f) }
    var gesture by remember { mutableStateOf(false) }
    fun event(p: Float) = BackEventCompat(0f, 0f, p, BackEventCompat.EDGE_LEFT)
    DemoColumn {
        DemoSection("Stack") {
            ScreenFrame(Weave.space.space18 * 3) {
                WeaveScreens(screens, Modifier.fillMaxSize()) { page ->
                    Column(
                        Modifier.fillMaxSize().padding(Weave.space.space3),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveText(page, style = Weave.type.headline)
                        WeaveText("Every open page keeps its scroll position and its typed text.", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        when (page) {
                            "Inbox" -> WeaveButton("Open message", { screens.push("Message") })
                            "Message" -> WeaveButton("Reply", { screens.push("Reply") })
                            else -> WeaveButton("Send", { screens.pop() })
                        }
                        if (screens.stack.size > 1) {
                            WeaveButton("Back", { screens.pop() }, kind = WeaveButtonKind.Secondary)
                        }
                    }
                }
            }
        }
        DemoSection("Predictive back") {
            WeaveText(
                "Drag to peek at the screen below; let go at the end to go back, or cancel to stay.",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
            WeaveSlider(progress, { value ->
                progress = value
                val d = dispatcher ?: return@WeaveSlider
                if (screens.stack.size <= 1) return@WeaveSlider
                if (!gesture) {
                    d.dispatchOnBackStarted(event(0f))
                    gesture = true
                }
                if (value >= 1f) {
                    d.onBackPressed()
                    gesture = false
                    progress = 0f
                } else {
                    d.dispatchOnBackProgressed(event(value))
                }
            })
            WeaveButton(
                "Cancel peek",
                {
                    if (gesture) dispatcher?.dispatchOnBackCancelled()
                    gesture = false
                    progress = 0f
                },
                kind = WeaveButtonKind.Secondary,
                enabled = gesture,
            )
        }
        DemoSection("Shared bounds") {
            val cards = rememberWeaveScreensState("Card")
            ScreenFrame(Weave.space.space18 * 2) {
                WeaveScreens(cards, Modifier.fillMaxSize()) { page ->
                    val shared = LocalWeaveSharedTransitionScope.current
                    val visibility = LocalWeaveAnimatedVisibilityScope.current
                    if (shared != null && visibility != null) {
                        with(shared) {
                            val state = rememberSharedContentState("demo-card")
                            val bounds = Modifier.sharedBounds(state, visibility, boundsTransform = Weave.motion.sharedBounds())
                            if (page == "Card") {
                                WeaveCard(
                                    bounds.fillMaxWidth().padding(Weave.space.space3),
                                    onClick = { cards.push("Detail") },
                                ) {
                                    WeaveText("Weekly review", style = Weave.type.title)
                                    WeaveText("Tap to open", style = Weave.type.caption, color = Weave.colors.textSecondary)
                                }
                            } else {
                                WeaveCard(
                                    bounds.fillMaxSize().padding(Weave.space.space2),
                                    onClick = { cards.pop() },
                                ) {
                                    WeaveText("Weekly review", style = Weave.type.title)
                                    WeaveText("14 tasks done, 2 carried over", style = Weave.type.caption, color = Weave.colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
