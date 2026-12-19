# Choosing a transition

A transition says what happened: a step deeper, a peer tab, a new step, a question.
Weave has one closed vocabulary for this. Pick by relationship; never by duration.

## When

Every time content replaces content: opening a screen, switching a tab, loading a
page, showing a menu, expanding a section.

## Anatomy

```
same level, new content      fadeThrough      loading → content, a status change
one step deeper / back       screenPush       parent → detail, detail → parent
bottom-nav tabs              tabSwitch        WeaveTabScreens
steps in one task            sharedAxis       checkout, wizard, onboarding
a modal task                 modalSheet       sheet, full-screen sheet on Compact/Medium
an interruption              dialog           confirm, alert, full-screen sheet on Expanded
trigger → menu               popover          menu, tooltip
a new root                   crossDissolve    sign-in, account switch
```

## Weave pieces

| Piece | What for |
|---|---|
| `Weave.motion.screenPush(forward)` | Parent to child, and back. |
| `Weave.motion.tabSwitch()` | Between the bottom-nav tabs of `WeaveTabScreens`. |
| `Weave.motion.sharedAxis(WeaveAxis.X, forward)` | Steps inside one container. |
| `Weave.motion.fadeThrough()` | One content replacing another in place. |
| `Weave.motion.crossDissolve()` | A new root. |
| `Weave.motion.modalSheet()` / `dialog()` | Overlays; a full-screen sheet on an Expanded window is a centred dialog and uses `dialog()`. |
| `Weave.motion.popover(origin)` | Menus and tooltips. |
| `Weave.motion.expandCollapse()` | A section opening or closing. |
| `WeaveScreens` | A stack that already uses screenPush and predictive back. |
| `WeaveTabScreens` | Bottom-nav tabs that already cross-fade with tabSwitch. |
| `WeaveTabs` / `WeaveTabPager` | The tab row and swipeable pages; `WeaveTabs` does not animate its content. |
| `WeaveVisible` | Content that comes and goes with expandCollapse. |

## Sample

```kotlin
@Composable
private fun TransitionSample() {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf("Address", "Payment", "Review")
    val motion = Weave.motion
    Column {
        WeaveSegmented(steps, steps[step], { step = steps.indexOf(it) }, label = { it })
        AnimatedContent(
            targetState = step,
            transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState > initialState) },
            label = "checkout-step",
        ) { index ->
            WeaveCard { WeaveText(steps[index], style = Weave.type.title) }
        }
    }
}
```

## Do / Don't

- Do let the component own the transition: `WeaveScreens`, `WeaveTabScreens`, `WeaveSheet`
  and `WeaveVisible` already play the right one.
- Do pass `forward` from the real order (`targetState > initialState`), so Back
  plays the same motion backwards.
- Don't write `tween()` or `spring()` yourself: reduce motion is handled inside
  `Weave.motion`, and a hand-written spec ignores it.
- Don't animate a list while it scrolls: scrolling is native and plain.
- Don't use `screenPush` for tabs: they are peers, not levels.
- Don't animate two big things at once (a screen push and a section expand): one
  change, one motion.

## Templates

[WeaveListScreen](templates/WeaveListScreen.md) ·
[WeaveDetailScreen](templates/WeaveDetailScreen.md) ·
[WeaveProfileScreen](templates/WeaveProfileScreen.md) (tabs inside a screen).
