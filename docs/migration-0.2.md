# Migrating to Weave 0.2

## Colour roles

- `Weave.colors.accentPressed` → removed (it was never read by a component). Use `Weave.colors.accent` for a
  resting fill; the pressed look comes from `WeaveSurface`/`Modifier.weaveInteractive`, never from a token.
- `WeaveTone.colors().content` now returns the tone's `*Text` ink (on `dangerSubtle` etc.), not the status
  colour. A solid fill uses the status colour itself: `tone.fill` is internal, so pass `Weave.colors.danger`
  and ink it with `Weave.colors.contentOn(Weave.colors.danger)`.
- `QuillTheme.extras.codeInline` → `Weave.colors.codeInline`
- `QuillTheme.extras.codeInlineGround` → `Weave.colors.codeInlineGround`
- `QuillTheme.extras.chartGrid` → `Weave.colors.chartGrid`
- `QuillTheme.extras.diffAdded` → `Weave.colors.successText` (its ground is `Weave.colors.diffAddedGround`).
  Those four were Quill's only extras, so `QuillExtraColors`, `QuillTheme.extras` and `QuillTheme.extrasOf`
  are gone.
