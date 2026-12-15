package com.muthukumar.weave.components

import android.icu.lang.UCharacter
import android.icu.lang.UProperty
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBasicField
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A text field: optional label above, the field on a control ground, and a helper or error line with an optional
 * character counter below. Use it for the boxed fields of a form; text edited where it is read (a title, notes, a
 * checklist line) is a [WeaveInlineTextField].
 *
 * One border: at rest a hairline in the border colour; on focus or error it grows to two dp and turns the focus or
 * danger colour; success grows it to the success colour and shows a check. Disabled uses the control ground and
 * disabled ink; read-only keeps the raised ground, no resting border, and lets the text be selected and copied but
 * never edited. When states overlap the border shows disabled, then error, then focus, then success, then rest. [maxLength] counts grapheme clusters (a Tamil or Hindi syllable and an emoji with a skin tone are one
 * letter each), blocks input past the limit, and shows "12/80". A trailing control, suffix, clear button, success
 * check and leading icon open and close sideways with motion. The placeholder leaves in the frame the first character
 * lands, and focus given by code puts the cursor after the text.
 *
 * Show an error only after the field was touched; validation policy is the form's, not the field's.
 *
 * @param value the text.
 * @param onValueChange called with the new text.
 * @param modifier applied to the column.
 * @param label a label above the field; also the field's screen-reader name.
 * @param placeholder shown while the field is empty, after any [prefix].
 * @param helper a hint under the field; stays in the screen-reader hint beside an error.
 * @param error an error under the field; replaces [helper] visually and turns the field danger.
 * @param singleLine false for multi-line notes; the field grows with its lines up to [maxLines], then scrolls.
 * @param minLines minimum visible lines when not single-line.
 * @param mono true for code, keys and numbers (mono type).
 * @param enabled false greys the field and blocks input.
 * @param leadingIcon an optional icon at the start of the field.
 * @param keyboardOptions keyboard type and IME action.
 * @param keyboardActions what the IME action does.
 * @param visualTransformation e.g. `PasswordVisualTransformation()`; use [WeavePasswordField] for a password.
 * @param trailing an optional slot at the end of the field, after the suffix, clear button and success check: a
 *   `WeaveIconButton(ground = false)` or a short unit ("kg"). It gets a square touch target and does not make the
 *   field taller.
 * @param readOnly true lets the text be focused, selected and copied, never edited, and never opens the keyboard.
 * @param maxLines the largest number of lines a multi-line field grows to before it scrolls inside itself.
 * @param maxLength the most grapheme clusters the field accepts; null for no limit. A longer value from the app is
 *   shown whole, can be shortened, and cannot grow.
 * @param prefix a fixed prefix inside the field before the text ("₹"); stays visible in an empty field.
 * @param suffix a fixed suffix inside the field after the text ("kg"); stays visible in an empty field.
 * @param clearable true shows a clear button when the field has text; it keeps focus and the keyboard.
 * @param success true shows the success border and check icon (unless an error or disabled state wins).
 * @param contentType what autofill may offer here, e.g. `ContentType.EmailAddress`; ignored when [readOnly].
 * @param successMessage what a screen reader says after the label while the success check shows ("Username is free");
 *   not drawn. Pass it in the app's language; empty says nothing.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["text field", "input", "form", "character limit", "clear", "prefix", "suffix", "read only"],
)
@WeaveChanged(
    "0.2.0",
    "Rebuilt on WeaveBasicField: caption label, error with an alert icon, prefix and suffix, grapheme limit with a " +
        "counter, clear button, success state, read-only, and named screen-reader semantics",
)
@Composable
public fun WeaveTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    mono: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    maxLength: Int? = null,
    prefix: String? = null,
    suffix: String? = null,
    clearable: Boolean = false,
    success: Boolean = false,
    contentType: ContentType? = null,
    successMessage: String = "Valid",
) {
    WeaveTextFieldCore(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        helper = helper,
        error = error,
        singleLine = singleLine,
        minLines = minLines,
        mono = mono,
        enabled = enabled,
        leadingIcon = leadingIcon,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailing = trailing,
        readOnly = readOnly,
        maxLines = maxLines,
        maxLength = maxLength,
        prefix = prefix,
        suffix = suffix,
        clearable = clearable,
        success = success,
        contentType = contentType,
        successMessage = successMessage,
    )
}

/** The one field implementation [WeaveTextField] and [WeavePasswordField] share. */
@Composable
internal fun WeaveTextFieldCore(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    helper: String? = null,
    error: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    mono: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    readOnly: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    maxLength: Int? = null,
    prefix: String? = null,
    suffix: String? = null,
    clearable: Boolean = false,
    success: Boolean = false,
    contentType: ContentType? = null,
    successMessage: String = "Valid",
    interactionSource: MutableInteractionSource? = null,
    focusRequester: FocusRequester? = null,
    fieldModifier: Modifier = Modifier,
) {
    val c = Weave.colors
    val space = Weave.space
    val motion = Weave.motion
    val ownSource = remember { MutableInteractionSource() }
    val source = interactionSource ?: ownSource
    val focused by source.collectIsFocusedAsState()
    val ownFocus = remember { FocusRequester() }
    val fieldFocus = focusRequester ?: ownFocus
    val field = remember { TextFieldMemory(value) }
    val revision = field.revision
    val shown = field.display(value)
    val latestValue by rememberUpdatedState(value)
    // A caller that refuses an edit never changes its value; after the caller's answer had a frame to arrive, a
    // still-unanswered edit goes back to the caller's text. A caller that answers a frame later is not overwritten.
    LaunchedEffect(revision) {
        if (revision == 0 || !field.hasPending()) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        field.refused(latestValue, revision)
    }
    val textStyle = if (mono) Weave.type.mono else Weave.type.body
    val labelText = label?.takeIf { it.isNotBlank() }
    val count = maxLength?.let { graphemeCount(shown.text) }
    val counter = if (maxLength != null && count != null) "$count/$maxLength" else null
    val atLimit = maxLength != null && count != null && count >= maxLength
    val errorMessage = error?.takeIf { it.isNotEmpty() }
    val helperMessage = helper?.takeIf { it.isNotEmpty() }
    val message = when {
        errorMessage != null -> FieldMessage(errorMessage, true)
        helperMessage != null -> FieldMessage(helperMessage, false)
        else -> null
    }
    val showSuccess = success && enabled && errorMessage == null
    // Compose throws a state description on a text field away, so the success is read with the hint, after the label.
    val successHint = successMessage.takeIf { showSuccess && it.isNotBlank() }
    val semanticHelper = listOfNotNull(successHint, helperMessage, counter).joinToString(", ").takeIf { it.isNotEmpty() }
    val showClear = clearable && enabled && !readOnly && shown.text.isNotEmpty()
    val clearDescription = if (labelText != null) "Clear $labelText" else "Clear text"
    val borderColor = when {
        !enabled -> c.border
        errorMessage != null -> c.danger
        focused -> c.focusRing
        success -> c.success
        readOnly -> Color.Transparent
        else -> c.border
    }
    val borderWidth: Dp = if (enabled && (errorMessage != null || focused || success)) Weave.stroke.focus else Dp.Hairline
    val ground = when {
        !enabled -> c.controlGround
        readOnly -> c.surfaceRaised
        else -> c.surface
    }
    val leadingTint = if (enabled) c.textSecondary else c.textDisabled
    val prefixSuffixColor = if (enabled) c.textTertiary else c.textDisabled
    val placeholderColor = if (enabled) c.textTertiary else c.textDisabled
    val actionTint = if (enabled) c.textSecondary else c.textDisabled
    val trailingColor = if (enabled) c.textSecondary else c.textDisabled
    val hasTrailing = trailing != null
    val suffixAtEnd = !showClear && !showSuccess && !hasTrailing
    val successAtEnd = !hasTrailing
    val passwordSemantics = if (visualTransformation is PasswordVisualTransformation) {
        Modifier.semantics { password() }
    } else {
        Modifier
    }
    val counterColor = when {
        !enabled -> c.textDisabled
        atLimit -> c.dangerText
        else -> c.textTertiary
    }
    val inputModes = LocalInputModeManager.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()
    val prefixWidth = if (prefix != null) {
        measurer.measure(
            AnnotatedString(prefix),
            style = Weave.type.body,
            maxLines = 1,
            softWrap = false,
            density = density,
            layoutDirection = layoutDirection,
        ).size.width + with(density) { space.space1.roundToPx() }
    } else {
        0
    }
    val suffixWidth = if (suffix != null) {
        measurer.measure(
            AnnotatedString(suffix),
            style = Weave.type.body,
            maxLines = 1,
            softWrap = false,
            density = density,
            layoutDirection = layoutDirection,
        ).size.width + with(density) { (if (suffixAtEnd) space.space3 else space.space0).roundToPx() }
    } else {
        0
    }
    val touchMinPx = with(density) { Weave.size.touchMin.roundToPx() }
    val space8Px = with(density) { space.space8.roundToPx() }
    val leadingWidth = if (leadingIcon != null) {
        with(density) { Weave.size.iconSm.roundToPx() + space.space2.roundToPx() }
    } else {
        0
    }
    val successWidth = if (showSuccess) {
        with(density) {
            Weave.size.iconSm.roundToPx() + space.space1.roundToPx() +
                (if (successAtEnd) space.space3 else space.space0).roundToPx()
        }
    } else {
        0
    }
    Column(modifier, verticalArrangement = Arrangement.Top) {
        WeaveVisible(labelText) {
            WeaveText(
                it,
                Modifier.padding(bottom = space.space1).weaveHidden(),
                style = Weave.type.caption,
                color = c.textSecondary,
            )
        }
        WeaveBasicField(
            value = shown,
            onValueChange = { next -> field.edit(next, maxLength, enabled, readOnly, onValueChange) },
            modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus).then(fieldModifier).then(passwordSemantics),
            style = textStyle,
            color = c.text,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = if (singleLine) 1 else maxLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            semanticLabel = labelText,
            semanticHelper = semanticHelper,
            semanticError = errorMessage,
            contentType = if (readOnly) null else contentType,
            interactionSource = source,
            decoration = { inner ->
                // One border: the resting hairline grows and turns the focus (or danger/success) colour in place. A
                // trailing control reaches the field's edges with its whole touch target and leaves the field's height
                // alone.
                val slots = FieldSlots(
                    singleLine = singleLine,
                    textStyle = textStyle,
                    padStart = with(density) { space.space3.roundToPx() },
                    padV = with(density) { space.space3.roundToPx() },
                    touchMin = touchMinPx,
                    inputRoom = space8Px,
                    prefixWidth = prefixWidth,
                    leadingWidth = leadingWidth,
                    successWidth = successWidth,
                    suffixWidth = suffixWidth,
                )
                WeaveSurface(
                    Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin).testTag(FIELD_BOX_TAG),
                    shape = Weave.shapes.control,
                    ground = ground,
                    border = borderColor,
                    borderWidth = borderWidth,
                    contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                ) {
                    Layout(
                        modifier = Modifier.fillMaxWidth(),
                        content = {
                            // Seven fixed children so the place of each slot never shifts while one opens or closes.
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(leadingIcon, Modifier.testTag(LEADING_ICON_TAG)) { icon ->
                                    WeaveIcon(
                                        icon,
                                        contentDescription = null,
                                        modifier = Modifier.padding(end = space.space2),
                                        tint = leadingTint,
                                        size = Weave.size.iconSm,
                                    )
                                }
                            }
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(prefix) { text ->
                                    WeaveText(
                                        text,
                                        Modifier.padding(end = space.space1),
                                        style = Weave.type.body,
                                        color = prefixSuffixColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Box(
                                Modifier.fillMaxWidth().padding(horizontal = space.space0, vertical = space.space3)
                                    .testTag(FIELD_INPUT_TAG),
                            ) {
                                // The placeholder leaves in the frame the first character lands: it never fades over
                                // typed text.
                                if (shown.text.isEmpty() && placeholder != null) {
                                    WeaveText(
                                        placeholder,
                                        style = textStyle,
                                        color = placeholderColor,
                                        maxLines = if (singleLine) 1 else maxLines,
                                    )
                                }
                                inner()
                            }
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(suffix) { text ->
                                    WeaveText(
                                        text,
                                        Modifier.padding(end = if (suffixAtEnd) space.space3 else space.space0),
                                        style = Weave.type.body,
                                        color = prefixSuffixColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(showClear.takeIf { it }) {
                                    val wasFocused = focused
                                    WeaveIconButton(
                                        Weave.icons.close,
                                        clearDescription,
                                        onClick = {
                                            if (field.text.isNotEmpty()) {
                                                field.clear(enabled, readOnly, onValueChange)
                                                // Pressed with a key, the button has the focus and is about to leave.
                                                if (wasFocused || inputModes.inputMode == InputMode.Keyboard) fieldFocus.requestFocus()
                                            }
                                        },
                                        modifier = Modifier.testTag(CLEAR_SLOT_TAG),
                                        enabled = showClear,
                                        tint = actionTint,
                                        ground = false,
                                    )
                                }
                            }
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(showSuccess.takeIf { it }) {
                                    WeaveIcon(
                                        Weave.icons.check,
                                        contentDescription = null,
                                        modifier = Modifier.padding(
                                            start = space.space1,
                                            end = if (successAtEnd) space.space3 else space.space0,
                                        ).testTag(SUCCESS_ICON_TAG),
                                        tint = c.success,
                                        size = Weave.size.iconSm,
                                    )
                                }
                            }
                            Box(Modifier.clipToBounds()) {
                                WeaveRowSlot(trailing) { slot ->
                                    WeaveSurface(
                                        Modifier.sizeIn(minWidth = Weave.size.touchMin, minHeight = Weave.size.touchMin)
                                            .testTag(TRAILING_SLOT_TAG),
                                        contentColor = trailingColor,
                                        contentAlignment = Alignment.Center,
                                    ) { slot() }
                                }
                            }
                        },
                        measurePolicy = slots,
                    )
                }
            },
        )
        val below = if (message != null || counter != null) {
            FieldBelow(message, counter, counterColor)
        } else {
            null
        }
        WeaveVisible(below) { line ->
            Row(
                Modifier.fillMaxWidth().padding(top = space.space1),
                horizontalArrangement = Arrangement.spacedBy(space.space2),
                verticalAlignment = Alignment.Top,
            ) {
                Box(Modifier.weight(1f)) {
                    AnimatedContent(
                        targetState = line.message,
                        transitionSpec = { motion.fadeThrough() },
                        label = "weave-field-message",
                    ) { shownLine ->
                        if (shownLine != null) {
                            if (shownLine.error) {
                                FirstLineRow(
                                    icon = {
                                        WeaveIcon(
                                            Weave.icons.alert,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = space.space1),
                                            tint = c.danger,
                                            size = Weave.size.iconSm,
                                        )
                                    },
                                ) {
                                    WeaveText(
                                        shownLine.text,
                                        Modifier.weaveLiveRegion(),
                                        style = Weave.type.caption,
                                        color = c.dangerText,
                                    )
                                }
                            } else {
                                WeaveText(
                                    shownLine.text,
                                    Modifier.weaveHidden(),
                                    style = Weave.type.caption,
                                    color = c.textSecondary,
                                )
                            }
                        }
                    }
                }
                if (line.counter != null) {
                    WeaveText(
                        line.counter,
                        Modifier.weaveHidden(),
                        style = Weave.type.caption,
                        color = line.counterColor,
                    )
                }
            }
        }
    }
}

/**
 * Lays out the seven parts of the field: leading icon, prefix, input, suffix, clear button, success check, trailing
 * control. The controls keep their touch target and the input keeps [inputRoom]; what is only decoration is left out
 * whole when the room runs out, the suffix first, then the check, the leading icon and the prefix. With no width to
 * fill (a row that scrolls sideways) the field is as wide as its parts.
 */
private class FieldSlots(
    private val singleLine: Boolean,
    private val textStyle: TextStyle,
    private val padStart: Int,
    private val padV: Int,
    private val touchMin: Int,
    private val inputRoom: Int,
    private val prefixWidth: Int,
    private val leadingWidth: Int,
    private val successWidth: Int,
    private val suffixWidth: Int,
) : MeasurePolicy {
    /** How wide each decoration may be, by its place among the parts; 0 for the ones left out. */
    private fun decorations(available: Int, controls: Int): IntArray {
        val widths = IntArray(PARTS)
        var left = available - controls - min(inputRoom, (available - controls).coerceAtLeast(0))
        fun keep(part: Int, width: Int) {
            if (width <= left) {
                widths[part] = width
                left -= width
            }
        }
        keep(PREFIX, prefixWidth)
        keep(LEADING, leadingWidth)
        keep(SUCCESS, successWidth)
        keep(SUFFIX, suffixWidth)
        return widths
    }

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val bounded = constraints.hasBoundedWidth
        val available = if (bounded) (constraints.maxWidth - padStart).coerceAtLeast(0) else Constraints.Infinity
        val clear = measurables[CLEAR].measure(Constraints(maxWidth = available))
        val trailingMax = if (bounded) min(available, (available - inputRoom).coerceAtLeast(touchMin)) else available
        val trailingSlot = measurables[TRAILING].measure(Constraints(maxWidth = trailingMax))
        // The clear button's whole width counts from the moment it starts to open, so nothing is dropped and back again.
        val controls = (if (clear.width > 0) maxOf(clear.width, touchMin) else 0) + trailingSlot.width
        val widths = decorations(available, controls)
        val prefix = measurables[PREFIX].measure(Constraints(maxWidth = widths[PREFIX]))
        val leading = measurables[LEADING].measure(Constraints(maxWidth = widths[LEADING]))
        val successful = measurables[SUCCESS].measure(Constraints(maxWidth = widths[SUCCESS]))
        val suffix = measurables[SUFFIX].measure(Constraints(maxWidth = widths[SUFFIX]))
        val used = padStart + leading.width + prefix.width + suffix.width + clear.width + successful.width + trailingSlot.width
        val input = measurables[INPUT].measure(
            if (bounded) Constraints.fixedWidth((constraints.maxWidth - used).coerceAtLeast(0)) else Constraints(minWidth = inputRoom),
        )
        val width = if (bounded) constraints.maxWidth else maxOf(used + input.width, constraints.minWidth)
        val rowHeight = maxOf(
            input.height, leading.height, prefix.height, suffix.height, clear.height, successful.height,
            trailingSlot.height,
        )
        val inputY = (rowHeight - input.height) / 2
        val lineHeightPx = if (textStyle.lineHeight != TextUnit.Unspecified) {
            textStyle.lineHeight.toPx()
        } else {
            textStyle.fontSize.toPx()
        }
        val firstLineCenter = if (singleLine) {
            rowHeight / 2f
        } else {
            inputY + padV + lineHeightPx / 2f
        }
        fun yFor(height: Int): Int = if (singleLine) {
            (rowHeight - height) / 2
        } else {
            (firstLineCenter - height / 2f).roundToInt().coerceIn(0, (rowHeight - height).coerceAtLeast(0))
        }
        return layout(width, rowHeight) {
            var x = padStart
            leading.placeRelative(x, yFor(leading.height))
            x += leading.width
            prefix.placeRelative(x, yFor(prefix.height))
            x += prefix.width
            input.placeRelative(x, inputY)
            x += input.width
            suffix.placeRelative(x, yFor(suffix.height))
            x += suffix.width
            clear.placeRelative(x, yFor(clear.height))
            x += clear.width
            successful.placeRelative(x, yFor(successful.height))
            x += successful.width
            trailingSlot.placeRelative(x, yFor(trailingSlot.height))
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        height(measurables, width) { part, w -> part.minIntrinsicHeight(w) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        height(measurables, width) { part, w -> part.maxIntrinsicHeight(w) }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        padStart + inputRoom + controls(measurables)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        padStart + controls(measurables) + prefixWidth + leadingWidth + successWidth + suffixWidth +
            maxOf(inputRoom, measurables[INPUT].maxIntrinsicWidth(height))

    private fun controls(parts: List<IntrinsicMeasurable>): Int =
        parts[CLEAR].maxIntrinsicWidth(Constraints.Infinity) + parts[TRAILING].maxIntrinsicWidth(Constraints.Infinity)

    private fun height(parts: List<IntrinsicMeasurable>, width: Int, heightOf: (IntrinsicMeasurable, Int) -> Int): Int {
        val controls = controls(parts)
        val input = if (width == Constraints.Infinity) {
            width
        } else {
            val available = (width - padStart).coerceAtLeast(0)
            (available - controls - decorations(available, controls).sum()).coerceAtLeast(0)
        }
        return parts.indices.maxOf { heightOf(parts[it], if (it == INPUT) input else Constraints.Infinity) }
    }

    private companion object {
        const val LEADING = 0
        const val PREFIX = 1
        const val INPUT = 2
        const val SUFFIX = 3
        const val CLEAR = 4
        const val SUCCESS = 5
        const val TRAILING = 6
        const val PARTS = 7
    }
}

/** The field box's surface tag for tests. */
internal const val FIELD_BOX_TAG = "weave-field-box"

/** The leading icon's tag for right-to-left placement tests. */
internal const val LEADING_ICON_TAG = "weave-field-leading-icon"

/** The clear button's tag for width-animation tests. */
internal const val CLEAR_SLOT_TAG = "weave-field-clear"

/** The typed text area's tag for narrow-width layout tests. */
internal const val FIELD_INPUT_TAG = "weave-field-input"

/** The success check's tag for state tests. */
internal const val SUCCESS_ICON_TAG = "weave-field-success"

/** The trailing slot's tag for size and order tests. */
internal const val TRAILING_SLOT_TAG = "weave-field-trailing"

@Immutable
private data class FieldMessage(val text: String, val error: Boolean)

@Immutable
private data class FieldBelow(val message: FieldMessage?, val counter: String?, val counterColor: Color)

/**
 * The field's text, selection, composition and pending edits. The caller owns the text as a string; this keeps the
 * keyboard's cursor and composing range between the caller's answers, clamps edits at [maxLength] by grapheme
 * cluster, and reconciles a caller that transforms, refuses or answers late.
 */
@Stable
private class TextFieldMemory(initial: String) {
    private var shown = TextFieldValue(initial, TextRange(initial.length))
    private var lastExternal = initial
    private val sent = mutableListOf<String>()

    /** Changes whenever the field's own value changes, so composition and effects see it. */
    var revision by mutableStateOf(0)
        private set

    val text: String get() = shown.text

    fun hasPending(): Boolean = sent.isNotEmpty()

    fun display(external: String): TextFieldValue {
        if (external != lastExternal) {
            lastExternal = external
            if (sent.isNotEmpty()) {
                val latest = sent.last()
                if (isAnswerFor(external, latest)) {
                    shown = mapText(shown, external)
                    sent.clear()
                } else {
                    val stale = sent.indexOfLast { it != latest && isAnswerFor(external, it) }
                    if (stale >= 0) {
                        // An older answer arrived after a newer edit was sent: ignore it so no typed letter is lost.
                        sent.removeAt(stale)
                    } else {
                        shown = mapText(shown, external)
                        sent.clear()
                    }
                }
            } else {
                shown = mapText(shown, external)
            }
        }
        return shown
    }

    fun edit(next: TextFieldValue, maxLength: Int?, enabled: Boolean, readOnly: Boolean, onValueChange: (String) -> Unit) {
        val old = shown
        if (next.text == old.text) {
            // Moving the cursor or selection (also in a read-only field) is not an edit of the text.
            if (next != old) {
                shown = next
                revision++
            }
            return
        }
        if (!enabled || readOnly) return
        val clamped = clampEdit(old, next, maxLength)
        if (clamped.text == old.text) return
        shown = clamped
        sent.add(clamped.text)
        revision++
        onValueChange(clamped.text)
    }

    fun clear(enabled: Boolean, readOnly: Boolean, onValueChange: (String) -> Unit) {
        if (!enabled || readOnly) return
        if (shown.text.isEmpty()) return
        shown = TextFieldValue("", TextRange(0))
        sent.add("")
        revision++
        onValueChange("")
    }

    /** Puts the field back to the caller's text after an edit the caller never answered. */
    fun refused(external: String, against: Int) {
        if (against != revision || sent.isEmpty()) return
        sent.clear()
        shown = mapText(shown, external)
        revision++
    }
}

/** True when [answer] can be the caller's answer to [sent] (same text, case change, or trimmed). */
private fun isAnswerFor(answer: String, sent: String): Boolean {
    if (answer == sent) return true
    if (answer == sent.uppercase()) return true
    if (answer == sent.lowercase()) return true
    val trimmed = sent.trim()
    if (answer == trimmed) return true
    if (answer == trimmed.uppercase()) return true
    if (answer == trimmed.lowercase()) return true
    val noSpaces = sent.filterNot { it.isWhitespace() }
    if (answer == noSpaces) return true
    return answer == noSpaces.uppercase()
}

/**
 * [old]'s selection and composition carried into [newText]. A same-length rewrite (uppercase) keeps positions;
 * otherwise the position is mapped through the changed region, and a cursor at the end stays at the end.
 */
private fun mapText(old: TextFieldValue, newText: String): TextFieldValue {
    if (old.text == newText) return old
    val oldLength = old.text.length
    val newLength = newText.length
    if (oldLength == newLength) {
        return old.copy(text = newText)
    }
    val atEnd = old.selection.collapsed && old.selection.end == oldLength
    val selection = if (atEnd) {
        TextRange(newLength)
    } else {
        val prefix = commonPrefix(old.text, newText)
        val suffix = commonSuffix(old.text, newText, prefix)
        val oldSuffixStart = oldLength - suffix
        fun mapPosition(position: Int): Int = when {
            position <= prefix -> position
            position >= oldSuffixStart -> newLength - (oldLength - position)
            else -> prefix
        }.coerceIn(0, newLength)
        val start = mapPosition(old.selection.start)
        val end = mapPosition(old.selection.end)
        if (old.selection.start <= old.selection.end) TextRange(min(start, end), maxOf(start, end)) else TextRange(maxOf(start, end), min(start, end))
    }
    val composition = old.composition?.let { range ->
        val prefix = commonPrefix(old.text, newText)
        val suffix = commonSuffix(old.text, newText, prefix)
        val oldSuffixStart = oldLength - suffix
        fun mapPosition(position: Int): Int = when {
            position <= prefix -> position
            position >= oldSuffixStart -> newLength - (oldLength - position)
            else -> prefix
        }.coerceIn(0, newLength)
        val start = mapPosition(range.start)
        val end = mapPosition(range.end)
        val low = min(start, end)
        val high = maxOf(start, end)
        if (high > low) TextRange(low, high) else null
    }
    return TextFieldValue(newText, selection, composition)
}

private fun commonPrefix(a: String, b: String): Int {
    val limit = min(a.length, b.length)
    var at = 0
    while (at < limit && a[at] == b[at]) at++
    return at
}

private fun commonSuffix(a: String, b: String, prefix: Int): Int {
    val limit = min(a.length - prefix, b.length - prefix)
    var at = 0
    while (at < limit && a[a.length - 1 - at] == b[b.length - 1 - at]) at++
    return at
}

/** The text that was typed or pasted, between the unchanged prefix and suffix of [old] and [next]. */
private class Splice(val prefix: String, val suffix: String, val inserted: String)

private fun spliceOf(old: TextFieldValue, next: TextFieldValue): Splice {
    val start = old.selection.min
    val end = old.selection.max
    val prefix = old.text.substring(0, start)
    val suffix = old.text.substring(end)
    if (next.text.length >= prefix.length + suffix.length &&
        next.text.startsWith(prefix) &&
        next.text.endsWith(suffix)
    ) {
        return Splice(prefix, suffix, next.text.substring(prefix.length, next.text.length - suffix.length))
    }
    val p = commonPrefix(old.text, next.text)
    val s = commonSuffix(old.text, next.text, p)
    return Splice(
        old.text.substring(0, p),
        old.text.substring(old.text.length - s),
        next.text.substring(p, next.text.length - s),
    )
}

/** [next] with the inserted text cut at grapheme boundaries so the whole text fits [maxLength]. */
private fun clampEdit(old: TextFieldValue, next: TextFieldValue, maxLength: Int?): TextFieldValue {
    val limit = maxLength?.coerceAtLeast(0) ?: return next
    val oldCount = graphemeCount(old.text)
    val budget = if (oldCount > limit) oldCount else limit
    if (graphemeCount(next.text) <= budget) return next
    val splice = spliceOf(old, next)
    val prefix = splice.prefix
    val suffix = splice.suffix
    val inserted = splice.inserted
    val cuts = graphemeCuts(inserted)
    val insertedEndInNext = next.text.length - suffix.length
    var keptChars = 0
    var chosen = -1
    var resultText = ""
    // What is kept can't be many more letters than there is room for (two more, where its ends join the text beside it):
    // starting there, not at the end of the paste, keeps a pasted document from freezing the app.
    val room = (budget - graphemeCount(prefix) - graphemeCount(suffix)).coerceAtLeast(0) + 2
    for (k in min(cuts.size - 1, room) downTo 0) {
        val kept = inserted.substring(0, cuts[k])
        val candidate = prefix + kept + suffix
        if (graphemeCount(candidate) <= budget) {
            chosen = k
            keptChars = cuts[k]
            resultText = candidate
            break
        }
    }
    if (chosen < 0) return old
    if (resultText == old.text) return old
    fun mapNext(position: Int): Int = when {
        position <= prefix.length -> position
        position <= insertedEndInNext -> prefix.length + minOf(position - prefix.length, keptChars)
        else -> prefix.length + keptChars + (position - insertedEndInNext)
    }.coerceIn(0, resultText.length)
    val start = mapNext(next.selection.start)
    val end = mapNext(next.selection.end)
    val selection = if (next.selection.start <= next.selection.end) {
        TextRange(min(start, end), maxOf(start, end))
    } else {
        TextRange(maxOf(start, end), min(start, end))
    }
    val composition = next.composition?.let { range ->
        val a = mapNext(range.start)
        val b = mapNext(range.end)
        val low = min(a, b)
        val high = maxOf(a, b)
        if (high > low && high <= resultText.length) TextRange(low, high) else null
    }
    return TextFieldValue(resultText, selection, composition)
}

/** The character offsets where grapheme clusters start, ending with the text's length. */
private fun graphemeCuts(text: String): IntArray {
    if (text.isEmpty()) return intArrayOf(0)
    val points = ArrayList<Int>()
    val offsets = ArrayList<Int>()
    var index = 0
    while (index < text.length) {
        offsets.add(index)
        val point = text.codePointAt(index)
        points.add(point)
        index += Character.charCount(point)
    }
    val cuts = ArrayList<Int>()
    cuts.add(0)
    for (k in 1 until points.size) {
        if (breaksBetween(points, k)) cuts.add(offsets[k])
    }
    cuts.add(text.length)
    return cuts.toIntArray()
}

/** One boundary of extended grapheme cluster segmentation (UAX #29), enough for combining syllables and emoji. */
private fun breaksBetween(points: List<Int>, at: Int): Boolean {
    val previous = points[at - 1]
    val current = points[at]
    val a = gcb(previous)
    val b = gcb(current)
    if (a == GCB_CR && b == GCB_LF) return false
    if (a == GCB_CONTROL || a == GCB_CR || a == GCB_LF || b == GCB_CONTROL || b == GCB_CR || b == GCB_LF) return true
    if (a == GCB_L && (b == GCB_L || b == GCB_V || b == GCB_LV || b == GCB_LVT)) return false
    if ((a == GCB_LV || a == GCB_V) && (b == GCB_V || b == GCB_T)) return false
    if ((a == GCB_LVT || a == GCB_T) && b == GCB_T) return false
    // Combining marks, spacing vowel signs, joiners and emoji skin-tone modifiers stay with their base.
    if (b == GCB_EXTEND || b == GCB_ZWJ || b == GCB_SPACING_MARK || b == GCB_E_MODIFIER || b == GCB_GLUE_AFTER_ZWJ) return false
    if (a == GCB_PREPEND) return false
    // Indic conjunct: consonant + virama (+ marks) + consonant is one syllable.
    if (UCharacter.isLetter(current)) {
        var j = at - 1
        var sawLinker = false
        while (j >= 0) {
            val point = points[j]
            val group = gcb(point)
            if (group == GCB_EXTEND || group == GCB_SPACING_MARK || group == GCB_ZWJ) {
                if (UCharacter.getCombiningClass(point) == VIRAMA_CLASS) sawLinker = true
                j--
                continue
            }
            if (UCharacter.isLetter(point) && sawLinker) return false
            break
        }
    }
    // Emoji ZWJ sequence: pictograph + extenders + ZWJ + pictograph.
    if (a == GCB_ZWJ && UCharacter.hasBinaryProperty(current, UProperty.EXTENDED_PICTOGRAPHIC)) {
        var j = at - 2
        while (j >= 0 && gcb(points[j]) == GCB_EXTEND) j--
        if (j >= 0 && UCharacter.hasBinaryProperty(points[j], UProperty.EXTENDED_PICTOGRAPHIC)) return false
    }
    // Flags: pairs of regional indicators.
    if (a == GCB_REGIONAL_INDICATOR && b == GCB_REGIONAL_INDICATOR) {
        var count = 0
        var j = at - 1
        while (j >= 0 && gcb(points[j]) == GCB_REGIONAL_INDICATOR) {
            count++
            j--
        }
        if (count % 2 == 1) return false
    }
    return true
}

private fun gcb(codePoint: Int): Int = UCharacter.getIntPropertyValue(codePoint, UProperty.GRAPHEME_CLUSTER_BREAK)

/** Canonical combining class 9: a virama, which links consonants into one cluster. */
private const val VIRAMA_CLASS = 9

private const val GCB_CR = UCharacter.GraphemeClusterBreak.CR
private const val GCB_LF = UCharacter.GraphemeClusterBreak.LF
private const val GCB_CONTROL = UCharacter.GraphemeClusterBreak.CONTROL
private const val GCB_EXTEND = UCharacter.GraphemeClusterBreak.EXTEND
private const val GCB_ZWJ = UCharacter.GraphemeClusterBreak.ZWJ
private const val GCB_SPACING_MARK = UCharacter.GraphemeClusterBreak.SPACING_MARK
private const val GCB_PREPEND = UCharacter.GraphemeClusterBreak.PREPEND
private const val GCB_REGIONAL_INDICATOR = UCharacter.GraphemeClusterBreak.REGIONAL_INDICATOR
private const val GCB_L = UCharacter.GraphemeClusterBreak.L
private const val GCB_V = UCharacter.GraphemeClusterBreak.V
private const val GCB_T = UCharacter.GraphemeClusterBreak.T
private const val GCB_LV = UCharacter.GraphemeClusterBreak.LV
private const val GCB_LVT = UCharacter.GraphemeClusterBreak.LVT
private const val GCB_E_MODIFIER = UCharacter.GraphemeClusterBreak.E_MODIFIER
private const val GCB_GLUE_AFTER_ZWJ = UCharacter.GraphemeClusterBreak.GLUE_AFTER_ZWJ

/** How many letters a person sees in [text]: grapheme clusters, never half of one. */
private fun graphemeCount(text: String): Int = if (text.isEmpty()) 0 else graphemeCuts(text).size - 1

@Preview
@Composable
private fun WeaveTextFieldPreview() {
    WeavePreview { WeaveTextField("", {}, label = "Title", placeholder = "What needs doing?", helper = "Keep it short") }
}

@Preview
@Composable
private fun WeaveTextFieldStatesPreview() {
    WeavePreview {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveTextField("₹1,250", {}, label = "Amount", prefix = "₹", suffix = "kg", clearable = true)
            WeaveTextField("ab", {}, label = "Name", error = "At least 3 letters", success = true)
            WeaveTextField("Read only", {}, label = "Reference", readOnly = true)
        }
    }
}

@Preview
@Composable
private fun WeaveTextFieldMultilinePreview() {
    WeavePreview {
        WeaveTextField("Water the plants every morning", {}, label = "Notes", singleLine = false, minLines = 3, maxLines = 4, maxLength = 80)
    }
}
