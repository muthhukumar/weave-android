# WeaveFormScreen

A full-screen form sheet for creating or editing one thing in several fields: a close X and a title, one save action,
a scrolling form with validation and an error summary, and a danger "Discard changes?" dialog when closing with
unsaved work. Use it instead of wiring `WeaveFullScreenSheet`, `WeaveForm` and `WeaveDialog` together by hand.

Kind: Form · Since 0.2.0.

## API

```kotlin
@Composable public fun WeaveFormScreen(
    visible: Boolean,
    title: String,
    form: WeaveFormState,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    saveText: String = "Save",
    saving: Boolean = false,
    dirty: Boolean = false,
    discardTitle: String = "Discard changes?",
    content: @Composable ColumnScope.() -> Unit,
)
```

## Anatomy

- **Sheet** — `WeaveFullScreenSheet` owns the X close button, the title (a heading and pane title), the one save
  action, the scrolling body, the keyboard and system-bar insets, the motion and the Expanded centred-panel layout.
- **Form** — `WeaveForm` sits inside the sheet body. It owns the `space4` gaps, the error summary and validation
  focus, and adds no padding or scrolling of its own. The sheet is the only scroll container; build each field with
  `form.field(key) { … }` and `Modifier.weaveFormField(field)`.
- **Discard dialog** — `WeaveDialog(danger = true)` with `discardTitle`, "Cancel" and "Discard".

## Saving

- Save runs `form.validateAll()` first and only calls `onSave` when the form is valid. A failed validation opens the
  error summary and scrolls to and focuses the first invalid field without calling `onSave`.
- Two quick taps on Save call `onSave` once. The action locks for the system double-tap time after a tap, and while
  `saving` is true the loading button ignores taps. The template does not wait for `saving` to rise before releasing
  that lock, so a caller that sets `saving` 200 ms later is still protected, a caller that never sets it gets Save
  back after the same short lock, and a failed save that sets `saving` true then false can be tried again once it is
  false and the short tap lock has passed, as long as the screen is still open. `saving` is the only way the template
  tells these apart.
- While `saving` is true the action loads, X, Back and the discard prompt are refused, and the fields can't be focused
  or tapped but stay on screen with their text. A screen reader hears "Saving" once and isn't offered the fields until
  the answer is there. Text the app sets meanwhile, also a reset, stays as the app set it.

## Closing

X and system Back go through one path. With `dirty` false `onDismiss` is called at once. With `dirty` true the
keyboard hides first and the danger dialog titled `discardTitle` opens; only "Discard" calls `onDismiss`, once.
"Cancel", the scrim and Back inside the dialog close only the dialog and return to the form with its focus and text
as they were. If `dirty` turns false, `saving` turns true or `visible` turns false while the dialog is open, the
dialog leaves with its motion and nothing is called twice. A second tap during an exit acts once.

## Opening, closing and resetting

Opening and closing are the sheet's motion. While it closes, the content stays as it was: the template never resets
the form, clears errors or jumps when `visible` turns false. Call `form.reset()` yourself, either after the sheet
has finished closing or just before the next opening; never inside `onDismiss` while the sheet is still animating
away. With `visible` false from the start nothing is composed and nothing takes focus.

## Saved state

The form's text is saved by `rememberWeaveFormState`; the open discard dialog is saved by the template, so the form
text and an open dialog survive rotation and process death, including a hidden conditional field's text.

## Sizes and windows

- On Expanded windows the sheet is a centred panel `Weave.size.contentMaxWidth` wide and 92% of the available
  height; on Compact and Medium it fills the window.
- At 200% text on a 320 dp phone, Save stays whole and the title is one line, ending in dots when it no longer fits.
- Landscape phone with the keyboard open keeps the first error fully visible under the open summary and above the
  keyboard in a form taller than the window.
- Insets are applied once by the sheet; content scrolls clear of the status bar, navigation bar, cutout and keyboard.

## Recipe

[`WeaveFormScreenRecipe`](../../../catalog/src/main/kotlin/com/muthukumar/weave/catalog/recipes/WeaveFormScreenRecipe.kt)
shows a "New task" form with a title, notes, a list picker (`WeaveOptionSheet`), a due date (`WeaveDatePicker`)
with Today, Tomorrow and Next week quick picks, a repeat picker and a reminder section that appears only with a due
date. Its validation refuses an empty title and a reminder after the due date, and it uses Indian English, ₹ amounts,
an Indian mobile number and Tamil and Hindi text.
