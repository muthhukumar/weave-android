package com.muthukumar.weave.templates

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveTemplate
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.components.WeaveBullet
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible
import com.muthukumar.weave.weaveContentWidth
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The neutral second explanation shown when the person has already denied access once. */
private const val DENIED_EXPLANATION = "Allow it now, or continue without it."

/** The explanation shown when Android will no longer ask and the permission can only be turned on in Settings. */
private const val DENIED_FOREVER_EXPLANATION = "Permission is off. Turn it on in Settings."

/** The short confirmation shown when access was granted; the app moves on by itself. */
private const val GRANTED_CONFIRMATION = "Permission granted. You're all set."

private const val OPEN_SETTINGS_LABEL = "Open settings"

/** The primary action's tag, for keyboard-focus snapshots. */
internal const val PERMISSION_PRIMARY_TAG = "weave-permission-primary"

/** The secondary action's tag, for tests that check its presence and room. */
internal const val PERMISSION_SKIP_TAG = "weave-permission-skip"

/** Where a permission request stands; [WeavePermissionScreen] changes its words and actions to match. */
public enum class WeavePermissionState {
    /** The permission hasn't been asked for yet: the rationale, Allow and Not now. */
    NotAsked,

    /** The person denied once: the rationale with a second short explanation, Allow and Not now. */
    Denied,

    /** Android won't ask again: Open settings replaces Allow and calls only `onOpenSettings`. */
    DeniedForever,

    /** Access is granted: a short confirmation and no actions; the app moves on by itself. */
    Granted,
}

/**
 * A permission rationale screen: an icon, a heading title, a message, optional bullet points and Allow / Not now,
 * changing its words and actions with [WeavePermissionState]. Use it before asking for a runtime permission so the
 * person knows why the app needs it.
 *
 * This screen asks for nothing itself and never checks Android's permission state: the app requests the permission
 * with `rememberLauncherForActivityResult` in [onRequest], opens the system settings page in [onOpenSettings] and
 * passes the resulting [state] back in. With [onRequest] the app starts the request; the template locks Allow until
 * the state changes or the screen is resumed again, so two quick taps call [onRequest] once while a permission
 * dialog that was dismissed without a change leaves Allow usable as soon as the screen is resumed. When no dialog
 * opened at all, Allow works again after the system double-tap time. The same guard
 * covers Open settings. [onSkip] is optional; with null there is no second button and no gap.
 *
 * **States.** [WeavePermissionState.NotAsked] shows [title], [message], [bullets], Allow and Not now. [Denied] shows
 * the same with a second short neutral sentence added under [message] (the frozen signature has no parameter for it;
 * a `deniedMessage: String?` parameter would let apps tailor and localize that explanation). [DeniedForever] keeps
 * the same layout but the primary button reads "Open settings" and calls only [onOpenSettings]. [Granted] replaces
 * the rationale with a short confirmation, shows no buttons at all and leaves the screen: the app observes [state]
 * and navigates on by itself.
 *
 * **Changing state and motion.** When [state] changes while the screen is open (for example coming back from
 * Settings), the content swaps with `fadeThrough`, the buttons keep their place and a polite live region announces
 * the new message once. Outgoing words are hidden from accessibility during the swap. Each screen scrolls its own
 * content when it is taller than the room (200 % text on 320 dp, a landscape phone with a side cutout, long Tamil or
 * Hindi copy) while the buttons stay visible clear of the navigation bar. From Medium width on, the content is
 * capped at `Weave.size.contentMaxWidth` and centred, so the buttons aren't as wide as the window. System Back isn't
 * handled by this template; the app or system does.
 *
 * @param title the rationale's heading.
 * @param message one sentence saying what the permission is for.
 * @param state where the request stands: NotAsked, Denied, DeniedForever or Granted.
 * @param onRequest asks the app to start the permission request (usually `rememberLauncherForActivityResult`);
 *   called once per tap lock and never in [WeavePermissionState.DeniedForever] or [WeavePermissionState.Granted].
 * @param onOpenSettings asks the app to open this permission's system settings page; called by Open settings in
 *   [WeavePermissionState.DeniedForever] only.
 * @param onSkip called by Not now; null removes the second button and its gap.
 * @param modifier applied to the outer screen.
 * @param icon the permission's decorative icon (usually a bell for notifications); ignored in Granted, which shows a
 *   check mark.
 * @param bullets optional reasons shown under the message, each with a decorative icon.
 * @param allowText the Allow button's label in NotAsked and Denied.
 * @param skipText the Not now button's label.
 */
@WeaveTemplate(
    WeaveTemplateKind.Entry,
    since = "0.2.0",
    keywords = ["permission", "notification", "allow", "rationale", "denied", "open settings", "privacy", "consent"],
)
@Composable
public fun WeavePermissionScreen(
    title: String,
    message: String,
    state: WeavePermissionState,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onSkip: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector = Weave.icons.bell,
    bullets: List<WeaveBullet> = emptyList(),
    allowText: String = "Allow",
    skipText: String = "Not now",
) {
    val scope = rememberCoroutineScope()
    val motion = Weave.motion
    val doubleTapTime = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val latestRequest by rememberUpdatedState(onRequest)
    val latestOpen by rememberUpdatedState(onOpenSettings)
    val latestSkip by rememberUpdatedState(onSkip)
    val latestState by rememberUpdatedState(state)
    // Locked for the state the request started in; a new state or a resume unlocks it.
    var lockedForState by remember { mutableStateOf<WeavePermissionState?>(null) }
    var skipLocked by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) lockedForState = null
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(state) { lockedForState = null }

    // Android can answer without a dialog. Then the screen never pauses and no resume would unlock the button.
    fun unlockIfNothingOpened() {
        scope.launch {
            delay(doubleTapTime)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) lockedForState = null
        }
    }

    val requestOnce: () -> Unit = {
        val now = latestState
        if (now != WeavePermissionState.Granted && now != WeavePermissionState.DeniedForever && lockedForState != now) {
            lockedForState = now
            latestRequest()
            unlockIfNothingOpened()
        }
    }
    val openSettingsOnce: () -> Unit = {
        val now = latestState
        if (now == WeavePermissionState.DeniedForever && lockedForState != now) {
            lockedForState = now
            latestOpen()
            unlockIfNothingOpened()
        }
    }
    val skipOnce: () -> Unit = {
        val now = latestState
        if (now != WeavePermissionState.Granted && !skipLocked) {
            skipLocked = true
            latestSkip?.invoke()
            scope.launch {
                delay(doubleTapTime)
                skipLocked = false
            }
        }
    }

    // Each state keeps the words it was shown with, so a page that fades out doesn't take the next one's.
    val words = remember { mutableMapOf<WeavePermissionState, PermissionWords>() }
    words[state] = PermissionWords(icon, title, message, bullets)

    WeaveScaffold(modifier = modifier, contentWindowInsets = WindowInsets(0, 0, 0, 0)) {
        Column(
            Modifier
                .fillMaxSize()
                .weaveContentWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            AnimatedContent(
                targetState = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                transitionSpec = { motion.fadeThrough() },
                contentAlignment = Alignment.Center,
                label = "weave-permission-body",
            ) { shown ->
                Box(Modifier.fillMaxSize().weaveHidden(shown != state)) {
                    PermissionBody(
                        state = shown,
                        words = words[shown] ?: words.getValue(state),
                    )
                }
            }
            WeaveVisible(if (state != WeavePermissionState.Granted) state else null) { shown ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weaveHidden(shown != state)
                        .focusProperties { canFocus = shown == state }
                        .padding(
                            start = Weave.space.screenGutter,
                            end = Weave.space.screenGutter,
                            top = Weave.space.space4,
                            bottom = Weave.space.space4,
                        ),
                ) {
                    WeaveButton(
                        text = if (shown == WeavePermissionState.DeniedForever) OPEN_SETTINGS_LABEL else allowText,
                        onClick = if (shown == WeavePermissionState.DeniedForever) openSettingsOnce else requestOnce,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusProperties { canFocus = shown == state }
                            .testTag(PERMISSION_PRIMARY_TAG),
                        fullWidth = true,
                    )
                    WeaveVisible(if (onSkip != null) skipText else null) { label ->
                        WeaveButton(
                            text = label,
                            onClick = skipOnce,
                            modifier = Modifier
                                .padding(top = Weave.space.space2)
                                .fillMaxWidth()
                                .focusProperties { canFocus = shown == state }
                                .testTag(PERMISSION_SKIP_TAG),
                            kind = WeaveButtonKind.Text,
                            fullWidth = true,
                        )
                    }
                }
            }
        }
    }
}

private data class PermissionWords(val icon: ImageVector, val title: String, val message: String, val bullets: List<WeaveBullet>)

/** The rationale or the grant confirmation in the middle of the room above the buttons. */
@Composable
private fun PermissionBody(
    state: WeavePermissionState,
    words: PermissionWords,
) {
    val (icon, title, message, bullets) = words
    val space = Weave.space
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("weave-permission-scroll"),
        contentPadding = PaddingValues(
            start = space.screenGutter,
            end = space.screenGutter,
            top = space.space4,
            bottom = space.space4,
        ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "content") {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space.space5),
            ) {
                if (state == WeavePermissionState.Granted) {
                    WeaveIconTile(Weave.icons.check)
                    WeaveText(
                        text = GRANTED_CONFIRMATION,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weaveHeading()
                            .weaveLiveRegion(),
                        style = Weave.type.headline,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    WeaveIconTile(icon)
                    WeaveText(
                        text = title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weaveHeading(),
                        style = Weave.type.display,
                        textAlign = TextAlign.Center,
                    )
                    val explanation = when (state) {
                        WeavePermissionState.Denied -> DENIED_EXPLANATION
                        WeavePermissionState.DeniedForever -> DENIED_FOREVER_EXPLANATION
                        else -> null
                    }
                    val body = if (explanation == null) message else "$message\n\n$explanation"
                    WeaveText(
                        text = body,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weaveLiveRegion(),
                        style = Weave.type.body,
                        color = Weave.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (bullets.isNotEmpty()) {
                        // As wide as its longest line: the reasons stand together under the centred title.
                        Column(
                            Modifier.width(IntrinsicSize.Max),
                            verticalArrangement = Arrangement.spacedBy(space.space5),
                        ) {
                            val indexed = bullets.withIndex().toList()
                            WeaveForEach(indexed, key = { it.index }) { (_, bullet) ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(space.space3),
                                ) {
                                    WeaveIconTile(bullet.icon)
                                    WeaveText(
                                        text = bullet.text,
                                        modifier = Modifier.weight(1f),
                                        color = Weave.colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeavePermissionScreenPreview() {
    WeavePreview {
        WeavePermissionScreen(
            title = "Stay on top of your bills",
            message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
            state = WeavePermissionState.NotAsked,
            onRequest = {},
            onOpenSettings = {},
            onSkip = {},
            bullets = listOf(
                WeaveBullet(Weave.icons.bell, "Due-date reminders"),
                WeaveBullet(Weave.icons.receipt, "Payment confirmations"),
            ),
        )
    }
}

@Preview
@Composable
private fun WeavePermissionScreenGrantedPreview() {
    WeavePreview {
        WeavePermissionScreen(
            title = "Stay on top of your bills",
            message = "Allow Seva to send payment reminders for bills like ₹1,240 due Friday.",
            state = WeavePermissionState.Granted,
            onRequest = {},
            onOpenSettings = {},
            onSkip = null,
        )
    }
}
