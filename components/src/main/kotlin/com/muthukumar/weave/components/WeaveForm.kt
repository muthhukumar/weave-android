package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveHaptics
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.rememberWhileOpen

/**
 * One field of a [WeaveForm]: its text, whether it has been touched, its validation error and the requesters a form
 * needs to scroll it into view and focus it. Route the caller's text through [value], pass [error] to the field and
 * add [weaveFormField] to the field's outermost element.
 *
 * [error] is null until the field has been left once (focus arrived and then left the whole field, including every
 * button inside it) or [WeaveFormState.validateAll] has been called; after that it is re-checked on every change to
 * [value], and also when the validation lambda reads another field's [value] ("Passwords match"). A field that had
 * never received focus does not show an error when the screen first appears, rotates or comes back from the
 * background. Moving focus inside one field (from the text to its clear or show-password button) is not leaving it.
 *
 * The same key used twice at once returns the same holder for both places: they share one [value], [touched], [error],
 * and the [focusRequester] focuses the first one on screen in reading order. A field's text is kept while it is off
 * the screen, so a conditional field that comes back has the value it had when it left.
 *
 * **What is saved:** the form's state survives rotation and process death through [rememberWeaveFormState]. It saves
 * the key, text and touched flag of every field it has seen, and whether the form was submitted — including the text
 * of password fields, because a form cannot tell a secret from its key. The summary being open is not saved; after a
 * rotation inline errors still show (touched/submitted are kept), and the summary waits for the next failed submit.
 *
 * @param value the field's current text; changing it re-validates the error once the field is touched or submitted.
 * @param error the error to show, or null; visible only after the field was left or the form was submitted.
 * @param touched true once the field has been left or the form submitted.
 * @param focusRequester requests focus for the field's first focusable element (the text input for a text field).
 * @param bringIntoViewRequester scrolls the field, its label and its error line into view.
 * @param onFocusChanged called by [weaveFormField] when focus enters or leaves the whole field.
 */
@Stable
public class WeaveFieldState internal constructor(
    internal val key: String,
    initialValue: String,
    initialTouched: Boolean,
    private val form: WeaveFormState,
) {
    private val valueState = mutableStateOf(initialValue)

    /** The field's text. Set it from the field's `onValueChange`; changes are validated when the field is visible. */
    public var value: String
        get() = valueState.value
        set(next) {
            if (next != valueState.value) {
                ignoreNextBlur = false
                valueState.value = next
            }
        }

    private val touchedState = mutableStateOf(initialTouched)

    /** True once the field has been left or the form submitted; controls when [error] is shown. */
    public val touched: Boolean get() = touchedState.value

    private val validation = derivedStateOf {
        val text = valueState.value
        if (touchedState.value) latestValidate(text) else null
    }

    /**
     * The error to show, or null. Null until the field has been left or the form submitted; then the result of the
     * newest validation lambda for [value].
     */
    public val error: String? get() = validation.value

    /** Focuses the field's first focus target, scrolling [bringIntoViewRequester] first. */
    public val focusRequester: FocusRequester = FocusRequester()

    /** Scrolls the field's outermost element (label, input and error line) into view. */
    public val bringIntoViewRequester: BringIntoViewRequester = BringIntoViewRequester()

    internal var latestValidate: (String) -> String? = { null }
    private var hadFocus = false
    private var ignoreNextBlur = false
    private var background = false
    private var attaches = 0

    internal var placed = false
    internal var top = 0f
    internal var bottom = 0f
    internal var left = 0f

    internal val attached: Boolean get() = attaches > 0

    /**
     * Reports whether focus is inside the field. Only focus that was inside and then leaves marks the field as
     * touched; a field that never had focus stays untouched.
     *
     * @param focused true while focus is anywhere in the field's subtree.
     */
    public fun onFocusChanged(focused: Boolean) {
        if (focused) {
            hadFocus = true
            ignoreNextBlur = false
            return
        }
        if (background) {
            // The app went to the background: a focus loss there is not the person leaving the field.
            hadFocus = false
            ignoreNextBlur = false
            return
        }
        if (ignoreNextBlur) {
            ignoreNextBlur = false
            hadFocus = false
            return
        }
        if (hadFocus) {
            hadFocus = false
            touchedState.value = true
        }
    }

    internal fun enterBackground() {
        background = true
    }

    internal fun leaveBackground() {
        background = false
    }

    internal fun markTouched() {
        if (!touchedState.value) touchedState.value = true
    }

    internal fun reset() {
        if (valueState.value.isNotEmpty()) valueState.value = ""
        touchedState.value = false
        // A field that is focused while the form resets is not "left" by the person: losing that focus must not
        // reveal its error until it is focused again or something is typed.
        ignoreNextBlur = hadFocus
    }

    internal fun attach() {
        if (attaches++ == 0) form.activate(key)
    }

    internal fun detach() {
        if (attaches > 0 && --attaches == 0) form.deactivate(key)
    }

    internal fun onPlaced(coordinates: LayoutCoordinates) {
        val position = coordinates.positionInRoot()
        placed = true
        left = position.x
        top = position.y
        bottom = position.y + coordinates.size.height
        form.onFieldPlaced()
    }
}

/** A request to scroll to and focus one field, made by [WeaveFormState.validateAll] or by clicking a summary error. */
internal class WeaveFocusRequest(val field: WeaveFieldState)

/**
 * The state of a [WeaveForm]: every field's text, touched flag and error, whether the form was submitted, and which
 * field to scroll to next. Create it with [rememberWeaveFormState] so it survives rotation and process death.
 *
 * **Field order.** [fields], [errors], the summary and the first invalid field focused by [validateAll] follow the
 * fields' places on screen, not the order in which they were first registered. Each field's modifier reports where
 * it was placed; fields are ordered top to bottom, and left to right in the reading direction when they share a row,
 * so a conditional field that appears between two others later still sits between them. A field that is off the
 * screen is not in [fields] or [errors] and does not block [validateAll], but keeps its text and touched flag for
 * when it comes back.
 *
 * **Validation.** A field validates after it is first left and on every change after that, or for every field when
 * [validateAll] is called. A field that appears after a failed submit starts calm: it shows no error before it was
 * left or the next submit. Calling `field(key, validate)` on every recomposition updates the holder's validation to
 * the newest lambda without creating a second field. The validation lambda may read another field's [value], e.g.
 * `{ if (it != password.value) "Passwords don't match" else null }`; the error then also updates when that other
 * field changes. Validation is never caught or debounced, and a field whose value did not change is not validated
 * again while another field is typed in.
 *
 * **What is saved.** Values (every field's text, touched flag and key, including passwords — the form cannot tell a
 * secret by its key) and [submitted] are saved through [rememberWeaveFormState]. The summary's open state is not.
 *
 * @see rememberWeaveFormState
 */
@Stable
public class WeaveFormState internal constructor() {
    internal val submittedState = mutableStateOf(false)

    /** True after [validateAll] has been called, until [reset]. */
    public val submitted: Boolean get() = submittedState.value

    internal val summaryOpenState = mutableStateOf(false)

    /** True while the summary is asked to show, until the last error is fixed or [reset] is called. */
    internal val summaryOpen: Boolean get() = summaryOpenState.value

    internal val focusRequestState = mutableStateOf<WeaveFocusRequest?>(null)
    internal var haptics: WeaveHaptics? = null
    internal var rtl: Boolean = false

    private val registry = LinkedHashMap<String, WeaveFieldState>()
    private val activeCounts = HashMap<String, Int>()
    private var activeKeys = mutableListOf<String>()
    private val orderState = mutableStateOf<List<String>>(emptyList())

    private val savedValues = HashMap<String, String>()
    private val savedTouched = HashMap<String, Boolean>()

    /**
     * Registers (or finds) the field for [key] and makes [validate] its current validation rule. Safe to call on
     * every recomposition: it always returns the same holder for a key and never writes state that would recompose
     * in a loop. Calling it with the same key in two places at once returns one shared holder.
     *
     * @param key identifies the field for its value, saved state, [errors] and [WeaveErrorSummary] clicks.
     * @param validate returns the error message for the text, or null when it is valid.
     */
    public fun field(key: String, validate: (String) -> String?): WeaveFieldState {
        val holder = registry.getOrPut(key) {
            WeaveFieldState(key, savedValues[key] ?: "", savedTouched[key] ?: false, this)
        }
        holder.latestValidate = validate
        return holder
    }

    /** The fields currently on screen, in screen order (see the class note on ordering). */
    public val fields: List<WeaveFieldState>
        get() = orderState.value.mapNotNull { registry[it] }

    /** Visible errors on screen, as key to message, in screen order; empty while no field shows an error. */
    public val errors: List<Pair<String, String>>
        get() = fields.mapNotNull { field -> field.error?.let { field.key to it } }

    /**
     * Marks every field on screen as touched, checks them all, and returns true when every one is valid. When a field
     * is invalid it shows the summary, scrolls to and focuses the first invalid field in screen order once the
     * summary has opened, and plays `Weave.haptics.reject()` once for this call. A valid call changes no focus, plays
     * no haptic and shows nothing. A field off the screen is not checked.
     *
     * @return true when every field on screen is valid.
     */
    public fun validateAll(): Boolean {
        submittedState.value = true
        val active = fields
        for (field in active) field.markTouched()
        val firstInvalid = active.firstOrNull { it.error != null }
        if (firstInvalid == null) return true
        summaryOpenState.value = true
        focusRequestState.value = WeaveFocusRequest(firstInvalid)
        haptics?.reject()
        return false
    }

    /**
     * Clears every field to empty text, drops touched and submitted, closes the summary and cancels any pending
     * focus request, in one step. A focused field losing focus because of the reset does not mark it touched, so no
     * error flashes.
     */
    public fun reset() {
        for (field in registry.values) field.reset()
        savedValues.clear()
        savedTouched.clear()
        submittedState.value = false
        summaryOpenState.value = false
        focusRequestState.value = null
    }

    internal fun closeSummary() {
        if (summaryOpenState.value) summaryOpenState.value = false
    }

    internal fun focusField(key: String) {
        val field = registry[key] ?: return
        if (field.attached) focusRequestState.value = WeaveFocusRequest(field)
    }

    internal fun enterBackground() {
        for (field in registry.values) field.enterBackground()
    }

    internal fun leaveBackground() {
        for (field in registry.values) field.leaveBackground()
    }

    internal fun activate(key: String) {
        val count = activeCounts[key] ?: 0
        activeCounts[key] = count + 1
        if (count == 0) {
            activeKeys.add(key)
            publishOrder()
        }
    }

    internal fun deactivate(key: String) {
        val count = activeCounts[key] ?: return
        if (count <= 1) {
            activeCounts.remove(key)
            activeKeys.remove(key)
            registry[key]?.placed = false
            publishOrder()
        } else {
            activeCounts[key] = count - 1
        }
    }

    internal fun onFieldPlaced() = publishOrder()

    private fun publishOrder() {
        val sorted = activeKeys.sortedWith { a, b -> compareKeys(a, b) }
        if (activeKeys != sorted) activeKeys = sorted.toMutableList()
        if (orderState.value != sorted) orderState.value = sorted
    }

    private fun compareKeys(aKey: String, bKey: String): Int {
        val a = registry[aKey] ?: return 0
        val b = registry[bKey] ?: return 0
        if (!a.placed || !b.placed) return 0
        val overlap = a.top < b.bottom && b.top < a.bottom
        if (overlap) {
            val horizontal = a.left.compareTo(b.left)
            if (horizontal != 0) return if (rtl) -horizontal else horizontal
        }
        val vertical = a.top.compareTo(b.top)
        if (vertical != 0) return vertical
        val horizontal = a.left.compareTo(b.left)
        return if (rtl) -horizontal else horizontal
    }

    private fun restore(saved: SavedForm) {
        saved.keys.forEachIndexed { index, key ->
            savedValues[key] = saved.values[index]
            savedTouched[key] = saved.touched[index]
        }
        submittedState.value = saved.submitted
    }

    internal companion object {
        internal fun saver(): Saver<WeaveFormState, Any> = Saver(
            save = { state ->
                val keys = ArrayList<String>()
                val values = ArrayList<String>()
                val touched = ArrayList<Int>()
                for ((key, field) in state.registry) {
                    keys.add(key)
                    values.add(field.value)
                    touched.add(if (field.touched) 1 else 0)
                }
                // A field that was hidden ever since the last restore has no holder yet; its text must not be lost.
                for ((key, value) in state.savedValues) {
                    if (key in state.registry) continue
                    keys.add(key)
                    values.add(value)
                    touched.add(if (state.savedTouched[key] == true) 1 else 0)
                }
                listOf<Any>(keys, values, touched, state.submitted)
            },
            restore = { saved ->
                val parts = saved as List<*>
                val keys = (parts[0] as List<*>).map { it as String }
                val values = (parts[1] as List<*>).map { it as String }
                val touched = (parts[2] as List<*>).map { (it as Number).toInt() == 1 }
                val form = WeaveFormState()
                form.restore(SavedForm(keys, values, touched, parts[3] as Boolean))
                form
            },
        )
    }
}

private class SavedForm(
    val keys: List<String>,
    val values: List<String>,
    val touched: List<Boolean>,
    val submitted: Boolean,
)

/**
 * Remembers a [WeaveFormState] across recomposition, rotation and process death. See [WeaveFormState] for what is
 * saved (values, touched, submitted — including password text).
 */
@Composable
public fun rememberWeaveFormState(): WeaveFormState {
    val saver = remember { WeaveFormState.saver() }
    val state = rememberSaveable(saver = saver) { WeaveFormState() }
    state.haptics = Weave.haptics
    return state
}

/**
 * Wires a field to its [WeaveFieldState]: its focus requester, its bring-into-view requester, blur tracking for the
 * whole field and its registration while it is on screen. Put it on the field's outermost element — the element
 * that holds its label, input, buttons and error line — because that is where Weave's fields apply the caller's
 * modifier. Focus moving from the input to a button inside the same field keeps focus inside and is not a blur.
 * Requesting focus lands on the first focusable element inside the field, which for a text field is its text input.
 *
 * @param field the holder returned by [WeaveFormState.field].
 */
public fun Modifier.weaveFormField(field: WeaveFieldState): Modifier =
    this
        .focusRequester(field.focusRequester)
        .bringIntoViewRequester(field.bringIntoViewRequester)
        .onFocusChanged { field.onFocusChanged(it.hasFocus) }
        .then(FieldAttachElement(field))

private data class FieldAttachElement(val field: WeaveFieldState) : ModifierNodeElement<FieldAttachNode>() {
    override fun create(): FieldAttachNode = FieldAttachNode(field)

    override fun update(node: FieldAttachNode) {
        node.updateField(field)
    }
}

private class FieldAttachNode(private var field: WeaveFieldState) : Modifier.Node(), LayoutAwareModifierNode {
    override fun onAttach() {
        field.attach()
    }

    override fun onDetach() {
        field.detach()
    }

    fun updateField(next: WeaveFieldState) {
        if (next === field) return
        if (isAttached) field.detach()
        field = next
        if (isAttached) field.attach()
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        field.onPlaced(coordinates)
    }
}

/**
 * A form: a [Column] of fields with `space4` gaps and, after a failed submit, an assertive [WeaveErrorSummary] at
 * the top listing the errors in screen order. It lays out and spaces its children only; it does not scroll and adds
 * no padding of its own — put it in the screen's own scrolling container with the screen's gutter.
 *
 * Callers pass each field's `field.value` and `field.error` to the field and add [Modifier.weaveFormField]. On a
 * failed [WeaveFormState.validateAll] the summary opens with the theme's expand motion and pushes the fields down;
 * as errors are fixed it shrinks and keeps its last words while it leaves, when taps on it do nothing. Fixing the
 * last field does not move focus or close the keyboard. Once it has closed it comes back only on the next failed
 * `validateAll`; a new error shown by editing or leaving a field appears under that field and does not reopen the
 * summary until then. The summary is one assertive live region containing the heading title followed by one button
 * per error; individual error rows are not live regions, so typing does not re-announce the summary. Clicking an
 * error scrolls to and focuses its field.
 *
 * With [summary] false no summary is drawn and no gap is left for it, but a failed submit still scrolls to and
 * focuses the first invalid field.
 *
 * @param state the form state from [rememberWeaveFormState].
 * @param modifier applied to the form's outer column.
 * @param summary true shows the error summary after a failed submit; false keeps only the fields' own errors.
 * @param content the fields, in screen order.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["form", "validation", "submit", "error summary", "fields", "sign up"],
)
@Composable
public fun WeaveForm(
    state: WeaveFormState,
    modifier: Modifier = Modifier,
    summary: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    state.haptics = Weave.haptics
    state.rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> state.enterBackground()
                Lifecycle.Event.ON_RESUME, Lifecycle.Event.ON_START -> state.leaveBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val summaryOpen = state.summaryOpen
    val errors = if (summaryOpen) state.errors else emptyList()
    val summaryVisible = summary && summaryOpen && errors.isNotEmpty()
    if (summaryOpen && errors.isEmpty()) {
        SideEffect { state.closeSummary() }
    }
    val transition = remember { MutableTransitionState(false) }
    transition.targetState = summaryVisible
    val shownErrors = rememberWhileOpen(summaryVisible, errors.takeIf { it.isNotEmpty() })

    val request = state.focusRequestState.value
    LaunchedEffect(request) {
        if (request == null) return@LaunchedEffect
        try {
            if (summary && summaryVisible) {
                // Let the summary take its room before scrolling, so the field ends below the opened summary.
                withFrameNanos { }
                while (!transition.isIdle) withFrameNanos { }
                withFrameNanos { }
            } else {
                withFrameNanos { }
            }
            val field = request.field
            if (!field.attached) return@LaunchedEffect
            field.bringIntoViewRequester.bringIntoView()
            if (!field.attached) return@LaunchedEffect
            field.focusRequester.requestFocus()
            // The keyboard (or the changed field error) may change the visible area after focus: bring it back fully.
            withFrameNanos { }
            if (field.attached) field.bringIntoViewRequester.bringIntoView()
        } finally {
            // Done, or the form left the screen: a form that comes back must not take the focus again.
            if (state.focusRequestState.value === request) state.focusRequestState.value = null
        }
    }

    Column(modifier) {
        if (summary) {
            val showSummary = transition.currentState || summaryVisible || !transition.isIdle
            if (showSummary) {
                val (enter, exit) = Weave.motion.expandCollapse()
                AnimatedVisibility(
                    visibleState = transition,
                    enter = enter,
                    exit = exit,
                    label = "weave-form-summary",
                ) {
                    val shown = shownErrors
                    if (shown != null) {
                        WeaveErrorSummaryCard(
                            errors = shown,
                            onErrorClick = { key -> if (summaryVisible) state.focusField(key) },
                            active = summaryVisible,
                            modifier = Modifier.padding(bottom = Weave.space.space4),
                        )
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4), content = content)
    }
}

@Preview
@Composable
private fun WeaveFormPreview() {
    WeavePreview {
        val state = rememberWeaveFormState()
        val name = state.field("name") { if (it.isBlank()) "Enter your name" else null }
        val phone = state.field("phone") { if (it.length != 10) "Enter a 10-digit number" else null }
        WeaveForm(state) {
            WeaveTextField(
                name.value,
                { name.value = it },
                Modifier.weaveFormField(name),
                label = "Full name",
                error = name.error,
            )
            WeaveTextField(
                phone.value,
                { phone.value = it },
                Modifier.weaveFormField(phone),
                label = "Mobile number",
                placeholder = "98765 43210",
                error = phone.error,
            )
            WeaveButton("Continue", { state.validateAll() }, fullWidth = true)
        }
    }
}
