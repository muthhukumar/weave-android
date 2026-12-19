# Weave — Adversarial UI QA Checklist

**Mindset:** Test like a critical user trying to break the app. Always run on
`./gradlew :catalog:installRelease` (never debug). Verify every item across **Northstar**,
in both **Light and Dark modes**, and at **Font Scale 1.0 and 2.0**.

## 1. Ripples, Presses & Borders (Most-Seen Details)
- [ ] Every clickable component shows **at most one** ripple—never double ripples.
- [ ] Ripple bounds clip **strictly** to the component's exact corner radius and size (no square
      ripples on pills/circles/rounded cards).
- [ ] Ripple color matches the component's content/ink color and is legible in both light & dark mode.
- [ ] Haptics follow SPEC.md › Haptic Grammar: one per change, none on a tap that changes nothing, none on rows,
      buttons, Back or cancel, and none at all with `hapticsEnabled = false`.
- [ ] **Zero ripple** on `WeaveSwitch`, `WeaveCheckbox`, `WeaveChip`, `WeaveSegmented`, `WeaveTabs`, `WeaveNavBar`,
      and calendar/day cells.
- [ ] Pressing a button scales the **whole control**—ground, border, ripple, shadow, text and icons together
      on the bouncy spring—and springs back; icon buttons are flat by default unless `ground = true`, and
      scale more (0.88) than buttons (0.96), cards (0.98), chips (0.94) and FABs (0.90).
- [ ] Inputs (`WeaveTextField`, `WeaveSearchField`, `WeaveDropdownField`, `WeaveComposer`) show **one** clean border
      that smoothly transitions to `focusRing` on focus—never two overlapping borders.
- [ ] Dialogs, cards, and grouped rows have clean, uniform borders with no corner clipping artifacts; on a
      Borders theme a group draws one outline (outside the whole divider group, or around each gap card).

## 2. Light & Dark Mode Harmony
- [ ] Adjacent surfaces (`background` vs `surface` vs `surfaceRaised` vs `controlGround`) are
      clearly distinguishable in **both** light and dark modes (no flat blobs in light mode).
- [ ] `WeaveSkeleton` shimmer is clearly visible in both light and dark modes.
- [ ] Settings sheets, option lists, and cards maintain identical visual separation in light & dark.

## 3. Motion, Scrolling & Navigation
- [ ] List scrolling is plain, native, and 60fps smooth—zero scroll-triggered item animations.
- [ ] Screen push slides both opaque screens the full width together on one eased curve (the child in from the
      end edge, the parent out past the start edge), and Back is its exact reverse: no fade, no scale, no zoom,
      no blink, no flash of empty background. Predictive back previews the same full-width slide under the finger.
      Bottom-nav tabs dissolve with no slide.
- [ ] The nav bar's pill is in place on the first frame after coming back from a screen, and glides only when the
      destination changes.
- [ ] Dialogs, sheets and pickers **close** as smoothly as they open (no frame where they vanish), and a tap on
      a panel's own padding does not dismiss it.
- [ ] `WeaveFullScreenSheet`: X closes it, the focused field stays above the keyboard, menus and pickers open over it.
      On an Expanded window it is a centred dialog panel and scales/fades like a dialog.
- [ ] Navigating into a detail screen and pressing Back **restores the exact previous scroll
      position**.
- [ ] Rapidly tapping chips, tabs, or segmented controls never leaves two items highlighted at once.
- [ ] Switching calendar dates or theme modes produces zero white/dark flashes.
- [ ] Overlays (`WeaveMenu`, `WeaveSheet`, `WeaveDialog`, `WeaveTooltip`) open smoothly from their
      origin without clipping mid-animation; menu item backgrounds match the menu surface.
- [ ] Reduce Motion ON: movement snaps cleanly, loops hold still, transitions become a short fade.

## 4. Layout Rhythm & Edge Cases
- [ ] Horizontal screen gutters and vertical section/item spacing are uniform across all screens.
- [ ] Rows of a group share their insets and height, with or without a switch or slider.
- [ ] Long text truncates or wraps gracefully at Font Scale 2.0 without overlapping icons or badges.
- [ ] FAB clears snackbars; snackbars and bottom sheets clear system gesture navigation bars.
