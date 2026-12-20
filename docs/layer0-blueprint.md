# Layer 0 API Blueprint

Status: **approved by the Architect (2026-12-11) and built**. All components are on it and the Layer 0
Konsist rule is live.

Everything below is public in `:foundation`, package `com.muthukumar.weave` (the same package as `Weave`), except
where marked `:components`. Components consume it; `:components*` never calls raw `clickable`/`border`/
`background` (§4).

## 1. Content colour and style — `WeaveContent.kt`

```kotlin
public val LocalWeaveContentColor: ProvidableCompositionLocal<Color>  // WeaveTheme provides colors.text
public val LocalWeaveTextStyle: ProvidableCompositionLocal<TextStyle> // WeaveTheme provides type.body
// Weave.contentColor, Weave.textStyle
```

Weave's own; Material's `LocalContentColor` is not used. `WeaveText`/`WeaveIcon` default to them in part 2. The
local carries the *target* colour; the leaves (`WeaveText`, `WeaveIcon`) animate to it, so ink is never animated
twice.

## 2. `WeaveSurface` — `WeaveSurface.kt`

```kotlin
public enum class WeaveLift { None, Raised, Overlay, Floating, Dragging }

@Composable public fun WeaveSurface(
    modifier: Modifier = Modifier, shape: Shape = RectangleShape, ground: Color = Color.Transparent,
    contentColor: Color = Weave.contentColor, lift: WeaveLift = WeaveLift.None,
    border: Color = Color.Unspecified, borderWidth: Dp = Dp.Hairline, textStyle: TextStyle? = null,
    clip: Boolean = true, contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false, // part 2: a fillMaxWidth child fills a sized surface (cards, sheets)
    interaction: WeaveInteraction? = null, pressScale: Float? = null, content: @Composable BoxScope.() -> Unit,
)
@Composable public fun WeaveSurface(
    action: WeaveAction, indication: WeaveIndication, modifier: Modifier = Modifier, enabled: Boolean = true,
    /* shape … propagateMinConstraints as above */ pressScale: Float? = null, content: @Composable BoxScope.() -> Unit,
)
```

| lift | Borders | Tonal | Shadows |
|---|---|---|---|
| None | — | — | — |
| Raised (cards, code blocks) | hairline `border` | — | shadow `space1` |
| Overlay (menus, dialogs, sheets, expanded full-screen sheet, drawer) | hairline `border` | hairline `border` | hairline `border` + shadow `space2` |
| Floating (FAB) | — | — | shadow `space2` |
| Dragging (picked-up item; plain grounds rise to `surfaceOverlay` on Tonal) | hairline `borderStrong` | hairline `border` | shadow `space3` |

- **Structure.** One root `Box` whose `graphicsLayer` scales the whole control (ground, border, wash,
  shadow and content) on press, plus one `drawWithCache` pass for shadow, ground, wash and border.
- **Shadow + PressScale.** A scaling surface (`PressScale` or a `pressScale` override) scales the root
  `Box`'s `graphicsLayer`, so the shadow, ground and content shrink together and the shadow never detaches;
  `Modifier.shadow` is not used. `pressScale` overrides the theme scale on any indication (`TonalRipple`
  scales with its wash, `NoRipple` scales without one). Per-control scales live in the components: buttons
  use the theme `pressScale` (0.97 in Northstar), icon buttons and toggles 0.88, FABs and the composer action
  0.90, chips and saved views 0.94, cards and thumbnails 0.98; list rows stay wash-only. Every scale obeys the
  3dp edge cap. Icon buttons are flat by default (`ground = false`; pass `ground = true` for the round
  control ground).
- **One border.** An explicit `border` replaces the lift's resting border (never a second line), inset by half
  its width. Colour animates on `motion.color()`, width on `snappy`.
- **Colours are targets.** Ground and border animate with `animateWeaveColor` (§3).

## 3. `WeaveInteractive` — `WeaveInteractive.kt`, `WeaveColorMotion.kt`, `WeaveSelection.kt`

```kotlin
public enum class WeaveIndication { PressScale, TonalRipple, NoRipple }
public sealed interface WeaveAction {
    class Click(onClick, role = Role.Button, label = null, onLongClick = null, onDoubleClick = null)
    class Toggle(value, onValueChange, role)
    class TriState(state, onClick)
    class Select(selected, onClick, role: Role)   // or role: WeaveSelectRole = Radio (Radio, Tab, Option)
    class Expand(expanded, onExpandedChange)
}
public class WeaveInteraction(source: InteractionSource, indication: WeaveIndication, pressScale: Float? = null)
@Composable public fun Modifier.weaveInteractive(action: WeaveAction, source: MutableInteractionSource, enabled: Boolean = true, focusShape: Shape? = null): Modifier
@Composable public fun animateWeaveColor(target: Color): State<Color>
```

- `PressScale`: scales the whole control to the theme's `pressScale` (0.97 in Northstar, on `bouncy`)
  and fades a tonal wash. `TonalRipple`: the wash only by default; a `pressScale` override scales with the
  wash. `NoRipple`: **no wash and no scale** by default (decision 2); a `pressScale` override scales without
  a wash (chips). Wash: content colour at `opacity.pressed` (0.10), fading in and out on `color`, clipped to
  the shape; there is no travelling ripple. Reduce motion: no scale, the wash only fades. Press feedback
  settles on `bouncy()`, including the release back to full size.
- `weaveInteractive` is the only place `clickable`/`combinedClickable`/`toggleable`/`selectable` are called,
  always with `indication = null`.
- `animateWeaveColor`: to/from transparent changes alpha only (never through black).

### Single-owner selection (refinement 1)

```kotlin
public class WeaveSelection<K> { val selected: K?; fun fraction(key: K): Float; fun color(key: K, on: Color, off: Color): Color }
@Composable public fun <K> rememberWeaveSelection(selected: K?): WeaveSelection<K>
```

One progress `p` on `motion.color()`. Outgoing share = `1 − p/0.4` over `[0, 0.4]`; incoming share =
`(p − 0.35)/0.65` over `[0.35, 1]`; in the overlap both are < 0.13. A new switch mid-move restarts `p` where
the more visible leaving item keeps its share and a re-selected item keeps its own (never a jump up); the
dimmer one (< 0.13) clears. A → B → C ends with only C.

## 4. Groups — `WeaveGroup.kt`

```kotlin
public enum class WeaveGroupPosition { Single, Top, Middle, Bottom }
public enum class WeaveGroupSeparator { Gap, Divider }
public val LocalGroupPosition: ProvidableCompositionLocal<WeaveGroupPosition?>
public val WeaveTextStartLine: VerticalAlignmentLine
public interface WeaveGroupScope { fun item(key: Any? = null, content: @Composable () -> Unit) }
@Composable public fun WeaveGroupLayout(
    modifier: Modifier = Modifier, separator: WeaveGroupSeparator? = null,
    dividerInset: Dp = Dp.Unspecified, content: WeaveGroupScope.() -> Unit,
)
@Composable public fun WeaveGroupItemLayout(
    showDivider: Boolean, modifier: Modifier = Modifier,
    dividerInset: Dp = Dp.Unspecified, content: @Composable () -> Unit,
)
@Composable public fun weaveItemShape(standalone: Shape = Weave.shapes.control): Shape
```

- The group clips its outer corners once, paints each item's `surface` ground in its part of the row shape and
  draws the separators. Positions follow the declared items, conditional ones included.
- Under `elevation = borders`, the group draws one hairline `border` outline in shared geometry: around the whole
  group for `Divider` (sides full height, top and bottom following the outer corners), and around each card for
  `Gap`. Lazy `weaveGroup` rows use the same geometry. Rows do not get individual borders on a divider group.
- **Dividers follow the row below:** each row provides its text start as the `WeaveTextStartLine`
  alignment line during layout (`WeaveListRow`, `WeaveSkeletonRow` with a leading slot, detail rows and the
  row components); one shared `WeaveGroupItemLayout` measures the row once, mirrors the line in right-to-left
  layouts and places the hairline above the row from that line. A row without a line keeps `space4`; pass
  `dividerInset` to force a start. No state, callbacks or composition locals sit between rows, so a mixed
  group follows the row under each divider and scrolling never writes or redraws a divider from state. The
  default separator follows the theme (dividers under `borders`, gaps otherwise); a gap group draws separate
  cards `space2` apart.
- `WeaveGroup` (Core) uses the `item { }` DSL.

## 5. Other shared pieces

- `:foundation` `WeaveEqualWidthRow(modifier, content)`: equal-share cells (segmented, tabs, week rows, charts).
- `:components` `WeaveRollingNumber(text, modifier, style = type.numeral, color = colors.text)`: Tier 1
  component (decision 5).
- `:components` `WeaveTone.colors(): WeaveToneColors(ground, content)`.
- `:components` `WeaveSearchEntry(placeholder, onClick, modifier, label)`: the open `WeaveSearchField` pill as a
  tappable button (pill shape, `surfaceRaised`, hairline `border`, search icon, single-line ellipsized placeholder,
  touch-min height, `TonalRipple`), for a browse screen's top or any field that only opens search.

## 6. `WeaveScreens` (stays in `:components`, decision 4)

```kotlin
public class WeaveScreensState<T : Any> { val stack: List<T>; val current: T; fun push(screen: T); fun pop(): Boolean }
@Composable public fun <T : Any> rememberWeaveScreensState(root: T, saver: Saver<T, out Any>? = null): WeaveScreensState<T>
@Composable public fun <T : Any> WeaveScreens(state, modifier = Modifier, keepState = { true }, screen)  // back pops
```

**Saving (refinement 4).** The stack is saved only if every route (after `saver`, when given) passes the
registry's `canBeSaved`; otherwise nothing is saved, the stack resets to the root on recreation and a warning is
logged once. It never crashes. Verified by `WeaveScreensStateTest` with real activity recreation: plain
`sealed interface` routes reset to the root; `Serializable` routes and plain routes with a saver come back.
Limitation: Robolectric's `recreate()` does not parcel the Bundle, so a real-device rotation is still part of
part 3.

## 7. Cleanup (part 2) — done

Every symbol below is deleted; Tier 2/3 callers moved to the replacement.

Part 2 additions: `LocalWeaveColorDriven` (colours already animated frame by frame, by `WeaveSelection` or the
theme cross-fade, are not animated again by `animateWeaveColor`); `WeaveSelection` snaps moves in its first two
frames (a menu or chip row registering its owner never animates in); `WeaveChipRow(singleChoice)` and the menu
share an internal single-owner `SelectionGroup`; `WeaveRadioList` is its own group (one item per option).

| Symbol | Replaced by | Tier 2/3 callers |
|---|---|---|
| `@WeaveInternalApi` + 3 `optIn` flags | — | — |
| `weavePress`, `weaveGround`, `weaveTap`, `weaveToggle`, `weaveSelect` | `WeaveSurface` (+ `WeaveInteraction`) | ext: Content, ActionsExt, InputsExt, ListsExt, Calendar; data: Markdown |
| `snappyColor`, `selectionColor` | surface-owned animation, `animateWeaveColor`, `WeaveSelection` | ext: Calendar, Content, DisplayExt, InputsExt, OverlaysExt |
| `LocalRowShape`, `rowShape()`, `LocalRowGround` | `LocalGroupPosition`, `weaveItemShape()` | ext: Gestures |
| `cardGround` | `WeaveSurface(lift = Raised)` | ext: ListsExt |
| `toneColors` (now an alias) | `WeaveTone.colors()` | ext: Gestures |
| `RollingNumber` (now an alias) | `WeaveRollingNumber` | ext: FeedbackExt, InputsExt, ListsExt |
| `EqualWidthRow` | `WeaveEqualWidthRow` | ext: Calendar, InputsExt; data: Charts |
| `OptionalSlot` | `WeaveVisible` | ext: Patterns |
| `Modifier.pressFeedback` | `WeaveIndication.PressScale` | none |
| `ComponentRules.publicComposables` `WeaveInternalApi` exemption | — | — |

## 8. Konsist rule (built in part 1, enabled in part 2 — live in WeaveArchitectureTest, zero exemptions)

`ComponentRules.layerZeroViolations(scope)` over `ComponentRules.MODULES` `src/main`: flags imports (aliases
included) and fully qualified calls of `foundation.clickable`, `combinedClickable`, `selection.toggleable`,
`selection.triStateToggleable`, `selection.selectable`, `foundation.border`, `foundation.background`,
`foundation.indication`, `material3.ripple`, `material.ripple`, `ui.draw.shadow`, one line each with a `Fix:`.
Allowed: `Canvas`/`DrawScope` drawing, `pointerInput`/`draggable`, `detectTapGestures` (positional input,
scrim). Fixture: `architecture/src/test/resources/fixtures/components/RawLayerZero.kt`. Known gap:
`drawBehind { drawRect(…) }` can imitate a background; caught in review.

## 9. Overlays and fields (0.2)

`WeaveOverlayWindow`, `WeaveOverlayTransition`, `rememberWeaveOverlayTransition`, `WeaveScrimAndPanel`,
`Modifier.weaveOverlayImePadding`, `rememberWhileOpen`, `WeavePopup`, `WeavePopupPanel`, `WeavePopupPosition` and
`WeaveBasicField` are public in foundation. The sheets, dialog, menu and tooltip are built on them.
