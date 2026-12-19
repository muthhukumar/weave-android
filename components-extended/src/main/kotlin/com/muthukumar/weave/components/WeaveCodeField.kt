package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBasicField
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import com.muthukumar.weave.weaveStateDescription
import kotlin.math.abs
import kotlinx.coroutines.delay

/** The tag of the one hidden text field. */
internal const val CODE_FIELD_TAG = "weave-code-field"

/** The tag of a code cell, followed by its index. */
internal const val CODE_CELL_TAG = "weave-code-cell"

/** The tag of the row of cells. */
internal const val CODE_ROW_TAG = "weave-code-row"

/** The tag of a digit inside a cell, followed by its index. */
internal const val CODE_DIGIT_TAG = "weave-code-digit"

private const val CODE_DOT = "\u2022"

/**
 * A row of cells for a one-time code or verification number, backed by one real text field so the keyboard,
 * autofill, paste and a screen reader all see a single field.
 *
 * Typing on a number keyboard keeps only digits: spaces and dashes in a pasted "123 456" or "123-456" drop out
 * and Devanagari, Tamil and other Unicode digits become 0 to 9. With a text keyboard letters stay as typed. Longer
 * text is cut at [length]. A value the app passes in may be longer or contain other signs; at most [length]
 * characters are shown and nothing is called back because of it. The cursor is always at the end, and a tap anywhere
 * on the row focuses the field and opens the keyboard.
 *
 * The cells share the row's width with equal gaps and shrink on a narrow window, never wrapping or scrolling; on a
 * wide window they stay [Weave.size.touchMin] square and do not stretch. A cell's digit grows with the font scale
 * until it would be cut in its cell, then it stops growing. The cells stay left to right in a right-to-left layout.
 *
 * The text field is named [label] and carries "N of M entered" as its state. The cells are
 * hidden from a screen reader so the code is said once, and the message is announced when it arrives; with [secure] the field is a password and its text is masked,
 * so no digit is in the semantics text. [onComplete] runs once each time the code becomes full through the user's
 * typing, paste or autofill, also when a full code is replaced by another one: not for a value that is full at the start, not after rotation or recomposition, and not
 * for a value the app sets itself. Deleting a digit and typing it again fires it once more.
 *
 * When [error] arrives or changes to another text the row shakes sideways once, the cells turn `danger` and
 * [Weave.haptics] plays `reject()` once; an error present at the start, after rotation or on recomposition does not
 * repeat. The shake moves only the drawing and is skipped under reduce motion, while the haptic stays. Editing the
 * code dismisses the message only while the code is incomplete: when the code is full again and [error] is still set,
 * the message shows, shakes and announces again. Apps normally clear [error] in [onValueChange] as the person edits,
 * so a new wrong code is a new error; clearing it and setting the same text again is also a new arrival. The message
 * opens and closes with motion and keeps its words while closing.
 *
 * Use it for an SMS code or verification code. For a PIN pad with a keypad use [WeaveKeypad] and [WeavePinDots].
 *
 * @param value the code, owned by the app.
 * @param onValueChange called with the cleaned code when the user types, pastes or autofills.
 * @param modifier applied to the column holding the row and the message.
 * @param length the number of cells (at least 1; 4 to 8 fit a 320 dp screen whole).
 * @param onComplete called with the full code each time the user makes it full.
 * @param error the error message below the row, or null for no error.
 * @param enabled false greys the field out, takes no focus and blocks input.
 * @param secure true masks the cells and the text field with dots and marks the field as a password.
 * @param label the field's screen-reader name.
 * @param keyboardType the keyboard to show; number types keep digits only, text types keep letters as typed.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["otp", "verification code", "one time code", "pin", "passcode", "sms code", "code field"],
)
@Composable
public fun WeaveCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    onComplete: (String) -> Unit = {},
    error: String? = null,
    enabled: Boolean = true,
    secure: Boolean = false,
    label: String = "Verification code",
    keyboardType: KeyboardType = KeyboardType.NumberPassword,
) {
    val c = Weave.colors
    val space = Weave.space
    val haptics = Weave.haptics
    val cells = length.coerceAtLeast(1)
    val numeric = keyboardType.isNumeric()
    val shownFromApp = remember(value, cells, numeric) { sanitizeCode(value, numeric).take(cells) }
    val memory = remember { CodeFieldMemory(shownFromApp) }
    val shown = memory.display(shownFromApp)
    val revision = memory.revision
    val latestExternal by rememberUpdatedState(shownFromApp)
    LaunchedEffect(revision) {
        if (revision == 0 || !memory.hasPending()) return@LaunchedEffect
        // A late answer within a beat keeps the typed digits; one that never comes goes back to the app's value.
        delay(Weave.timing.searchDebounce)
        memory.refused(latestExternal, revision)
    }
    // Not from an interaction source: one that gets the focus as the screen opens tells nobody who listens a moment later.
    var focused by remember { mutableStateOf(false) }
    val errorMessage = error?.takeIf { it.isNotEmpty() }
    var dismissedError by remember(errorMessage) { mutableStateOf(false) }
    val shownError = errorMessage.takeUnless { dismissedError }
    val hasError = shownError != null
    val count = shown.text.length
    val stateText = "$count of $cells entered"
    val active = if (count < cells) count else cells - 1
    val figure = Weave.type.figure
    val cellSize = Weave.size.touchMin
    val cellGap = space.space1
    val cellsPolicy = remember(cells, cellSize, cellGap) { CodeCellsPolicy(cells, cellSize, cellGap) }
    val sizingPolicy = remember(cells, cellSize, cellGap) { CodeFieldSizingPolicy(cells, cellSize, cellGap) }
    val ground = if (enabled) c.surface else c.controlGround
    val digitInk = if (enabled) c.text else c.textDisabled

    Column(modifier) {
        Layout(
            content = {
                WeaveBasicField(
                    value = shown,
                    onValueChange = { next ->
                        val changed = memory.edit(next, numeric, cells, enabled, onValueChange, onComplete)
                        if (changed && errorMessage != null) dismissedError = memory.length < cells
                    },
                    modifier = Modifier
                        .testTag(CODE_FIELD_TAG)
                        .onFocusChanged { focused = it.isFocused }
                        .weaveStateDescription(stateText),
                    style = figure,
                    color = Color.Transparent,
                    enabled = enabled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
                    visualTransformation = if (secure) PasswordVisualTransformation() else VisualTransformation.None,
                    semanticLabel = label,
                    semanticHelper = stateText,
                    semanticError = shownError,
                    contentType = ContentType.SmsOtpCode,
                    decoration = { inner ->
                        Box {
                            Layout(
                                modifier = Modifier
                                    .testTag(CODE_ROW_TAG)
                                    .weaveHidden()
                                    .weaveShake(shownError, onShake = { haptics.reject() }),
                                content = {
                                    for (i in 0 until cells) {
                                        val ch = shown.text.getOrNull(i)
                                        val isActive = i == active
                                        val border = when {
                                            !enabled -> c.border
                                            hasError -> c.danger
                                            isActive -> if (focused) c.focusRing else c.borderStrong
                                            else -> c.border
                                        }
                                        val borderWidth = when {
                                            !enabled -> Dp.Hairline
                                            hasError -> Weave.stroke.focus
                                            isActive -> if (focused) Weave.stroke.focus else Weave.stroke.emphasis
                                            else -> Dp.Hairline
                                        }
                                        WeaveSurface(
                                            modifier = Modifier.testTag("$CODE_CELL_TAG-$i"),
                                            shape = Weave.shapes.control,
                                            ground = ground,
                                            border = border,
                                            borderWidth = borderWidth,
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CodeDigit(
                                                ch = ch,
                                                shown = if (secure) CODE_DOT else ch.toString(),
                                                modifier = Modifier.testTag("$CODE_DIGIT_TAG-$i"),
                                                style = figure,
                                                color = digitInk,
                                            )
                                        }
                                    }
                                },
                                measurePolicy = cellsPolicy,
                            )
                            // The real field stays laid out over the row for taps, focus and the keyboard, but draws nothing:
                            // the cells above are its only picture.
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .graphicsLayer { alpha = 0f },
                            ) {
                                inner()
                            }
                        }
                    },
                )
            },
            modifier = Modifier,
            measurePolicy = sizingPolicy,
        )
        WeaveVisible(shownError) { message ->
            WeaveText(
                message,
                Modifier
                    .padding(top = space.space1)
                    .weaveLiveRegion(),
                style = Weave.type.caption,
                color = c.dangerText,
            )
        }
    }
}

/** One cell's digit: arrives from 0.6 with a fade on `snappy` when it is first typed; existing digits rest. */
@Composable
private fun CodeDigit(ch: Char?, shown: String, modifier: Modifier, style: TextStyle, color: Color) {
    val motion = Weave.motion
    val startScale = Weave.metrics.pinDotStartScale
    val seen = remember { SeenDigit(ch) }
    val changed = ch != seen.value
    if (changed) seen.value = ch
    // Start at the small size during composition so the very first frame is never drawn full and then snapped down.
    val progress = remember(ch, motion.reduced) {
        Animatable(if (changed && ch != null && !motion.reduced) 0f else 1f)
    }
    LaunchedEffect(progress) {
        if (progress.value < 1f) progress.animateTo(1f, motion.snappy())
    }
    if (ch == null) return
    FitText(
        text = shown,
        modifier = modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1f)
            val scale = startScale + (1f - startScale) * p
            scaleX = scale
            scaleY = scale
            alpha = p
        },
        style = style,
        color = color,
    )
}

private class SeenDigit(var value: Char?)

/** The row of cells: equal gaps, cells square and shared across the width, never stretched, left to right in RTL. */
private class CodeCellsPolicy(
    private val count: Int,
    private val desiredCell: Dp,
    private val gap: Dp,
) : MeasurePolicy {
    private fun cellSize(width: Int, bounded: Boolean, desired: Int, gapPx: Int): Int {
        val gaps = gapPx * (count - 1).coerceAtLeast(0)
        if (!bounded) return desired
        return minOf(desired, ((width - gaps).coerceAtLeast(0) / count))
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        val cell = cellSize(constraints.maxWidth, constraints.hasBoundedWidth, desired, gapPx)
        val gaps = gapPx * (count - 1).coerceAtLeast(0)
        val row = cell * count + gaps
        val width = row.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = cell.coerceAtLeast(constraints.minHeight)
        val placeables = measurables.map { it.measure(Constraints.fixed(cell, cell)) }
        return layout(width, height) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            placeables.forEachIndexed { i, placeable ->
                val left = i * (cell + gapPx)
                // placeRelative mirrors the x in RTL; undo it so a code always reads left to right.
                val x = if (rtl) width - left - cell else left
                placeable.placeRelative(x, 0)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        maxIntrinsicWidth(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        return count * desired + gapPx * (count - 1).coerceAtLeast(0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        return cellSize(width, width != Constraints.Infinity, desired, gapPx)
    }
}

/** Sizes the real field by its own measure, and answers a parent's intrinsic questions on its behalf. */
private class CodeFieldSizingPolicy(
    private val count: Int,
    private val desiredCell: Dp,
    private val gap: Dp,
) : MeasurePolicy {
    private fun cellSize(width: Int, bounded: Boolean, desired: Int, gapPx: Int): Int {
        val gaps = gapPx * (count - 1).coerceAtLeast(0)
        if (!bounded) return desired
        return minOf(desired, ((width - gaps).coerceAtLeast(0) / count))
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val placeable = measurables.single().measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        maxIntrinsicWidth(measurables, height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        return count * desired + gapPx * (count - 1).coerceAtLeast(0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val desired = desiredCell.roundToPx()
        val gapPx = gap.roundToPx()
        return cellSize(width, width != Constraints.Infinity, desired, gapPx)
    }
}

/**
 * A single piece of text in [style] that grows with the font scale until it would be cut in the space it is given,
 * then stops growing; it is centred and never moves its neighbours. Its colour change follows the theme's motion.
 */
@Composable
internal fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val animated = animateWeaveColor(color)
    FitTextContent(text, style, { animated.value }, modifier)
}

/** [FitText] whose colour is already an animated producer read while drawing. */
@Composable
internal fun FitText(
    text: String,
    style: TextStyle,
    color: ColorProducer,
    modifier: Modifier = Modifier,
) {
    FitTextContent(text, style, { color() }, modifier)
}

@Composable
private fun FitTextContent(
    text: String,
    style: TextStyle,
    color: () -> Color,
    modifier: Modifier,
) {
    Layout(
        content = {
            BasicText(
                text = text,
                modifier = modifier,
                style = style,
                color = color,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        },
    ) { measurables, constraints ->
        val child = measurables.single().measure(Constraints())
        val boundedW = constraints.hasBoundedWidth
        val boundedH = constraints.hasBoundedHeight
        val width = if (boundedW) constraints.maxWidth else child.width
        val height = if (boundedH) constraints.maxHeight else child.height
        val fitW = if (boundedW && child.width > 0) width.toFloat() / child.width else 1f
        val fitH = if (boundedH && child.height > 0) height.toFloat() / child.height else 1f
        val scale = minOf(1f, fitW, fitH).coerceAtLeast(0f)
        val x = (width - child.width) / 2
        val y = (height - child.height) / 2
        layout(width, height) {
            child.placeRelativeWithLayer(x, y) {
                scaleX = scale
                scaleY = scale
            }
        }
    }
}

/** What the field keeps between compositions: the shown text, the external value heard and edits still on their way. */
private class CodeFieldMemory(initial: String) {
    private var shownText = initial
    private var lastExternal = initial
    private val sent = mutableListOf<String>()

    var revision by mutableStateOf(0)
        private set

    val length: Int get() = shownText.length

    fun hasPending(): Boolean = sent.isNotEmpty()

    fun display(external: String): TextFieldValue {
        if (external != lastExternal) {
            lastExternal = external
            when {
                sent.isEmpty() -> shownText = external
                external == sent.last() -> sent.clear()
                sent.contains(external) -> sent.removeAll { it == external }
                else -> {
                    shownText = external
                    sent.clear()
                }
            }
        }
        return TextFieldValue(shownText, TextRange(shownText.length))
    }

    fun edit(
        next: TextFieldValue,
        numeric: Boolean,
        length: Int,
        enabled: Boolean,
        onValueChange: (String) -> Unit,
        onComplete: (String) -> Unit,
    ): Boolean {
        if (!enabled) return false
        val clean = sanitizeCode(next.text, numeric).take(length)
        if (clean == shownText) return false
        // Anything that gets here is a new text, so a full one is a new code: typed to its end or put over a wrong one.
        val becameFull = clean.length == length
        shownText = clean
        sent.add(clean)
        revision++
        onValueChange(clean)
        if (becameFull) onComplete(clean)
        return true
    }

    fun refused(external: String, against: Int) {
        if (against != revision || sent.isEmpty()) return
        sent.clear()
        shownText = external
        revision++
    }
}

private fun KeyboardType.isNumeric(): Boolean = when (this) {
    KeyboardType.Number, KeyboardType.NumberPassword, KeyboardType.Phone, KeyboardType.Decimal -> true
    else -> false
}

/** Digits only for a number keyboard, Unicode decimal digits folded to 0..9; text keyboards keep what was typed. */
private fun sanitizeCode(raw: String, numeric: Boolean): String {
    if (!numeric) return raw
    val out = StringBuilder(raw.length)
    for (ch in raw) {
        if (Character.isDigit(ch)) {
            out.append(('0'.code + Character.digit(ch, 10)).toChar())
        }
    }
    return out.toString()
}

/** A swing turns round when this share of its way is left. */
private const val SWING_TURNS_AT = 0.1f

private class ShakeSeen(var value: Any?)

/**
 * Shakes the drawing sideways once when [trigger] changes from its previous value to a non-null one, on the
 * theme's `snappy` spring, each swing turning into the next without stopping; the layout never moves. At the start, after rotation and on recomposition nothing
 * happens. Under reduce motion there is no movement, but [onShake] still runs. Shared by the code field and PIN dots.
 */
@Composable
internal fun Modifier.weaveShake(trigger: Any?, onShake: () -> Unit = {}): Modifier {
    val motion = Weave.motion
    val density = LocalDensity.current
    val large = with(density) { Weave.space.space2.toPx() }
    val small = with(density) { Weave.space.space1.toPx() }
    val offset = remember { mutableFloatStateOf(0f) }
    val latestOnShake by rememberUpdatedState(onShake)
    val seen = remember { ShakeSeen(trigger) }
    LaunchedEffect(trigger) {
        val changed = trigger != seen.value
        seen.value = trigger
        val spec = motion.snappy<Float>()
        val swing = AnimationState(offset.floatValue)
        if (trigger == null || !changed) {
            // Cleared in the middle of a shake: it goes home instead of jumping there.
            if (offset.floatValue != 0f) swing.animateTo(0f, spec) { offset.floatValue = value }
            return@LaunchedEffect
        }
        latestOnShake()
        if (motion.reduced) {
            offset.floatValue = 0f
            return@LaunchedEffect
        }
        for (target in listOf(-large, large, -small, small)) {
            val near = abs(target - swing.value) * SWING_TURNS_AT
            swing.animateTo(target, spec, sequentialAnimation = true) {
                offset.floatValue = value
                // Waiting for the spring to settle would hold the row still at each side.
                if (abs(target - value) <= near) cancelAnimation()
            }
        }
        swing.animateTo(0f, spec, sequentialAnimation = true) { offset.floatValue = value }
    }
    return this.graphicsLayer { translationX = offset.floatValue }
}

@Preview
@Composable
private fun WeaveCodeFieldPreview() {
    WeavePreview { WeaveCodeField("12", {}) }
}

@Preview
@Composable
private fun WeaveCodeFieldErrorPreview() {
    WeavePreview { WeaveCodeField("123", {}, error = "That code has expired") }
}
