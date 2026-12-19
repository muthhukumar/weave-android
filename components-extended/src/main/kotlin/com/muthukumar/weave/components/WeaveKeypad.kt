package com.muthukumar.weave.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The tag of a keypad key, followed by its digit or "delete". */
internal const val KEYPAD_KEY_TAG = "weave-keypad-key"

/** The tag of the delete key. */
internal const val KEYPAD_DELETE_TAG = "$KEYPAD_KEY_TAG-delete"

/** The tag of a digit key. */
internal fun keypadDigitTag(digit: Char): String = "$KEYPAD_KEY_TAG-$digit"

private const val DELETE_DESCRIPTION = "Delete"

/** How many repeat steps fit in the system long-press delay: about 100 ms between deletes on a held backspace. */
private const val REPEAT_STEPS = 4

/**
 * A numeric keypad of 3 × 4 round keys: 1 to 9, a left slot, 0 and backspace. It always reads left to right, also
 * in a right-to-left layout.
 *
 * Keys are 64 dp and shrink together on a low or narrow window, never under the 48 dp touch target; in a wider
 * place the pad stands in the middle. Every key
 * answers at once: fast taps and two fingers on two keys each give their own digit, and each key plays one `tick()`.
 * Holding backspace repeats, deleting a digit at a time with one `tick()` each, and stops when the finger leaves the
 * key or [enabled] turns false. Keys are buttons named "1", "2" … "0" and "Delete", and a hardware keyboard reaches
 * them with Tab in reading order.
 *
 * An empty [leftKey] keeps its space and says nothing to a screen reader; use it for a biometric button. For the
 * dots above the pad use [WeavePinDots]; for an editable SMS code use [WeaveCodeField].
 *
 * @param onDigit called with the digit '0'..'9' when its key is pressed.
 * @param onBackspace called once for a tap, and once per deleted digit while the delete key is held.
 * @param modifier applied to the keypad grid.
 * @param leftKey the bottom-left key's content, or null for an empty silent slot.
 * @param enabled false ignores the pad's own keys, blocks Tab focus and stops a held backspace. [leftKey] is yours:
 *   disable what you put there yourself, or leave it on (unlocking by fingerprint while the PIN is blocked).
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["keypad", "numeric keyboard", "pin pad", "digit keys", "lock screen", "passcode"],
)
@Composable
public fun WeaveKeypad(
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    leftKey: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    val desired = Weave.space.space14 + Weave.space.space2
    val gap = Weave.space.space2
    val min = Weave.size.touchMin
    val policy = remember(desired, gap, min) { KeypadPolicy(desired, gap, min) }
    Layout(
        modifier = modifier,
        content = {
            for (digit in '1'..'9') {
                KeypadDigit(digit, enabled, onDigit)
            }
            Box(contentAlignment = Alignment.Center) {
                if (leftKey != null) leftKey()
            }
            KeypadDigit('0', enabled, onDigit)
            KeypadBackspace(enabled, onBackspace, Modifier.testTag(KEYPAD_DELETE_TAG))
        },
        measurePolicy = policy,
    )
}

@Composable
private fun KeypadDigit(
    digit: Char,
    enabled: Boolean,
    onDigit: (Char) -> Unit,
) {
    val c = Weave.colors
    val latestOnDigit by rememberUpdatedState(onDigit)
    val latestHaptics by rememberUpdatedState(Weave.haptics)
    val down = remember { KeyDown() }
    val press: () -> Unit = {
        latestOnDigit(digit)
        latestHaptics.tick()
    }
    val latestPress by rememberUpdatedState(press)
    WeaveSurface(
        // The gesture answers on finger-down through the pointer input below; this click stays for keyboard and
        // screen-reader activation and suppresses the lift that follows a pointer press.
        action = WeaveAction.Click({
            if (down.handled) down.handled = false else latestPress()
        }),
        indication = WeaveIndication.PressScale,
        modifier = Modifier
            .testTag(keypadDigitTag(digit))
            .pointerInput(enabled, digit) {
                if (!enabled) return@pointerInput
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        down.handled = true
                        latestPress()
                        var pressed = true
                        try {
                            while (pressed) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                pressed = event.changes.any { it.pressed }
                            }
                        } finally {
                            // Cancelled while the finger is still down (the last digit disables the pad): reset now so
                            // the next screen-reader or keyboard activation is not swallowed.
                            if (pressed) down.handled = false
                        }
                        launch {
                            withFrameNanos { }
                            down.handled = false
                        }
                    }
                }
            },
        enabled = enabled,
        shape = Weave.shapes.round,
        ground = if (enabled) c.controlGround else c.controlGround.copy(alpha = c.controlGround.alpha * Weave.opacity.dimmed),
        contentColor = if (enabled) c.text else c.textTertiary,
        contentAlignment = Alignment.Center,
    ) {
        FitText(
            text = digit.toString(),
            style = Weave.type.figure,
            color = if (enabled) c.text else c.textTertiary,
        )
    }
}

private class KeyDown {
    var handled = false
}

private class BackspacePress {
    var handled = false
}

@Composable
private fun KeypadBackspace(
    enabled: Boolean,
    onBackspace: () -> Unit,
    modifier: Modifier,
) {
    val c = Weave.colors
    val latestBackspace by rememberUpdatedState(onBackspace)
    val latestHaptics by rememberUpdatedState(Weave.haptics)
    val press = remember { BackspacePress() }
    val viewConfiguration = LocalViewConfiguration.current
    val holdDelay = viewConfiguration.longPressTimeoutMillis
    val repeatEvery = (holdDelay / REPEAT_STEPS).coerceAtLeast(1L)
    val deleteOnce: () -> Unit = {
        latestBackspace()
        latestHaptics.tick()
    }
    val latestDelete by rememberUpdatedState(deleteOnce)
    WeaveSurface(
        // As on the digits, the pointer gesture answers at finger-down and this click stays for keyboard and
        // screen-reader activation, suppressing the lift that follows a pointer press.
        action = WeaveAction.Click({
            if (press.handled) press.handled = false else latestDelete()
        }),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier.pointerInput(enabled, holdDelay, repeatEvery) {
            if (!enabled) return@pointerInput
            coroutineScope {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    press.handled = true
                    latestDelete()
                    var inside = true
                    var pressed = true
                    val repeatJob = launch {
                        delay(holdDelay)
                        while (inside && pressed) {
                            latestDelete()
                            delay(repeatEvery)
                        }
                    }
                    try {
                        while (pressed) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            pressed = change.pressed
                            if (pressed) {
                                val p = change.position
                                if (p.x < 0f || p.y < 0f || p.x > size.width || p.y > size.height) {
                                    inside = false
                                    repeatJob.cancel()
                                }
                            }
                        }
                    } finally {
                        repeatJob.cancel()
                        if (pressed) press.handled = false
                    }
                    // Let the lift's click reach the button first; then the next tap or keyboard press works.
                    launch {
                        withFrameNanos { }
                        press.handled = false
                    }
                }
            }
        },
        enabled = enabled,
        shape = Weave.shapes.round,
        ground = Color.Transparent,
        contentColor = if (enabled) c.text else c.textTertiary,
        contentAlignment = Alignment.Center,
    ) {
        WeaveIcon(
            icon = Weave.icons.backspace,
            contentDescription = DELETE_DESCRIPTION,
            tint = if (enabled) c.text else c.textTertiary,
            size = Weave.size.iconLg,
        )
    }
}

/** 3 × 4 keys: 64 dp (shrunk together on a low or narrow window, never under 48 dp), left to right in every layout. */
private class KeypadPolicy(
    private val desiredCell: Dp,
    private val gap: Dp,
    private val minCell: Dp,
) : MeasurePolicy {
    private fun cellSize(
        width: Int,
        height: Int,
        boundedWidth: Boolean,
        boundedHeight: Boolean,
        desired: Int,
        gapPx: Int,
        minPx: Int,
    ): Int {
        val widthFit = if (boundedWidth) ((width - 2 * gapPx).coerceAtLeast(0) / 3) else Int.MAX_VALUE
        val heightFit = if (boundedHeight) ((height - 3 * gapPx).coerceAtLeast(0) / 4) else Int.MAX_VALUE
        return minOf(desired, widthFit, heightFit).coerceAtLeast(minPx)
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        val minPx = minCell.roundToPx()
        val cell = cellSize(
            constraints.maxWidth, constraints.maxHeight, constraints.hasBoundedWidth, constraints.hasBoundedHeight,
            desired, gapPx, minPx,
        )
        val totalWidth = 3 * cell + 2 * gapPx
        val totalHeight = 4 * cell + 3 * gapPx
        val width = totalWidth.coerceAtLeast(constraints.minWidth)
        val height = totalHeight.coerceAtLeast(constraints.minHeight)
        val placeables = measurables.mapIndexed { index, measurable ->
            if (index == LEFT_INDEX) {
                measurable.measure(Constraints(maxWidth = cell, maxHeight = cell))
            } else {
                measurable.measure(Constraints.fixed(cell, cell))
            }
        }
        return layout(width, height) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            fun place(index: Int, visualLeft: Int, top: Int, w: Int, h: Int) {
                // Keys always read left to right: undo placeRelative's mirror in RTL.
                val left = (width - totalWidth) / 2 + visualLeft
                val x = if (rtl) width - left - w else left
                placeables[index].placeRelative(x, top)
            }
            for (i in 0 until 9) {
                place(i, (i % 3) * (cell + gapPx), (i / 3) * (cell + gapPx), cell, cell)
            }
            val slot = placeables[LEFT_INDEX]
            place(
                LEFT_INDEX,
                (cell - slot.width) / 2,
                3 * (cell + gapPx) + (cell - slot.height) / 2,
                slot.width,
                slot.height,
            )
            place(ZERO_INDEX, cell + gapPx, 3 * (cell + gapPx), cell, cell)
            place(DELETE_INDEX, 2 * (cell + gapPx), 3 * (cell + gapPx), cell, cell)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        maxIntrinsicWidth(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        return 3 * desired + 2 * gapPx
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        val minPx = minCell.roundToPx()
        val cell = cellSize(width, Constraints.Infinity, width != Constraints.Infinity, false, desired, gapPx, minPx)
        return 4 * cell + 3 * gapPx
    }

    private companion object {
        const val LEFT_INDEX = 9
        const val ZERO_INDEX = 10
        const val DELETE_INDEX = 11
    }
}

@Preview
@Composable
private fun WeaveKeypadPreview() {
    WeavePreview { WeaveKeypad({}, {}) }
}

@Preview
@Composable
private fun WeaveKeypadWithBiometricsPreview() {
    WeavePreview {
        WeaveKeypad({}, {}, leftKey = { WeaveIcon(Weave.icons.fingerprint, contentDescription = null) })
    }
}
