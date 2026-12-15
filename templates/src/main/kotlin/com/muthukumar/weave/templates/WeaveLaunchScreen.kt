package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.weaveHidden
import kotlin.random.Random

/**
 * The in-app branded hand-off after the system splash: [brand] is centred on the theme's `background` until [ready]
 * turns true, then cross-fades to [content] with `Weave.motion.crossDissolve()`. Use it so a cold start shows the
 * app's brand immediately and then its first real screen, without a blank frame between them.
 *
 * With [ready] true on the first frame the screen shows [content] at once: neither [brand] nor the transition is
 * composed. [content] is never composed before [ready] is true. Once [content] has been shown it stays for the life
 * of the screen, also if [ready] turns false again and after a rotation. When Android closed the app in the
 * background, what it had loaded is gone: the brand shows again until [ready], and [content] then gets its saved state. While the brand is fading out
 * it takes no touches and is hidden from accessibility; [content] sits on an opaque `background` so the leaving
 * brand never shows through. [brand] is the app's slot and the app names it for TalkBack (for example a visible app
 * name or a content description on its logo); a decorative logo alone should have no description.
 *
 * There is no minimum display time and no timer inside this template: the system splash covers the cold-start load
 * with the theme's `windowBackground`, and the app sets [ready] as soon as its first frame is ready to draw. A fast
 * start therefore never waits, and a slow one keeps the brand without an arbitrary delay; the doc page shows the
 * theme XML that keeps `windowBackground` and Android 12+ splash colours matching `background` in light and dark.
 *
 * @param ready true when [content] is ready to show; only ever latches the content on, so false afterwards does
 *   nothing.
 * @param modifier applied to the outer screen surface.
 * @param brand the centred brand/logo slot shown before [ready]; the app should name it for TalkBack.
 * @param content the first real screen, composed only once ready and placed on an opaque background.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["launch", "splash", "startup", "brand", "hand-off", "loading", "cold start"],
)
@Composable
public fun WeaveLaunchScreen(
    ready: Boolean,
    modifier: Modifier = Modifier,
    brand: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    // Saved with the process it happened in: a rotation keeps the content, a new process waits for `ready` again,
    // because what the app had loaded is gone.
    var shownIn by rememberSaveable { mutableStateOf(if (ready) launchProcess else null) }
    LaunchedEffect(ready) {
        if (ready) shownIn = launchProcess
    }
    val shown = shownIn == launchProcess
    val motion = Weave.motion
    WeaveSurface(modifier.fillMaxSize(), ground = Weave.colors.background) {
        AnimatedContent(
            targetState = shown,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { motion.crossDissolve() },
            label = "weave-launch-handoff",
        ) { showContent ->
            if (showContent) {
                WeaveSurface(Modifier.fillMaxSize(), ground = Weave.colors.background) {
                    content()
                }
            } else {
                LaunchBrand(leaving = shown, brand = brand)
            }
        }
    }
}

/** The centred brand while it waits, and while it leaves: hidden from TalkBack and covered against touches. */
@Composable
private fun LaunchBrand(
    leaving: Boolean,
    brand: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .weaveHidden(leaving),
        contentAlignment = Alignment.Center,
    ) {
        brand()
        if (leaving) {
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
    }
}

@Preview
@Composable
private fun WeaveLaunchScreenPreview() {
    WeavePreview {
        WeaveLaunchScreen(
            ready = false,
            brand = { WeaveText("Seva", style = Weave.type.display) },
            content = { WeaveText("Home") },
        )
    }
}

/** Tells one run of the app from the next; a test changes it to play a new process. */
internal var launchProcess: Long = Random.nextLong()
