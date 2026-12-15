package com.muthukumar.weave

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/**
 * How wide the window is, in the three sizes a Weave layout is built for. It is the answer to "how many panes fit?",
 * never a device name: a phone on its side and a small tablet are both [Medium].
 */
public enum class WeaveWidthClass {
    /** Narrower than 600dp: one column, and navigation along the bottom. */
    Compact,

    /** 600dp up to 840dp: a list beside its detail, and navigation on a rail. */
    Medium,

    /** 840dp and wider: permanent panes, a permanent drawer, wide sheets and dialogs. */
    Expanded,
}

/**
 * How tall the window is. Only [Compact] changes a layout: it asks for shorter headers and shows less before scrolling.
 */
public enum class WeaveHeightClass {
    /** Shorter than 480dp: a phone in landscape, with shortened bars and no tall hero. */
    Compact,

    /** 480dp up to 900dp: an ordinary phone or a tablet held upright. */
    Medium,

    /** 900dp and taller: a tablet with room for a tall header. */
    Expanded,
}

/**
 * The window the UI is laid out in: its size class, its size, and what is plugged into it. Read it as
 * `Weave.window`; [WeaveTheme] keeps one for the whole screen.
 *
 * Use it to choose a layout ([WeaveWidthClass.Expanded] for panes, an expanded window for a permanent drawer) and to
 * adapt behaviour to the input at hand (`pointer` for hover states, `keyboard` for Enter-to-send). Don't use it to
 * measure: a component still takes its width from its parent.
 *
 * @param width the width class: Compact below 600dp, Medium below 840dp, Expanded from 840dp.
 * @param height the height class: Compact below 480dp, Medium below 900dp, Expanded from 900dp.
 * @param widthDp the window width in dp.
 * @param heightDp the window height in dp.
 * @param pointer true once a mouse, a touchpad or a hovering stylus has been used, and false once a finger touches
 *   the screen. Hover effects are worth showing only when it is true.
 * @param keyboard true when a hardware keyboard is attached, so Enter can submit a form.
 */
@Immutable
public data class WeaveWindow(
    val width: WeaveWidthClass,
    val height: WeaveHeightClass,
    val widthDp: Dp,
    val heightDp: Dp,
    val pointer: Boolean,
    val keyboard: Boolean,
)

/** The boundaries of [WeaveWidthClass]: 600dp and 840dp, compare in dp and never round up a real width to them. */
private const val mediumWidthDp: Float = 600f
private const val expandedWidthDp: Float = 840f

/** The boundaries of [WeaveHeightClass]: 480dp and 900dp. */
private const val mediumHeightDp: Float = 480f
private const val expandedHeightDp: Float = 900f

/** The width class of [width]: 599.6dp is Compact, 600dp is Medium, 839.9dp is Medium, 840dp is Expanded. */
internal fun weaveWidthClass(width: Dp): WeaveWidthClass = when {
    width.value < mediumWidthDp -> WeaveWidthClass.Compact
    width.value < expandedWidthDp -> WeaveWidthClass.Medium
    else -> WeaveWidthClass.Expanded
}

/** The height class of [height]: 479.9dp is Compact, 480dp is Medium, 899.9dp is Medium, 900dp is Expanded. */
internal fun weaveHeightClass(height: Dp): WeaveHeightClass = when {
    height.value < mediumHeightDp -> WeaveHeightClass.Compact
    height.value < expandedHeightDp -> WeaveHeightClass.Medium
    else -> WeaveHeightClass.Expanded
}

/** The window a container of [containerSize] pixels describes at [density]: pixels become dp, then a class. */
internal fun weaveWindow(
    containerSize: IntSize,
    density: Density,
    pointer: Boolean,
    keyboard: Boolean,
): WeaveWindow {
    val widthDp = with(density) { containerSize.width.toDp() }
    val heightDp = with(density) { containerSize.height.toDp() }
    return WeaveWindow(
        width = weaveWidthClass(widthDp),
        height = weaveHeightClass(heightDp),
        widthDp = widthDp,
        heightDp = heightDp,
        pointer = pointer,
        keyboard = keyboard,
    )
}

/** True when a hardware keyboard is attached: a soft-keyboard-only device has neither. */
internal fun weaveKeyboardAttached(configuration: Configuration): Boolean =
    configuration.keyboard != Configuration.KEYBOARD_NOKEYS &&
        configuration.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO

/**
 * What an input event says about the pointer: `true` for a mouse, a touchpad or a stylus held above the screen,
 * `false` for a finger, and `null` for an event that must leave it as it is — a stylus or eraser touching the
 * screen, which says nothing about whether a pointer is available.
 */
internal fun pointerPresence(type: PointerType, pressed: Boolean): Boolean? = when (type) {
    PointerType.Mouse -> true
    PointerType.Touch -> false
    PointerType.Stylus -> if (pressed) null else true
    else -> null
}

/** The window a screen is laid out in; provided by the outermost [WeaveTheme]. Read it as `Weave.window`. */
internal val LocalWeaveWindow = compositionLocalOf<WeaveWindow?> { null }

/** A window forced from outside a theme, for [WeavePreview]: it wins over the real window. */
internal val LocalForcedWeaveWindow = staticCompositionLocalOf<WeaveWindow?> { null }

/**
 * Provides `Weave.window` for the content below. The outermost [WeaveTheme] watches the window and the input;
 * a nested one finds a window already provided and adds nothing, so a dialog or a sheet keeps its screen's window.
 */
@Composable
internal fun ProvideWeaveWindow(content: @Composable () -> Unit) {
    val forced = LocalForcedWeaveWindow.current
    if (forced != null) {
        CompositionLocalProvider(LocalWeaveWindow provides forced, content = content)
    } else if (LocalWeaveWindow.current != null) {
        content()
    } else {
        ObservedWeaveWindow(content)
    }
}

/**
 * The real window: size from the container, and pointer presence from every input event that passes through the
 * root. The content is measured exactly as the Compose root measures it — the constraints go to every child, every
 * child is placed at the origin and the layout is as large as the largest child — so wrapping a screen changes no
 * layout. Events are only observed, never consumed: scrolling and taps reach their components untouched.
 */
@Composable
private fun ObservedWeaveWindow(content: @Composable () -> Unit) {
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val pointer = remember { mutableStateOf(false) }
    val keyboard = remember(configuration) { weaveKeyboardAttached(configuration) }
    val pxPerDp = density.density
    val window = remember(containerSize, pxPerDp, pointer.value, keyboard) {
        weaveWindow(containerSize, density, pointer.value, keyboard)
    }
    CompositionLocalProvider(LocalWeaveWindow provides window) {
        Layout(
            content = content,
            modifier = Modifier.observePointer(pointer),
        ) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            layout(
                width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth,
                height = placeables.maxOfOrNull { it.height } ?: constraints.minHeight,
            ) {
                placeables.forEach { it.place(0, 0) }
            }
        }
    }
}

/** Watches every pointer event on the way down and records whether the last input came from a pointer. */
private fun Modifier.observePointer(pointer: MutableState<Boolean>): Modifier = pointerInput(pointer) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: continue
            // A lift reports `pressed = false` too; only the event before it tells a lifted stylus from a hovering one.
            val next = pointerPresence(change.type, change.pressed || change.previousPressed) ?: continue
            if (pointer.value != next) pointer.value = next
        }
    }
}

/**
 * Caps content at a comfortable reading width and centres it, so a form or an article stays readable on a tablet
 * instead of stretching across the screen. It fills the width it is given up to [max].
 *
 * Use it to cap reading content (text, forms, settings groups) on a wide window. Don't use it for a layout that
 * should use the whole window — a board, a table, a chart — or for a single control.
 *
 * @param max the widest the content may grow; the theme's `contentMaxWidth` (640dp) by default.
 */
@Composable
public fun Modifier.weaveContentWidth(max: Dp = Weave.size.contentMaxWidth): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()
