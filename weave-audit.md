# Weave design system audit

Read-only audit of the repository at commit `b07ad0f` (Weave **0.1.1**), 2026-12-13. Written for a reader who cannot see the code.

- Facts come from source. Anything inferred is marked **[inferred]**. Values marked **[computed]** were calculated from the token files.
- No build, test or emulator run was done for this audit. Commands in section 11 were read from the build scripts, not executed.
- This report documents what exists and what is missing. It does not propose designs.

**Path shorthand**

| Short | Full path |
|---|---|
| `F/` | `foundation/src/main/kotlin/com/muthukumar/weave/` |
| `C/` | `components/src/main/kotlin/com/muthukumar/weave/components/` (Tier 1, Core) |
| `E/` | `components-extended/src/main/kotlin/com/muthukumar/weave/components/` (Tier 2) |
| `D/` | `components-data/src/main/kotlin/com/muthukumar/weave/components/` (Tier 3) |
| `CAT/` | `catalog/src/main/kotlin/com/muthukumar/weave/catalog/` |

---

## 1. Overview & architecture

**What it is.** Weave is one person's shared Android design system: one component library, with a separate theme per app. Components hold no look of their own. They read tokens from the active theme.

**Platform and stack.** Android only, phone-first. Kotlin 2.5.0, Jetpack Compose (BOM 2026.12.00), AGP 9.5.3, Gradle 9.9.4, JVM target 17, minSdk 26, compileSdk 37.1, targetSdk 37. There is no web, iOS, desktop or Wear target. Material 3 is internal plumbing only (time-picker clock, text-selection handles), bridged from Weave tokens in `WeaveTheme`. Apps must not call it.

```
weave/
├── tokens/                  northstar|tide|quill|template .tokens.json  (source of truth)
├── foundation/              tokens API, WeaveTheme, Layer 0 primitives, motion, haptics, icons
├── components/              Tier 1 Core; also publishes the lint rules
├── components-extended/     Tier 2, opt-in: pickers, gestures, drawer, composer
├── components-data/         Tier 3, opt-in: charts, Markdown, code
├── themes/{northstar,tide,quill}/   fonts + generated theme Kotlin
├── catalog/                 showcase app: Components, Motion, Patterns tabs + recipes
├── testing/                 screenshot helpers (weaveSnapshot, weaveWindowSnapshot)
├── lint/                    app-side lint rules
├── architecture/            source-rule tests + docs generator
├── build-logic/             token codegen/validator, generators, API and stability checks
├── version-catalog/         published Gradle catalog
├── tools/icons/build.mjs    Lucide → Compose icon generator
└── docs/                    components.md/.json (generated), tokens, using-weave, recipes, QA checklist
```

**Dependency direction.** `themes → foundation`; `components → foundation`; `components-extended → components`; `components-data → components`. Extended and data never use each other. Components never depend on a theme. Architecture tests enforce this.

**How components are consumed.** Maven artifacts on GitHub Packages, group `com.muthukumar.weave`: `weave-catalog`, `weave-foundation`, `weave-components`, `weave-components-extended`, `weave-components-data`, `weave-theme-{northstar,tide,quill}`, `weave-testing`, and the Gradle plugin `com.muthukumar.weave.app`. An app imports the `weave-catalog` version catalog, applies the plugin, and depends on Core, one theme, and optional tiers. `weave.local=true` in the app's `local.properties` builds against Weave sources instead.

**Current consumers**

| App | Theme | Weave | Tiers |
|---|---|---|---|
| Northstar (tasks and planning) | northstar | 0.1.0 | Core, extended |
| Seal (encrypted vault) | quill | 0.1.1 | Core, extended |
| Android app template | northstar | 0.1.0 | Core |
| Weave catalog | all | source | all |

The Tide app has a theme in Weave but has not migrated. **No app uses `components-data` yet**, so charts, Markdown and code blocks have only been exercised in the catalog.

---

## 2. Visual identity & principles

### Documented

- **Fewer, better.** Visual polish, harmony and calm motion take priority over component count (`SPEC.md:19`).
- **Consistency is the first complaint to avoid.** "Inconsistency leaves a nagging feeling even when each part looks good" (`FEEDBACK.md:104`).
- **One ground, one border, one ripple.** Every painted component sits on `WeaveSurface`, which draws shadow, ground, ripple and border in one pass. Focus grows the same line; it never adds a second.
- **Press.** On padded controls only the container shrinks; text and icons keep their size. Rows and cards ripple without scaling. Toggles, chips, tabs, segments and calendar days do neither, because their state motion is the feedback.
- **Single-owner selection.** When selection moves, the old item clears before the new one lights. Two items never look selected together.
- **Motion says where you are going.** Peer tabs dissolve, parent→child shifts and fades, a task rises as a sheet, steps slide on one axis. Pick by relationship, never by taste.
- **Scrolling is plain.** No scroll-triggered animation.
- **Nothing pops.** Optional UI expands and collapses; swapped content fades through; overlays stay composed so they can animate out.
- **Nothing costs frames at rest.** Animated values are read while drawing or placing, never in composition.
- **One meaning, one haptic.** Rows, buttons, Back and cancel are silent.

### Theme personalities

| | Northstar | Tide | Quill |
|---|---|---|---|
| Documented mood | Geist palette, near-black/near-white, ink accent. Colour carries meaning only | Black ink, one wave of colour; Pool (dark), Foam (warm paper) | Warm editorial, serif display and prose, tonal steps |
| Intended use | Lists, tasks, planners | Money, calm single-purpose tools | Reading, writing, chat, assistants |
| Interactive colour | Same as text (ink) | Same as text (ink) | Blue; terracotta for focus and brand |
| Primary button | Ink fill | Ink fill | White fill in dark, black in light |
| Shape | 10–14dp, full pills | 4dp everywhere, **including "pills"** | 12–16dp, full-pill buttons |
| Separation (`elevation`) | Hairline borders | Tonal steps | Tonal steps |
| Section headers | UPPERCASE overline | UPPERCASE mono overline | Sentence case label |
| Bottom bar | Labels | Labels | Icons only |

### Inferred

- **Density [inferred]:** comfortable and touch-first. Rows are 56dp (48dp compact), targets 48dp, body 15–16sp. A `compact` flag exists but only changes row height.
- **Shape language [inferred]:** two-level rounding: small radius for controls, larger for containers, pills for round controls. Grouped rows share one outer shape with 2dp gaps, similar to iOS settings lists.
- **Colour mood [inferred]:** neutral surfaces with very sparse colour. Status colours appear as soft tinted grounds, rarely solid fills.
- **Motion personality [inferred]:** quick, damped, almost no overshoot. Small controls settle in 100–160 ms, large surfaces in 180–240 ms.
- **Copy voice [inferred]:** short, plain, sentence case ("No tasks yet", "Tasks you add show up here.").

---

## 3. Tokens

Token JSON in `tokens/` is validated and turned into Kotlin at build time. Read values through `Weave.colors`, `.type`, `.space`, `.size`, `.shapes`, `.icons`, `.motion`, `.haptics`, `.style`, `.mode`, `.contentColor`.

### 3.1 Semantic colours

`*` = not set in the JSON, derived by the build **[computed here with the same formula and checked against the generated Kotlin]**. `@0.3` = alpha.

| Role | northstar `geistDark` (dark) | northstar `geistLight` (light) | tide `pool` (dark) | tide `foam` (light) | quill `dark` (dark) | quill `light` (light) | Used for |
|---|---|---|---|---|---|---|---|
| `background` | #0A0A0A | #FAFAFA | #0A0B0B | #F2EEE4 | #0B0B0A | #F0EFEB | screen ground |
| `surface` | #111111 | #FFFFFF | #121413 | #EBE6D9 | #20201E | #FFFFFF | cards, grouped rows, text-field ground, nav bar (labelled) |
| `surfaceRaised` | #1A1A1A | #F3F3F3 | #191B1A | #FFFFFF | #252523 | #E9E8E3 | neutral badges, meta chips, search pill, code grounds, drawer |
| `scrim` | #000000 @0.7 | #000000 @0.32 | #000000 @0.74 | #0A0B0B @0.4 | #000000 @0.5 | #000000 @0.32 | behind overlays, drawer |
| `divider` | #1A1A1A | #E8E8E8 | #1D2020 | #E0DACB | #2A2A27 | #E4E3DE | hairlines, chart grid |
| `border` | #2E2E2E | #D9D9D9 | #2A2E2D | #CFC8B8 | #3B3B36 | #D9D8D2 | resting borders, sheet handle, dark tracks |
| `borderStrong` | #6B6B6B | #8F8F8F | #5F6461 | #8A8578 | #63625C | #807F79 | checkbox/switch/swatch off outline |
| `text` | #EDEDED | #171717 | #EDE6D3 | #0A0B0B | #F6F6F4 | #0B0B0A | primary ink; snackbar ground |
| `textSecondary` | #A1A1A1 | #4D4D4D | #8C918D | #5C5F5A | #C2C1B7 | #4E4D48 | supporting ink |
| `textTertiary` | #8F8F8F | #6B6B6B | #8C918D | #5C5F5A | #95948C | #66655F | placeholders, footnotes, chevrons |
| `accent` | #EDEDED | #171717 | #EDE6D3 | #0A0B0B | #2775D0 | #2D72D0 | switch/checkbox on, slider fill, tab underline, charts |
| `onAccent` | #0A0A0A | #FFFFFF | #0A0B0B | #F2EEE4 | #FFFFFF | #FFFFFF | ink on accent |
| `danger` | #FF6166 | #CB2A2F | #E3876E | #A9432B | #CF3E3E | #C2362F | destructive, error border/text |
| `success` | #62C073 | #297A3A | #7EBFAD | #2C6B5C | #4DC477 | #197B41 | status |
| `warning` | #FFB224 | #AA4D00 | #D9E36B | #6B6400 | #D3961C | #9A5B00 | status |
| `info` | #52A8FF | #0068D6 | #3F8A79 | #3F8A79 | #75A6E2 | #2D6FC4 | status |
| `surfaceOverlay` | #1F1F1F | #FFFFFF | #1E2120 | #E2DCCD | #2A2A28 | #FFFFFF | dialogs, menus |
| `textDisabled` | #454545 | #C9C9C9 | #605E57* | #9A9892* | #6B6A65 | #B2B1AB | disabled ink |
| `accentText` | #EDEDED | #171717 | #EDE6D3* | #0A0B0B* | #75A6E2 | #1F63BE | text-button ink, selected marks, links |
| `primary` | #EDEDED* | #171717* | #EDE6D3* | #0A0B0B* | #FFFFFF | #0B0B0A | primary button, FAB, composer send |
| `onPrimary` | #0A0A0A* | #FFFFFF* | #0A0B0B* | #F2EEE4* | #0B0B0A | #FFFFFF | ink on primary |
| `accentPressed` | #CCCCCC | #383838 | #EDE6D3* | #0A0B0B* | #488AD6* | #2862B0* | UNUSED by components |
| `accentSubtle` | #1F1F1F | #EBEBEB | #1B1E1D | #E2DCCD | #202A36 | #E3EDFA | tonal button, selected chip/menu row |
| `onDanger` | #000000* | #FFFFFF* | #000000* | #FFFFFF* | #FFFFFF | #FFFFFF | ink on danger |
| `dangerSubtle` | #2A1314 | #FFEBEB | #281C19* | #E8D6CA* | #331917 | #FFE6E2 | tone ground |
| `successSubtle` | #162319* | #DDE8DF* | #1A2422* | #D6DCD1* | #132717 | #E0F4E3 | tone ground |
| `warningSubtle` | #2C220E* | #EFE2D7* | #272918* | #DFDBC4* | #2C1F0B | #FCEFD9 | tone ground |
| `infoSubtle` | #0A1D33 | #EBF5FF | #111D1A* | #D9E0D5* | #202A36 | #E3EDFA | tone ground |
| `focusRing` | #A1A1A1 | #6B6B6B | #D9E36B | #2C6B5C | #DA7757 | #C0603F | text-field focus border and cursor only |
| `selection` | #EDEDED @0.3* | #171717 @0.3* | #EDE6D3 @0.3* | #0A0B0B @0.3* | #2775D0 @0.3* | #2D72D0 @0.3* | text selection highlight |
| `controlGround` | #1A1A1A | #EBEBEB | #191B1A* | #FFFFFF* | #2F2F2D | #E9E8E3 | icon buttons, segmented track, day toggles |
| `navSelected` | #1F1F1F* | #EBEBEB* | #1B1E1D* | #E2DCCD* | #262624 | #E4E3DE | nav pill |
| `onNavSelected` | #EDEDED* | #171717* | #EDE6D3* | #0A0B0B* | #F6F6F4 | #0B0B0A | ink on nav pill |
| `brand` | #EDEDED | #171717 | #EDE6D3* | #0A0B0B* | #DA7757 | #C0603F | avatar default, thinking dots |
| `skeleton` | #363636* | #D8D8D8* | #373834* | #C5C1B6* | #444442* | #D6D6D5* | loading cover, light tracks, dark segmented pill |
| `sheetGround` | #0A0A0A* | #FAFAFA* | #0A0B0B* | #F2EEE4* | #151515 | #F0EFEB | sheets, full-screen sheets |

**Derivations when a role is omitted:** `surfaceOverlay`=surfaceRaised · `textDisabled`=mix(background→text 38%) · `accentText`=accent · `primary`=accent · `onPrimary`=onAccent · `accentPressed`=mix(accent→text 16%) · `accentSubtle`=mix(background→accent 16%) · `onDanger`=black or white, whichever contrasts more · `dangerSubtle`, `successSubtle`, `warningSubtle`, `infoSubtle`=mix(background→status 14%) · `focusRing`=accentText · `selection`=accent at 30% · `controlGround`=surfaceRaised · `navSelected`=accentSubtle · `onNavSelected`=accentText · `brand`=accent · `skeleton`=mix(surface→text 17%) · `sheetGround`=background.

<details><summary>Neutral <code>template</code> theme (starting point for new themes)</summary>

| Role | template `dark` (dark) | template `light` (light) | Used for |
|---|---|---|---|
| `background` | #101012 | #FAFAF9 | screen ground |
| `surface` | #18181B | #FFFFFF | cards, grouped rows, text-field ground, nav bar (labelled) |
| `surfaceRaised` | #202024 | #F3F3F1 | neutral badges, meta chips, search pill, code grounds, drawer |
| `scrim` | #000000 @0.6 | #000000 @0.32 | behind overlays, drawer |
| `divider` | #232327 | #EEEEEC | hairlines, chart grid |
| `border` | #2E2E33 | #DDDDDA | resting borders, sheet handle, dark tracks |
| `borderStrong` | #6B6B73 | #8C8C86 | checkbox/switch/swatch off outline |
| `text` | #EDEDEF | #18181B | primary ink; snackbar ground |
| `textSecondary` | #A1A1AA | #52525B | supporting ink |
| `textTertiary` | #8A8A93 | #6B6B73 | placeholders, footnotes, chevrons |
| `accent` | #7AA2FF | #2F5BD3 | switch/checkbox on, slider fill, tab underline, charts |
| `onAccent` | #0B1020 | #FFFFFF | ink on accent |
| `danger` | #FF6B5E | #C0362C | destructive, error border/text |
| `success` | #5FD3B0 | #167A5E | status |
| `warning` | #FFB224 | #A15C00 | status |
| `info` | #7AB8FF | #2463B8 | status |
| `surfaceOverlay` | #202024 | #FFFFFF | dialogs, menus |
| `textDisabled` | #646466* | #A4A4A5* | disabled ink |
| `accentText` | #7AA2FF | #2A52C2 | text-button ink, selected marks, links |
| `primary` | #7AA2FF* | #2F5BD3* | primary button, FAB, composer send |
| `onPrimary` | #0B1020* | #FFFFFF* | ink on primary |
| `accentPressed` | #8CAEFC* | #2B50B6* | UNUSED by components |
| `accentSubtle` | #212738* | #DAE1F3* | tonal button, selected chip/menu row |
| `onDanger` | #000000* | #FFFFFF* | ink on danger |
| `dangerSubtle` | #311D1D* | #F2DFDC* | tone ground |
| `successSubtle` | #1B2B28* | #DAE8E3* | tone ground |
| `warningSubtle` | #312715* | #EEE4D6* | tone ground |
| `infoSubtle` | #1F2833* | #DCE5F0* | tone ground |
| `focusRing` | #7AA2FF* | #2A52C2* | text-field focus border and cursor only |
| `selection` | #7AA2FF @0.3* | #2F5BD3 @0.3* | text selection highlight |
| `controlGround` | #202024* | #F3F3F1* | icon buttons, segmented track, day toggles |
| `navSelected` | #212738* | #DAE1F3* | nav pill |
| `onNavSelected` | #7AA2FF* | #2A52C2* | ink on nav pill |
| `brand` | #7AA2FF* | #2F5BD3* | avatar default, thinking dots |
| `skeleton` | #3C3C3F* | #D8D8D8* | loading cover, light tracks, dark segmented pill |
| `sheetGround` | #101012* | #FAFAF9* | sheets, full-screen sheets |

</details>

**Helper colour:** `weaveTrackColor()` = `border` in dark, `skeleton` in light (progress tracks, heatmap empties).

**Tone pairs** (`WeaveTone.colors()` → ground, content): Neutral `surfaceRaised`/`textSecondary` · Accent `accentSubtle`/`accentText` · Info `infoSubtle`/`info` · Success `successSubtle`/`success` · Warning `warningSubtle`/`warning` · Danger `dangerSubtle`/`danger`.

### 3.2 Categorical palette

Eight colours per mode for tags, projects and chart series. `Weave.colors.paletteColor(i)` wraps around.

| Theme / mode | [0] | [1] | [2] | [3] | [4] | [5] | [6] | [7] |
|---|---|---|---|---|---|---|---|---|
| northstar geistDark | #52A8FF | #0AC7B4 | #BF7AF0 | #F75F8F | #F1A10D | #62C073 | #FF6166 | #A1A1A1 |
| northstar geistLight | #0068D6 | #067A6E | #7820BC | #C41562 | #AA4D00 | #297A3A | #CB2A2F | #666666 |
| tide pool | #7EBFAD | #E3876E | #D9E36B | #8FB3E0 | #C9A0DC | #E3B76E | #9CC98A | #A7A39A |
| tide foam | #2C6B5C | #A9432B | #6B6400 | #2F5F9E | #7A4E92 | #8A5A12 | #3F6E30 | #5C5F5A |
| quill dark | #3C84E4 | #DA7757 | #1C9C6C | #CC8404 | #9769DC | #3D9791 | #D2779C | #95948C |
| quill light | #2F74D0 | #C0603F | #15835A | #A86C00 | #7849C1 | #257B74 | #B4567E | #66655F |
| template dark | #7AB8FF | #5FD3B0 | #B39DFF | #FF8FB1 | #D9B88C | #9CC98A | #FF8A65 | #9AA4B2 |
| template light | #2F7FD9 | #138A6C | #6E54D9 | #D6457A | #9A7546 | #4F8A3C | #D4552E | #5E6A7A |

### 3.3 Theme-only extras

Read through `<App>Theme.extras`. Shared components must not use them.

| Theme | Name | dark | light |
|---|---|---|---|
| northstar | `priority1` | #FFB224 | #AA4D00 |
| northstar | `priority2` | #EDEDED | #171717 |
| northstar | `priority3` | #8F8F8F | #6B6B6B |
| tide | `tideDeep` | #3F8A79 | #3F8A79 |
| tide | `glint` | #D9E36B | #6B6400 |
| tide | `caustic` | #EDE6D3 | #FFFFFF |
| tide | `cat` | #050606 | #050606 |
| tide | `wave1` | #14483C | #A9D6C6 |
| tide | `wave2` | #103B32 | #BFE0D3 |
| tide | `wave3` | #0D3029 | #D2E8DD |
| tide | `wave4` | #0A2621 | #E2ECE2 |
| tide | `wave5` | #08201C | #ECE9DC |
| tide | `onWaveMuted` | #D3E8DF | #0A0B0B @0.72 |
| quill | `codeInline` | #75A6E2 | #1F63BE |
| quill | `codeInlineGround` | #202C3B | #E8EEF8 |
| quill | `diffAdded` | #4DC477 | #197B41 |
| quill | `chartGrid` | #2A2A27 | #E4E3DE |

### 3.4 Type scale

Format: `font size/line-height(sp) w=weight ls=letter-spacing(sp)`. `tnum` = tabular figures.

| Role | northstar | tide | quill | template |
|---|---|---|---|---|
| `display` | sans 34/40 w600 ls -0.7 | serif 66/66 w400 tnum | serif 30/36 w500 ls -0.4 | sans 34/40 w600 |
| `headline` | sans 28/34 w600 ls -0.5 | serif 34/38 w400 tnum | sans 28/34 w600 ls -0.5 | sans 28/34 w600 |
| `title` | sans 22/28 w600 ls -0.3 | serif 24/28 w400 tnum | serif 24/30 w400 ls -0.2 | sans 22/28 w600 |
| `titleSmall` | sans 17/24 w600 ls -0.1 | sans 17/24 w500 tnum | sans 17/22 w600 ls -0.1 | sans 17/24 w600 |
| `body` | sans 15/22 w400 | sans 15/22 w500 tnum | sans 16/24 w400 | sans 15/22 w400 |
| `bodyStrong` | sans 15/22 w500 | sans 15/22 w600 tnum | sans 16/24 w500 | sans 15/22 w500 |
| `callout` | sans 14/20 w400 | sans 14/20 w400 tnum | sans 14/20 w400 | sans 14/20 w400 |
| `label` | sans 13/18 w400 | mono 10.5/14 w500 ls +1.68 tnum | sans 14/18 w400 | sans 13/18 w500 |
| `caption` | sans 12/16 w500 ls +0.1 | sans 12/17 w400 tnum | sans 12/16 w400 | sans 12/16 w400 |
| `overline` | sans 11/14 w600 ls +0.9 | mono 10.5/14 w500 ls +1.68 tnum | sans 11/14 w500 ls +0.1 | sans 11/14 w600 ls +0.8 |
| `mono` | mono 14/20 w500 | mono 15/20 w400 tnum | mono 14/20 w400 | mono 14/20 w400 |
| `code` | mono 22/28 w500 | mono 22/28 w500 tnum | mono 22/28 w500 | mono 22/28 w500 |
| `numeral` | sans 48/52 w600 ls -1.2 | serif 48/52 w400 tnum | sans 40/44 w500 ls -1 tnum | sans 48/52 w600 |
| `prose` | = body | = body | serif 17/26 w400 | = body |

**Families:** Northstar sans = Geist, mono = Geist Mono. Tide serif = Instrument Serif, sans = Geist, mono = Geist Mono. Quill serif = Source Serif 4, sans = Inter, mono = JetBrains Mono. Template = system sans and mono.

**Usage by role:** `headline` large top-bar titles · `title` empty states · `titleSmall` bar, sheet and dialog titles · `body` row titles and inputs · `bodyStrong` card titles · `callout` messages · `label` buttons, chips, tabs · `caption` subtitles, helpers, badges · `overline` uppercase headers · `mono` codes · `code` large account/card numbers · `numeral` rolling numbers · `prose` Markdown · `display` onboarding.

### 3.5 Spacing (dp)

| Token | space0 | space05 | space1 | space2 | space3 | space4 | space5 | space6 | space8 | space10 | space14 | space18 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Value | 0 | 2 | 4 | 8 | 12 | 16 | 20 | 24 | 32 | 40 | 56 | 72 |

| Semantic | northstar | tide | quill | template |
|---|---|---|---|---|
| `screenGutter` | 16 | 20 | 12 | 16 |
| `sectionGap` (unused by components) | 24 | 24 | 24 | 24 |
| `rowGap` (unused by components) | 8 | 8 | 2 | 8 |
| `sheetInset` | 20 | 24 | 16 | 20 |

Components also build sizes by adding or multiplying tokens, for example `space10 + space1` = 44dp and `space18 * 7` = 504dp.

### 3.6 Radius (dp)

| Role | northstar | tide | quill | template |
|---|---|---|---|---|
| `control` (fields, menu items, snackbar) | 10 | 4 | 12 | 10 |
| `container` (cards, groups, FAB, banner) | 14 | 4 | 16 | 14 |
| `sheet` (top corners) | 28 | 4 | 28 | 24 |
| `dialog` | 18 | 4 | 20 | 20 |
| `pill` | full | **4** | full | full |
| `indicator` (checkbox, inline code, tooltip) | 6 | 2 | 6 | 6 |
| `button` | = control | = control | full | = control |

### 3.7 Sizes and icons

| Token | Value | | Token | Value |
|---|---|---|---|---|
| `touchMin` | 48dp | | `iconSm` | 16dp |
| `rowComfortable` | 56dp | | `iconMd` | 20dp |
| `rowCompact` | 48dp | | `iconLg` | 24dp |

`Weave.size.rowHeight` picks comfortable or compact.

**Icon set:** Lucide 0.468.0, 24-unit grid, 1.75 stroke, generated as `ImageVector`s. 53 roles via `Weave.icons.<role>`:
`add minus close back check more search delete edit chevron chevronDown sort share copy settings info warning external lock globe calendar clock mic send stop attach camera photo file pin archive refresh link menu thumbsUp thumbsDown chevronUp forward filter tag folder star bell history restore user signOut mail visible hidden download upload offline`.
A theme may replace the set. Components accept any `ImageVector`.

### 3.8 Elevation and shadow

`WeaveLift` states intent; the theme's `elevation` style decides the look.

| Lift | `borders` (northstar, template) | `tonal` (tide, quill) | `shadows` (no shipped theme) | Used by |
|---|---|---|---|---|
| `None` | – | – | – | rows, chips, fields, buttons |
| `Raised` | hairline `border` | nothing; the ground tier separates | 4dp shadow | cards, segmented pill |
| `Overlay` | hairline `border` | hairline `border` | hairline + 8dp shadow | menus, dialogs, sheets |
| `Floating` | – | – | 8dp shadow | FAB |

### 3.9 Borders

| Use | Width | Colour |
|---|---|---|
| Resting | hairline (1 px) | `border` |
| Text-field focus | 2dp (`space05`) | `focusRing` |
| Text-field error | 2dp | `danger` |
| Checkbox | 2dp | `borderStrong`, or `accent` when on |
| Selected swatch | 2dp | `accent` |
| Divider | 1 px | `divider` |

### 3.10 Opacity (no tokens; literals in code)

| Value | Where |
|---|---|
| 0.14 | press ripple, in content colour (`F/WeaveInteractive.kt`) |
| 0.14 | icon-tile ground (`E/WeaveDisplayExtended.kt:46`) |
| 0.18 | spinner track (`C/WeaveFeedback.kt:123`) |
| 0.09 light / 0.16 dark | skeleton highlight mix (`C/WeaveFeedback.kt:153`) |
| 0.6 (1 − 0.4) | neighbouring carousel pages |
| 0.4–1.0 | thinking dots, dim to lit (`E/WeaveFeedbackExtended.kt`) |
| 0.32–0.74 | `scrim`, tokenised per theme in 3.1 |

Disabled state uses the `textDisabled` colour, not opacity.

### 3.11 Motion

| Token | northstar / template | tide | quill |
|---|---|---|---|
| Duration `instant` (reduce-motion fade) | 90 ms | 80 | 75 |
| `fast` (digit-roll stagger only) | 150 | 120 | 140 |
| `base` (unused) | 220 | 220 | 200 |
| `slow` (unused) | 300 | 320 | 260 |
| `deliberate` (loops) | 420 | 480 | 380 |
| Easing `standard` (loops) | .2, 0, 0, 1 | same | same |
| Easing `enter` (unused) | .05, .7, .1, 1 | same | .2, .9, .3, 1 |
| Spring `snappy` damping / stiffness | .95 / 1100 | 1 / 1000 | .95 / 1200 |
| Spring `gentle` | 1 / 620 | .95 / 540 | 1 / 690 |
| Spring `enter` (damping 1) | 1600 | 1400 | 1800 |
| Spring `color` (damping 1) | 1400 | 1200 | 1600 |
| `pressScale` | .98 | .98 | .97 |

Motion is spring-based. Durations only drive loops, the reduce-motion fade and digit stagger.

**Closed vocabulary on `Weave.motion`** (apps may not add curves):

| Group | Members |
|---|---|
| Spatial specs | `snappy()` small controls; `gentle()` layout and large surfaces |
| Effect specs | `enter()` opacity; `color()` colour; `themeReveal()` theme circle only (~300 ms) |
| Loops | `ambientLoop()`, `pulse()`, `spin()`, `shimmer()` |
| Transitions | `tabSwitch()`, `screenPush(forward)`, `modalSheet()`, `dialog()`, `popover(origin)`, `sharedAxis(axis, forward)`, `fadeThrough()`, `crossDissolve()`, `expandCollapse()`, `numberRoll(increasing, place)` |
| Lists | `listItemPlacement()` via `Modifier.animateWeaveItem(scope, motion)`, opt-in |

**Constants:** screen travel 28dp · dialog scale in .96, out .97 · exits 1.3× stiffer · popover start scale .8 · shared-axis travel ⅛ of size, Z .92/1.08 · content-swap gap 40 ms.

**Reduce motion** (system setting or theme parameter): movement snaps, effects become the `instant` fade, loops hold still.

**Haptics** (`Weave.haptics`): `toggle(on)` switches, checkboxes, day picker · `tick()` chips, tabs, segments, radio, stepper, reorder · `frequentTick()` stepped slider · `confirm()` copied, swipe done, created · `reject()` danger confirm, refused form · `longPress()` tooltip, reorder pick-up · `threshold()` pull-to-refresh, swipe armed · `gestureEnd()` reorder drop, sheet drag.

### 3.12 Layering, breakpoints

- **Z-index: no tokens.** Overlays use their own window (`Dialog`) or `Popup`, so order follows opening order. Local z-order is used only within transitions and reorder.
- **Breakpoints / window sizes: none.** No component reads a window size class. The only width limits are literal caps: dialog 432dp, snackbar 504dp, sheet height 92%, drawer width 87%.

### 3.13 Build-time validator

Text ≥ 4.5:1 on its grounds · `on*` ≥ 4.5 · status, `borderStrong`, `focusRing`, `brand` ≥ 3 · adjacent surfaces ≥ 1.06 · `border` ≥ 1.30 · `skeleton` ≥ 1.10 · `touchMin` ≥ 48dp · effect stiffness 330–4000.

### 3.14 Hardcoded values that bypass tokens

| Value | Location |
|---|---|
| Swipe threshold 35%, icon growth 20% | `E/WeaveGestures.kt:99` |
| Reorder lift scale 1.02; raw shadow in every theme, ignoring `elevation` | `E/WeaveGestures.kt:258` |
| Pull resistance 0.5, max 1.5× threshold | `E/WeaveGestures.kt:315` |
| Sheet max height .92, dismiss distance .18 | `C/WeaveOverlays.kt:249-250` |
| Drawer width .87 | `E/WeaveNavigationExtended.kt:53` |
| Carousel scale .08, dim .4 | `E/WeaveDisplayExtended.kt` |
| Thumbnail ratio 4:3 | `E/WeaveListsExtended.kt:55` |
| Slider thumb = height/5, 1 px edge | `E/WeaveInputsExtended.kt:137` |
| Chart bar width .56, corner ¼ bar, grid 1 px, heatmap gap .14 | `D/WeaveCharts.kt` |
| Snackbar 4 s / 8 s; copied hold 1.8 s (defined twice); tooltip 1.5 s | `C/WeaveFeedback.kt`, `E/WeaveActionsExtended.kt`, `D/WeaveMarkdown.kt`, `E/WeaveFeedbackExtended.kt` |
| Bar label font-scale cap 1.3; badge cap 99 | `C/WeaveNavigation.kt` |

No raw hex colours were found in component source.

---

## 4. Component inventory

85 public components. **Usage** counts call sites in app source (tests, comments and build output excluded): **N** Northstar / **S** Seal / **T** template, with the catalog in brackets. Indirect use inside other Weave components is not counted.

**State codes:** D default · P pressed · F focus visual · Dis disabled · L loading · E error · S selected.
**Two facts apply to every row:** no component has a **hover** state, and **only text fields, search fields and the cursor show focus**. Buttons, rows and toggles are keyboard-focusable through Compose but draw no focus ring.


#### Text (6)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveCodeBlock` | `D/WeaveMarkdown.kt` | Text | A block of code | `language` caption | full width, scrolls sideways | D, copied | `code, language?` | – | Copy button described | 0/0/0 (1) |
| `WeaveInlineCode` | `D/WeaveMarkdown.kt` | Text | A short piece of code inside running text | – | `mono` | D | `text` | – | Text | 0/0/0 (2) |
| `WeaveLink` | `D/WeaveMarkdown.kt` | Text | Tappable text in the accent text colour, underlined | `external` adds icon | `label`, about 26dp high + extended touch target | D, P ripple | `text, onClick, external?` | – | Button role | 0/0/0 (1) |
| `WeaveMarkdown` | `D/WeaveMarkdown.kt` | Text | Light Markdown rendered in the theme's prose style | h1–h3, paragraph, bullets, numbers, bold, italic, code, link, fence | full width, `prose` | D | `markdown, onLinkClick?` | – | Links are annotations; headings not marked `heading()` | 0/0/0 (2) |
| `WeaveRollingNumber` | `C/WeaveRolling.kt` | Text | A number (or any short text) whose characters roll one by one when it changes | – | `style`, default `numeral` | D, change (digits roll) | `text, style?, color?` | – | No merged semantics: each character is its own text node | 2/0/0 (1) |
| `WeaveText` | `C/WeaveText.kt` | Text | Text in one of the theme's type roles | 14 type roles via `style`; plain, per-frame colour, `AnnotatedString` | type role | D | `text, style?, color?, maxLines?, overflow?, textAlign?` **or** `text, color, style?, maxLines?, overflow?` **or** `text, style?, color?, maxLines?, overflow?` | – | Plain text semantics; links in annotated strings | 66/43/2 (38) |

#### Actions (5)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveButton` | `C/WeaveActions.kt` | Actions | A button with a label and an optional leading icon, in the theme's button shape | `kind`: Primary, Secondary, Tonal, Text, Danger, DangerText | `size`: Medium (48dp, `label`), Small (28dp visual in 48dp target, `caption`) | D, P scale+ripple (Text kinds: ripple only), Dis, L | `text, onClick, kind?, enabled?, loading?, fullWidth?, icon?, size?` | Leading `icon` only | Button role; spinner carries the label while loading | 52/22/1 (18) |
| `WeaveCopyButton` | `E/WeaveActionsExtended.kt` | Actions | Copies text to the clipboard | – | 48dp high | D, P, copied (1.8 s) | `text, label?, copiedLabel?` | – | Label changes to copied text; no live region | 0/0/0 (2) |
| `WeaveFab` | `C/WeaveActions.kt` | Actions | The floating main action of a screen ("New task") | icon only, or icon + `text` | min 56dp high | D, P scale+ripple | `icon, contentDescription, onClick, text?` | – | Described; no Dis or L | 0/1/0 (4) |
| `WeaveIconButton` | `C/WeaveActions.kt` | Actions | A round icon-only button on a control ground, at least the touch target in size | `ground` on/off, `tint` | 48dp target, 44dp circle, 20dp icon | D, P scale+ripple, Dis | `icon, contentDescription, onClick, enabled?, tint?, ground?` | – | `contentDescription` required | 24/14/0 (12) |
| `WeaveIconButtonPair` | `C/WeaveActions.kt` | Actions | Two icon actions joined on one pill ground with a thin divider between them (e.g | – | two 48dp targets on one pill | D, P | `first, second` | Two `WeaveIconAction` | Each described; no Dis | 0/0/0 (1) |

#### Inputs (17)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveCheckbox` | `C/WeaveInputs.kt` | Inputs | A checkbox, optionally with a label that is part of the touch target | with/without `label` | 20dp box, min 48dp row | D, S(on), Dis | `checked, onCheckedChange, label?, enabled?` | – | Checkbox role, label merged; no indeterminate | 0/0/0 (3) |
| `WeaveChip` | `C/WeaveInputs.kt` | Inputs | A selectable chip for filters and tags | free (multi) or single-choice inside `WeaveChipRow` | min 32dp high | D, S | `text, selected, onClick, icon?, leading?` | `leading`, `icon` | Checkbox role + selected; no Dis | 26/2/0 (4) |
| `WeaveChipRow` | `C/WeaveInputs.kt` | Inputs | A row of chips that scrolls sideways, padded to the screen gutter (filter rows) | `singleChoice` | scrolls sideways, gutter padding | – | `singleChoice?, content` | Row content | – | 1/2/0 (3) |
| `WeaveComposer` | `E/WeaveContent.kt` | Inputs | The message composer of a chat screen | optional voice, add, context chip | grows to 6 lines; 40dp action circle | D, busy (stop), empty (Dis action) | `text, onTextChange, onSend, placeholder?, busy?, onStop?, onVoice?, onAdd?, contextLabel?, onRemoveContext?` | – | Actions described; field not labelled | 0/0/0 (1) |
| `WeaveDatePicker` | `E/WeaveInputsExtended.kt` | Inputs | A date picker in a WeaveDialog: the month name between previous / next buttons over a WeaveCalendarMonth; months slide sideways and the chosen day fills in | single date | dialog | D, S, today | `visible, onDismiss, onConfirm, initialMillis?, title?` | – | Month buttons described | 0/0/0 (2) |
| `WeaveDayPicker` | `E/WeaveInputsExtended.kt` | Inputs | Pick days of the week | `firstDay` | 40dp circles | D, S | `selected, onSelectedChange, firstDay?` | – | Checkbox role; announces one letter per day | 2/0/0 (2) |
| `WeaveDropdownField` | `E/WeaveInputsExtended.kt` | Inputs | A field-shaped button showing the current choice and a chevron; tapping it opens a WeaveMenu (with `matchAnchorWidth = true`, in the same `Box`) or WeaveOptionSheet that the caller shows | – | min 48dp | D, P ripple, empty | `value, onClick, label?, placeholder?` | – | Button role; no F, Dis, E, no expanded state | 0/0/0 (4) |
| `WeaveInlineTextField` | `C/WeaveInlineTextField.kt` | Inputs | Text that is edited where it is read | String or `TextFieldValue` | any type style, no box | D, F (cursor only), Dis | `value, onValueChange, placeholder?, style?, color?, singleLine?, minLines?, enabled?, keyboardOptions?, keyboardActions?, visualTransformation?` | – | Placeholder is not a label | 7/0/0 (3) |
| `WeaveRadioList` | `C/WeaveInputs.kt` | Inputs | A single-choice list | optional subtitles | row height 56/48 | D, P ripple, S | `options, selected, onSelect, label, subtitle?` | – | `selected` set, but role is Button | 0/0/0 (3) |
| `WeaveSearchField` | `C/WeaveInputs.kt` | Inputs | A search field with a search icon and a clear button that appears once there is text | field, `collapsible`, or trigger (`onClick`) | 48dp pill; collapsed 44dp circle | D, F, has-text (clear button) | `query, onQueryChange, placeholder?, collapsible?` **or** `onClick, placeholder?` | – | Collapsed form described; field itself is not labelled | 3/2/0 (7) |
| `WeaveSegmented` | `C/WeaveInputs.kt` | Inputs | A segmented control | 2–4 strings | 44dp high | D, S (pill glides) | `options, selected, onSelect` | – | Tab role + selected; no Dis | 10/2/0 (6) |
| `WeaveSlider` | `E/WeaveInputsExtended.kt` | Inputs | A slider for a value in a range | continuous or `steps` | 48dp high | D, drag, Dis | `value, onValueChange, valueRange?, steps?, enabled?` | – | Range info + setProgress; no label; setProgress still acts when disabled | 0/0/0 (2) |
| `WeaveStepper` | `E/WeaveInputsExtended.kt` | Inputs | A number with minus and plus buttons; as it changes each digit rolls on its own (up when it grows, down when it shrinks), clipped to the number's line | `range`, `step` | two 48dp buttons, 56dp number | D, P, limit (button Dis) | `value, onValueChange, range?, step?` | – | Buttons "Decrease"/"Increase"; value not announced | 2/0/0 (2) |
| `WeaveSwatchPicker` | `E/WeaveInputsExtended.kt` | Inputs | Cards that preview colour choices (themes, modes, accents) | – | equal-width cards, 40dp preview | D, S (2dp accent border) | `swatches, selected, onSelect` | – | RadioButton role + label | 0/0/0 (1) |
| `WeaveSwitch` | `C/WeaveInputs.kt` | Inputs | An on/off switch | – | 36×20 track, 48dp target | D, S(on), Dis | `checked, onCheckedChange, enabled?` | – | Switch role; no own label | 2/5/1 (8) |
| `WeaveTextField` | `C/WeaveInputs.kt` | Inputs | A text field | single/multi line, `mono`, `visualTransformation` (password) | min 48dp | D, F (2dp `focusRing`), Dis, E (2dp `danger`) | `value, onValueChange, label?, placeholder?, helper?, error?, singleLine?, minLines?, mono?, enabled?, leadingIcon?, keyboardOptions?, keyboardActions?, visualTransformation?, trailing?` | `leadingIcon`, `trailing` | Label and error are separate text nodes, not tied to the field | 11/10/0 (5) |
| `WeaveTimePicker` | `E/WeaveInputsExtended.kt` | Inputs | A time picker in a WeaveDialog (Material 3's clock, themed by Weave) | 12/24 h | dialog, Material 3 clock | D, S | `visible, onDismiss, onConfirm, initialHour?, initialMinute?, is24Hour?, title?` | – | Material 3 semantics | 2/0/0 (1) |

#### Display (15)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveAvatar` | `C/WeaveDisplay.kt` | Display | A round avatar | picture or initials, `color` | default 44dp, any `size` | D | `name, size?, picture?, color?` | – | Picture described by name; initials read as letters | 0/1/0 (2) |
| `WeaveBadge` | `C/WeaveDisplay.kt` | Display | A small pill label | `tone` ×6, `solid` | `caption`, about 20dp | D | `text, tone?, solid?` | – | Text | 0/3/0 (2) |
| `WeaveBarChart` | `D/WeaveCharts.kt` | Display | A bar chart | one series | default 144dp high | D (draws in) | `values, labels, height?, color?` | – | None (labels are text) | 0/0/0 (2) |
| `WeaveCalendarMonth` | `E/WeaveCalendar.kt` | Display | A month calendar | `marked` dots, `firstDay` | 40dp day circles | D, S, today (ink colour), marked | `month, selected?, onSelect?, marked?, firstDay?` | – | Radio role; only the day number is read; marks silent | 1/0/0 (1) |
| `WeaveCarousel` | `E/WeaveDisplayExtended.kt` | Display | Swipeable cards that snap one at a time; the cards beside the current one shrink and dim | – | pager, gutter×2 peek | D | `state, page` | `page(index)` | Pager semantics | 0/0/0 (1) |
| `WeaveHeatmap` | `D/WeaveCharts.kt` | Display | A grid of cells shaded by value (activity per day, habit streaks) | `columns` | full width, square cells | D | `values, columns, color?` | – | None | 0/0/0 (1) |
| `WeaveIcon` | `C/WeaveIcon.kt` | Display | An icon from the theme's icon roles (`Weave.icons.search`), tinted and sized from tokens | static or per-frame `tint` | 16/20/24 (default 20) | D, swap (fades through) | `icon, contentDescription, tint?, size?` **or** `icon, contentDescription, tint, size?` | – | `contentDescription` nullable = decorative | 44/5/0 (2) |
| `WeaveIconTile` | `E/WeaveDisplayExtended.kt` | Display | An icon on a soft rounded tile, for leading slots of rows and feature lists | `tint` | 40dp tile, 20dp icon | D | `icon, tint?` | – | Decorative | 0/14/0 (7) |
| `WeaveImage` | `C/WeaveImage.kt` | Display | A picture that fades in over a quiet placeholder once it has loaded, instead of popping in | `shape`, `contentScale` | caller | loading placeholder, loaded; no error state | `painter, contentDescription, loaded?, contentScale?, shape?` | – | `contentDescription` | 0/3/0 (1) |
| `WeaveLineChart` | `D/WeaveCharts.kt` | Display | A line chart for one or more series over the same steps, on a dashed grid, with a legend | multi-series, `legend` | default 144dp high | D (draws in), data change | `series, height?, legend?` | – | "Line chart: " + series names | 0/0/0 (1) |
| `WeaveMetaChip` | `E/WeaveListsExtended.kt` | Display | A small meta label with an optional icon (date, author, location) for card and row footers | icon, `color` | `caption` | D (not interactive) | `text, icon?, color?` | – | Text | 2/2/0 (4) |
| `WeavePageDots` | `E/WeaveDisplayExtended.kt` | Display | Page indicator dots; the current page's dot widens into a pill | – | 8dp dots, current 20dp | D, S | `count, current` | – | None | 1/0/0 (1) |
| `WeaveSparkline` | `D/WeaveCharts.kt` | Display | A tiny trend line with no axes, for rows and stat tiles | – | min 72×24dp | D (draws in) | `values, color?` | – | None | 0/0/0 (1) |
| `WeaveStackedBar` | `D/WeaveCharts.kt` | Display | One horizontal bar split into parts (where the time or money went), with a legend row per part showing its value | `format` | 12dp bar + legend rows | D (draws in) | `segments, format?` | – | Legend text only | 0/0/0 (1) |
| `WeaveStatRow` | `E/WeaveListsExtended.kt` | Display | Two or three metrics side by side (label, big value, optional caption) | 2–3 `WeaveStat` | `numeral` | D, change rolls | `stats` | – | No merging of label and value | 0/0/0 (2) |

#### Layout (18)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveAccordion` | `E/WeaveListsExtended.kt` | Layout | An expandable card | `subtitle`, `progress` | header min 56/48dp | D, P ripple, expanded | `title, expanded, onExpandedChange, subtitle?, progress?, content` | Column content | No expanded/collapsed semantics | 0/0/0 (2) |
| `WeaveCanvas` | `E/WeaveListsExtended.kt` | Layout | The rounded-top content panel that sits inside an app's shell (under a top bar, over the background), as in Quill | – | full width, sheet radius | D | `content` | Column content | – | 0/0/0 (1) |
| `WeaveCard` | `C/WeaveLists.kt` | Layout | A card | static or clickable | 16dp padding, 8dp gaps | D, P ripple | `onClick?, content` | Column content | Button role when clickable | 6/0/1 (6) |
| `WeaveDetailGroup` | `C/WeaveDetail.kt` | Layout | A grouped card of label/value details for one record | `layout` Stacked or Inline | full width | D | `layout?, content` | `row(label, value, mono) { trailing }` | Label and value are separate nodes | 0/2/0 (1) |
| `WeaveDetailRow` | `C/WeaveDetail.kt` | Layout | One label and value inside a WeaveDetailGroup. The label is a caption in the secondary colour; the value is body text on a line of its own in Stacked, or beside the label in Inline. … | follows the group's layout | min row height (Inline) | D, blank value | `label, value, mono?, trailing?` | `trailing` | As above | 0/0/0 (1) |
| `WeaveDisclosureRow` | `E/WeaveListsExtended.kt` | Layout | A quiet one-line toggle that reveals detail underneath ("Ran 4 commands ›"), as in an assistant's transcript | – | min 48dp | D, P ripple, expanded | `text, expanded, onExpandedChange, content` | Column content | No expanded/collapsed semantics | 0/0/0 (1) |
| `WeaveDivider` | `C/WeaveDivider.kt` | Layout | A one-pixel horizontal line between rows or sections, full width | `inset`, `color` | 1 px | – | `inset?, color?` | – | – | 2/0/0 (1) |
| `WeaveFootnote` | `C/WeaveLists.kt` | Layout | Small explanatory text under a group ("Notifications are delivered at most once an hour.") | – | `caption` | D | `text` | – | Text | 7/1/0 (3) |
| `WeaveGroup` | `C/WeaveLists.kt` | Layout | A grouped stack of rows on the theme's surface | `separator` Gap (2dp cards) or Divider | full width | D, item enter/exit | `separator?, dividerInset?, content` | `item {}`, `animatedItem(visible) {}` | –; not lazy | 13/16/1 (17) |
| `WeaveListRow` | `C/WeaveLists.kt` | Layout | One row of a list or settings screen | `quiet`, `selected`, `chevron`, `value` | min 56dp, compact 48dp | D, P ripple, Dis, S (check) | `title, subtitle?, value?, chevron?, leading?, trailing?, onClick?, enabled?, control?, quiet?, selected?` | `leading`, `trailing`, `control` (below title) | Button role, or RadioButton when `selected` is set | 51/19/2 (45) |
| `WeaveOnboardingPage` | `E/WeavePatterns.kt` | Layout | A full-screen onboarding or "what's new" page | bullets, illustration, secondary action | full screen | D | `title, actionText, onAction, bullets?, illustration?, secondaryText?, onSecondary?` | `illustration` | Title not marked `heading()`; does not scroll | 0/0/0 (1) |
| `WeavePullToRefresh` | `E/WeaveGestures.kt` | Layout | Pull down at the top of content to refresh | – | 72dp threshold | D, pulling, refreshing | `refreshing, onRefresh, content` | Content | No refresh action for screen readers | 0/0/0 (1) |
| `WeaveReorderableList` | `E/WeaveGestures.kt` | Layout | A lazy list whose rows can be dragged into a new order after a long press | – | owns its `LazyColumn` | D, lifted (scale 1.02, shadow) | `items, key, onMove, itemContent` | `itemContent(item, dragging)` | No accessibility move actions | 0/0/0 (1) |
| `WeaveSectionHeader` | `C/WeaveLists.kt` | Layout | The heading above a group or section, with an optional action on the right | action, count, tinted, clickable | overline or label by theme | D, P ripple | `text, actionText?, onAction?, leading?, trailing?, color?, onClick?` | `leading`, `trailing` | Not marked `heading()` | 32/10/0 (12) |
| `WeaveSwipeActions` | `E/WeaveGestures.kt` | Layout | A row that reveals an action when swiped | start and/or end action, `tone` | 35% threshold | D, dragging, armed, triggered | `startAction?, endAction?, content` | Row content | No accessibility custom actions | 0/0/0 (2) |
| `WeaveThemeReveal` | `E/WeavePatterns.kt` | Layout | Switching theme or mode as a circle growing from the tapped control | – | wraps the app | revealing | `state, content` | Content | – | 0/0/0 (3) |
| `WeaveThumbnailCard` | `E/WeaveListsExtended.kt` | Layout | A card with a preview on top and a title and meta line underneath (documents, projects, artifacts) | `meta` | 4:3 preview | D, P ripple | `title, meta?, onClick?, preview` | `preview` | Button role when clickable | 0/0/0 (1) |
| `WeaveVisible` | `C/WeaveVisible.kt` | Layout | Shows content for a value that may be missing, with motion | null value hides | – | enter/exit | `value, content` | Content with the value | Children overlap: wrap several in a Column | 10/20/1 (4) |

#### Feedback (10)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveBanner` | `C/WeaveFeedback.kt` | Feedback | A short message across the top of a screen or section ("You're offline") | `tone` ×6, title, action, dismiss | full width | D | `message, tone?, title?, actionText?, onAction?, onDismiss?` | – | Dismiss described; no live region | 3/11/0 (2) |
| `WeaveEmptyState` | `C/WeaveFeedback.kt` | Feedback | The message shown where a list or screen has nothing yet | icon, message, action | centred, 32dp padding | D | `title, message?, icon?, actionText?, onAction?` | – | Title not marked `heading()` | 6/4/1 (4) |
| `WeaveProgressBar` | `C/WeaveFeedback.kt` | Feedback | A horizontal progress bar on a track | determinate, `color` | 4dp high | D, change | `progress, color?` | – | Range info; no label | 1/2/0 (1) |
| `WeaveProgressRing` | `E/WeaveFeedbackExtended.kt` | Feedback | A progress ring with the percentage, or a center of your own, inside | number, custom `center`, `color` | default 56dp | D, change | `progress, size?, color?, showNumber?, center?` | `center` | Range info | 5/0/0 (3) |
| `WeaveSkeleton` | `C/WeaveFeedback.kt` | Feedback | A loading placeholder that keeps the final layout | `shape` | size of its content | L, fade to content | `loading, shape?, content` | Wraps real content | Covered content stays readable to TalkBack | 3/0/0 (3) |
| `WeaveSnackbar` | `C/WeaveFeedback.kt` | Feedback | The snackbar itself | with/without action | max 504dp, min 48dp | D, P ripple on action | `message, actionLabel?, onAction?` | – | No live region | 0/0/0 (1) |
| `WeaveSnackbarHost` | `C/WeaveFeedback.kt` | Feedback | Where snackbars appear, usually at the bottom of a WeaveScaffold. Each slides up and out | 4 s, or 8 s with an action; newest replaces | – | enter/exit | `state` | – | As above | 1/0/0 (1) |
| `WeaveSpinner` | `C/WeaveFeedback.kt` | Feedback | An indeterminate spinner for work of unknown length | `color` | default 20dp | loops; still under reduce motion | `color?, size?` | – | Indeterminate range info | 1/7/0 (2) |
| `WeaveThinking` | `E/WeaveFeedbackExtended.kt` | Feedback | The "working on it" indicator for an assistant | cycling `verbs` | three dots + verb | loops; still under reduce motion | `verbs?` | – | Verb text; no live region | 0/0/0 (2) |
| `WeaveTooltip` | `E/WeaveFeedbackExtended.kt` | Feedback | A small label that appears above content on long-press and hides again after a moment | – | popup above | hidden, shown 1.5 s | `text, content` | Anchor content | Long-press only, no hover or focus | 0/0/0 (2) |

#### Overlays (7)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveDialog` | `C/WeaveOverlays.kt` | Overlays | A centred dialog over a scrim | confirm, `danger`, checkbox, custom content | max 432dp | enter/exit; no confirm Dis or L | `visible, onDismiss, title, text?, confirmText?, onConfirm?, dismissText?, danger?, checkboxLabel?, checked?, onCheckedChange?, content?` | `content` | Own window; title not `heading()` | 2/4/0 (6) |
| `WeaveFullScreenSheet` | `C/WeaveFullScreenSheet.kt` | Overlays | A modal task over the whole screen | action, `bottomBar` | full screen | enter/exit, action Dis/L | `visible, onDismiss, title, actionText, onAction, actionEnabled?, actionLoading?, bottomBar?, contentInset?, content` | `bottomBar`, Column content | Title is `heading()` | 4/1/0 (3) |
| `WeaveMenu` | `C/WeaveOverlays.kt` | Overlays | A popover menu anchored to the element it sits next to | `matchAnchorWidth` | min 200dp | enter/exit (grows from trigger) | `expanded, onDismiss, matchAnchorWidth?, content` | `WeaveMenuItem`s | Focusable popup | 0/2/0 (5) |
| `WeaveMenuItem` | `C/WeaveOverlays.kt` | Overlays | One row of a WeaveMenu: an optional icon, the label and subtitle, and a check when selected | icon, subtitle, `danger` | min 48dp | D, P ripple, S | `text, onClick, icon?, subtitle?, selected?, danger?` | – | Button role; `selected` not announced; no Dis | 0/8/0 (13) |
| `WeaveOptionSheet` | `E/WeaveOverlaysExtended.kt` | Overlays | A sheet listing many single-choice options (languages, time zones) | single choice | lazy rows in a sheet | D, P ripple, S | `visible, onDismiss, title, options, selected, onSelect, label` | – | `selected` not announced | 0/2/0 (4) |
| `WeaveSheet` | `C/WeaveOverlays.kt` | Overlays | A bottom sheet over a scrim | title, back, header action | max 92% height | enter/exit, dragging | `visible, onDismiss, title?, onBack?, action?, content` | `action`, Column content | Own window; title not `heading()`; no pane title | 7/3/0 (5) |
| `WeaveSheetPages` | `C/WeaveOverlays.kt` | Overlays | Drill-in pages inside one sheet | – | – | page slide | `stack, page` | `page` | – | 1/0/0 (3) |

#### Navigation (7)

| Component | Path | Category | Purpose | Variants | Sizes | States | Key props (`?` = optional) | Slots / composition | Accessibility | Usage N/S/T (cat) |
|---|---|---|---|---|---|---|---|---|---|---|
| `WeaveDrawer` | `E/WeaveNavigationExtended.kt` | Navigation | A push drawer | push style | 87% width | open, closed (tap only, no drag) | `open, onOpenChange, drawerContent, content` | `drawerContent`, content | Back closes; content behind is not hidden from TalkBack | 0/0/0 (2) |
| `WeaveNavBar` | `C/WeaveNavigation.kt` | Navigation | The bottom navigation bar | 3–5 items, Dot/Count badge; labels by theme | 64dp labelled, 56dp icon only | D, S, hidden with keyboard | `items, selected, onSelect` | – | Tab role, badge as state description | 0/0/0 (3) |
| `WeaveScaffold` | `C/WeaveNavigation.kt` | Navigation | A screen's frame | – | fills | – | `topBar?, bottomBar?, floatingAction?, snackbarHostState?, content` | `topBar`, `bottomBar`, `floatingAction`, content | – | 16/5/1 (17) |
| `WeaveScreens` | `C/WeaveNavigation.kt` | Navigation | An app's screens as a stack | list or `WeaveScreensState` | fills | push, pop, reset | `stack, onBack?, keepState?, screen` **or** `state, keepState?, screen` | `screen(route)` | System Back | 0/1/0 (2) |
| `WeaveTabScreens` | `C/WeaveNavigation.kt` | Navigation | The screens behind a bottom nav bar | – | fills | cross-dissolve | `selected, screen` | `screen(tab)` | – | 1/0/0 (3) |
| `WeaveTabs` | `C/WeaveNavigation.kt` | Navigation | Tabs across the top of a section, equal width, with an underline that slides to the selected tab (no ripple | equal-width strings | min 48dp | D, S (underline glides) | `tabs, selected, onSelect` | – | Tab role + selected; no scrolling tabs | 0/0/0 (2) |
| `WeaveTopBar` | `C/WeaveNavigation.kt` | Navigation | The top of a screen | compact or `largeTitle` (static), `search` row | min 56dp | D | `title, subtitle?, onBack?, largeTitle?, actions?, search?, leading?, titleLeading?` | `actions`, `search`, `leading`, `titleLeading` | Title is `heading()` | 16/5/1 (17) |

### Layer 0 primitives (`F/`, public, not counted as components)

New components are built on these.

| Primitive | Purpose | App use N/S |
|---|---|---|
| `WeaveSurface` (3 overloads: plain, action, per-frame colours) | Ground, border, lift, ripple, clip, content colour | 25/7 |
| `WeaveAction` Click / Toggle / Select | Gesture plus semantics | – |
| `WeaveIndication` PressScale / TonalRipple / NoRipple | Press look | – |
| `Modifier.weaveInteractive(action, source, enabled)` + `WeaveInteraction` | Target larger than the visual | 2/0 |
| `WeaveGroupLayout`, `weaveItemShape()`, `LocalGroupPosition` | Grouped rows and position-aware corners | 0/0 |
| `rememberWeaveSelection(selected)` | Single-owner selection colours | 2/0 |
| `animateWeaveColor(target)` | Colour animation without passing through black | 0/0 |
| `WeaveForEach(items, key)` | Keyed repeat with enter/exit | 0/0 |
| `WeaveEqualWidthRow` | Equal cells | 1/0 |
| `Modifier.animateWeaveItem(scope, motion)` | Lazy-list item motion | 23/0 |
| `weaveTrackColor()` | Track ground | 0/0 |

**Components with no app usage yet** are those showing 0/0/0 above. Their APIs have only been tried directly in the catalog. A few run in apps indirectly: `WeaveDetailRow` through `WeaveDetailGroup`, `WeaveSnackbar` through its host.

---

## 5. Existing patterns & screen templates

### Recipes (`CAT/recipes/`)

Complete, compiling screens meant to be copied.

| Recipe | Composition | Shows |
|---|---|---|
| `ListRecipe` | Scaffold → TopBar(search) → LazyColumn of SwipeActions(ListRow); Fab; Snackbar | search, filter, swipe-delete with undo, empty |
| `DetailRecipe` | Scaffold → TopBar + Menu → MetaChips, StatRow, Markdown; danger Dialog | one item and its actions |
| `FormRecipe` | List + Fab → FullScreenSheet with fields, DropdownField → Menu / OptionSheet / DatePicker | validation after touch, conditional section, saving, discard prompt |
| `SettingsRecipe` | SectionHeader + Group of ListRows with IconTile, Switch, OptionSheet, Slider in `control` | dependent rows, delete account |
| `StatesRecipe` | `AnimatedContent(fadeThrough)` over loading / empty / error / content | skeleton shaped like content, retry |
| `TabsSheetsRecipe` | Tabs + sharedAxis; OptionSheet sort; Sheet + SheetPages filter | drill-in inside a sheet |

`CAT/PatternsScreen.kt` also has interaction demos: app shell, screen transitions, scroll behaviours, overlays, micro-interactions.

### Structural patterns

**App shell:** `WeaveScaffold(bottomBar = { WeaveNavBar })` + `WeaveTabScreens(tab)`, with a `WeaveScreens` stack for drill-in. `WeaveScaffold` gives its content no padding values; bars take real space in a column.

**Screen:**
```
WeaveScaffold
├─ WeaveTopBar(title, subtitle?, onBack?, actions, search?)
├─ content: LazyColumn or scrolling Column, gutter = Weave.space.screenGutter
│    WeaveSectionHeader
│    WeaveGroup { item { WeaveListRow } }
│    WeaveFootnote
├─ WeaveFab? + snackbar host
└─ bottomBar?
```

**Choosing an overlay:**

| Use | For | Never for |
|---|---|---|
| `WeaveDialog` | short confirmation or destructive alert, 1–2 actions | typing, lists |
| `WeaveSheet` | quick choice, toggles, filters | long scrolling, keyboard forms |
| `WeaveFullScreenSheet` | create/edit, several fields, flows opening pickers | a single choice |
| `WeaveMenu` | actions or short choices at the trigger | – |

A full-screen sheet closes with X, never a back arrow, has one verb action, and asks before dropping input.

**Choosing a transition:**

| Going… | Use |
|---|---|
| between peer tabs | `tabSwitch` |
| parent → child | `screenPush` |
| into a task | `modalSheet` |
| step to step in one container | `sharedAxis` |
| trigger → menu | `popover` |
| interruption | `dialog` |
| sign in/out, account switch | `crossDissolve` |
| loading → content | `fadeThrough` |

### Patterns that exist only inside apps

Evidence of demand; none is in Weave.

| App | Local piece | What it does |
|---|---|---|
| Northstar | `NsTabBar` | floating pill tab bar, separate + button, Undo pill with a countdown border |
| Northstar | `SwipeActions` | second stage on one side (short = schedule, long = delete) |
| Northstar | `TaskRow`, `TaskCheck`, `TaskRowSkeleton` | animated check, strikethrough, wrapping metadata |
| Northstar | `BulkBar` | selection count + bulk actions replacing the nav bar |
| Northstar | `OverlayHost`, `rememberWhileOpen` | keeps an overlay composed while it closes |
| Northstar | `AddLine`, `PickRow`, `DetailRow` | inline add, multi-select row, "Add …" property row |
| Northstar | `Reorder.kt` | app-level reorder instead of `WeaveReorderableList` |
| Northstar | `Board`, `ProjectCalendar`, `Constellation`, `Bars`, `StatTile` | kanban, calendar, activity map, bars |
| Northstar | `FilterBuilderScreen`, `RepeatSheet`, `ReminderSheet`, `ReviewScreen` | query builder, recurrence, reminders, card-by-card review |
| Northstar | `AuthFlow`, `SetupScreen`, `widget/Widgets.kt`, `SyncPill` | auth, setup, home-screen widgets, sync status |
| Seal | `ChunkProgress` | labelled upload/download progress |
| Seal | `UnlockScreen`, passphrase strength | biometric + passphrase unlock |
| Seal | `RevealCopy`, record heroes, viewers | reveal/copy secret, card face, image and PDF viewers |

---

## 6. Conventions

| Topic | Rule |
|---|---|
| Component name | `Weave` + PascalCase noun. Public only if annotated |
| File | One component per file from the generator; related ones are grouped (`WeaveInputs.kt`). Package is always `com.muthukumar.weave.components` in all three tiers |
| Annotation | `@WeaveComponent(WeaveCategory.X, since = "0.1.1")`. Categories: Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation |
| Parameter order | required data → required callbacks → `modifier: Modifier = Modifier` (must be the first optional) → options → trailing content slot |
| State is hoisted | `value/onValueChange`, `checked/onCheckedChange`, `selected/onSelect`, `expanded/onExpandedChange`, `visible/onDismiss`, `open/onOpenChange` |
| Boolean names | `enabled`, `loading`, `selected`, `fullWidth`; no `is` prefix |
| Variants | emphasis = `kind` enum (`WeaveButtonKind`); meaning = `tone` (`WeaveTone`); dimensions = `size` enum (`WeaveButtonSize`); structure = `layout`/`separator` enum |
| Text vs slots | Text is a `String` parameter, icons an `ImageVector`. Slots are `leading`, `trailing`, `actions`, `control`, `content` |
| Optional parts | nullable parameter wrapped in `WeaveVisible`, so it animates |
| Models | `@Immutable data class` (`WeaveNavItem`, `WeaveStat`); state holders `@Stable class` + `remember…State()` |
| List DSL | scope with `item {}` / `row()` (`WeaveGroup`, `WeaveDetailGroup`) |
| Theming | `NorthstarTheme { }`, `TideTheme { }` and `QuillTheme { }` provide composition locals; components read `Weave.*`. Components never take a colour scheme |
| Theme flags | `elevation`, `uppercaseHeaders`, `navLabels`, `icons`; `compact` is a theme parameter |
| State visuals | handled inside Layer 0 and the component; callers pass plain values |
| Accessibility default | role from `WeaveAction`; decorative icons pass `null`; icon-only buttons require a description |
| Docs | KDoc with every `@param`, no `TODO` left; `docs/components.*` generated from it |
| Preview | private `<Name>Preview` in the same file, wrapped in `WeavePreview { }` |
| Test | `weaveSnapshot(name, weaveVariants(TestThemes.all))` = 3 themes × 2 modes × font scale 1.0 and 2.0. `weaveWindowSnapshot` for overlays. Behaviour tests beside it |

**Forbidden in components (build fails):** `clickable`, `combinedClickable`, `toggleable`, `selectable`, `border`, `background`, `indication`, `shadow`, Material ripple; per-frame allocation in draw; unskippable composables; Core using another tier; unused imports.
**Forbidden in apps (lint):** raw colours, Material components, `MaterialTheme` reads, hand-set type, raw or default motion, unkeyed lazy lists, more than 4 segments, suppressing a Weave rule. Off-scale dp is a warning.

### (a) Simple component: `C/WeaveDivider.kt`

```kotlin
/**
 * A one-pixel horizontal line between rows or sections, full width.
 *
 * @param modifier applied to the line.
 * @param inset space before the line starts, e.g. to line up with row text past a leading icon
 *   (a `Weave.space` step).
 * @param color `Weave.colors.divider`, or `border` for a stronger line; changes cross-fade.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveDivider(
    modifier: Modifier = Modifier,
    inset: Dp = 0.dp,
    color: Color = Weave.colors.divider,
) {
    val onePixel = with(LocalDensity.current) { 1.toDp() }
    WeaveSurface(modifier.padding(start = inset).fillMaxWidth().height(onePixel), ground = color) {}
}

@Preview
@Composable
private fun WeaveDividerPreview() {
    WeavePreview { WeaveDivider() }
}
```

### (b) Complex component: `WeaveSheet` body, `C/WeaveOverlays.kt`

One of the most involved components: own window, scrim, drag-to-dismiss, keyboard handling. The header and content column follow this excerpt.

```kotlin
    val motion = Weave.motion
    val drag = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = Weave.haptics
    LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
    OverlayWindow(visible, onBack ?: onDismiss, leavesFieldBelow = true) { state ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxSheet = maxHeight * 0.92f
            val dismissPx = constraints.maxHeight * 0.18f
            ScrimAndPanel(state, onDismiss, Alignment.BottomCenter, motion.modalSheet()) {
                WeaveSurface(
                    modifier
                        .fillMaxWidth()
                        .heightIn(max = maxSheet)
                        .offset { IntOffset(0, drag.value.roundToInt()) }
                        .keepTaps()
                        .draggable(
                            rememberDraggableState { delta ->
                                // At once, not queued: a step running after the finger lifts would cancel the glide back and leave the sheet hanging.
                                scope.launch(start = CoroutineStart.UNDISPATCHED) { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) }
                            },
                            Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (drag.value > dismissPx || velocity > dismissPx * 4) {
                                    haptics.gestureEnd()
                                    onDismiss()
                                } else {
                                    drag.animateTo(0f, motion.snappy())
                                }
                            },
                        ),
                    shape = Weave.shapes.sheet,
                    ground = Weave.colors.sheetGround,
                    lift = WeaveLift.Overlay,
                    propagateMinConstraints = true,
                ) {
```

### (c) Its preview, catalog entry and screenshot test

```kotlin
// C/WeaveOverlays.kt
@Preview
@Composable
private fun WeaveSheetPreview() {
    WeavePreview { WeaveSheet(visible = true, onDismiss = {}, title = "Sort by") { WeaveText("Sheet content") } }
}
// CAT/CatalogEntries.kt
CatalogEntry("WeaveSheet", WeaveCategory.Overlays) { OverlayDemo("Open sheet") { open, close -> WeaveSheet(open, close, title = "Sort by") { WeaveText("Due date") } } },

// components/src/test/…/WeaveOverlaysTest.kt
@Test
    fun sheetWindow() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }
```

---

## 7. Inconsistencies & tech debt

### Accessibility

1. **No visible focus outside text input.** Layer 0 passes `indication = null` and only collects press interactions, yet `focusRing` is documented as "Keyboard / D-pad focus ring" (`F/WeaveColors.kt:67`).
2. Section headers, dialog titles, sheet titles and empty states are not marked as headings. Top bar and full-screen sheet are.
3. Text-field label, helper and error are not linked to the field's semantics.
4. Snackbar, banner and thinking indicator are not live regions.
5. Skeleton leaves covered content readable.
6. Menu items and option-sheet rows do not announce selection. `WeaveRadioList` has selection but a Button role, while `WeaveListRow(selected=)` uses RadioButton.
7. Accordion and disclosure rows do not announce expanded/collapsed.
8. Swipe and reorder offer no accessibility actions, so they are gesture-only.
9. Bar, sparkline and heatmap have no description; line chart names series but not values.
10. Calendar days read only a number; today is colour-only; marks are silent.
11. Slider has no label parameter, and its accessibility `setProgress` works while disabled.

### Contrast [computed]

The validator does not cover status colours on their own tinted grounds, so some badge text is below 4.5:1:

| Theme | Pairs under 4.5:1 |
|---|---|
| Northstar light | success badge 4.24, warning badge 4.38 |
| Tide Pool | info badge 4.22 |
| Tide Foam | info badge 3.04, danger 4.23, warning 4.36, success 4.45 |
| Quill dark | danger badge 3.41; danger text on surface 3.43, on overlay (menu) 3.02 |
| Quill light | info badge 4.25 |

`borderStrong` on `surface` is also under 3:1 in Quill dark (2.67) and Tide Foam (2.95). It outlines unchecked checkboxes.

### Missing states

- No `enabled`: Chip, Fab, IconButtonPair, RadioList options, Segmented, Tabs, Stepper, DropdownField, MenuItem, DayPicker, SwatchPicker, DatePicker dates.
- No error state: DropdownField, Checkbox, Image.
- No indeterminate: ProgressBar, Checkbox.
- Dialog confirm has no disabled or loading state.
- No hover state anywhere.

### Duplicates and overlaps

- Copy: `WeaveCopyButton` vs private `CopyAction` (`D/WeaveMarkdown.kt:123`).
- Code block: `WeaveCodeBlock` vs the one inside `WeaveMarkdown`, which has no copy button or sideways scroll.
- `WeaveMetaChip` vs `WeaveBadge(Neutral)`: near-identical pills.
- `WeaveAccordion` vs `WeaveDisclosureRow`: same behaviour, different chevron, spring and look.
- Single choice exists as `WeaveRadioList`, `WeaveOptionSheet`, `WeaveListRow(selected=)`, `WeaveMenuItem(selected=)` with differing semantics.
- Text, search and composer fields each build their own `BasicTextField`.

### One-off styling and token violations

- `WeaveReorderableList` uses a raw shadow in every theme, and owns its `LazyColumn` with no edge auto-scroll. Northstar wrote its own reorder.
- `WeaveDialog` pads with `space5` (`C/WeaveOverlays.kt:400`), though `sheetInset` is documented for "sheets and dialogs".
- `WeaveGroup` is not lazy; the catalog hand-builds `GroupedRow` (`CAT/CatalogScreens.kt:112`) to get grouped rows in a lazy list.
- Catalog code uses raw `.background()` in `MotionScreen.kt`.
- `WeaveInlineCode` and Markdown ignore Quill's `codeInline` extras, because shared components may not read extras.

### Unused tokens

`accentPressed`, `rowGap`, `sectionGap`, `base` and `slow` durations, `enter` easing. The `indicator` radius is documented for "tab underline/pill, segmented thumb", but those use `pill` or square ends; it is really used by checkbox, inline code, link and tooltip.

### Naming and API drift

- Dates: `WeaveDatePicker` uses `Long?` UTC millis; `WeaveCalendarMonth` uses `LocalDate`.
- Selection by index (`WeaveTabs`, `WeaveSegmented`, `WeaveNavBar`, `WeaveSwatchPicker`) vs by value (`WeaveRadioList`, `WeaveOptionSheet`).
- Disclosure: `open/onOpenChange` (drawer) vs `expanded/onExpandedChange` vs `visible/onDismiss`.
- `WeaveDatePicker` cannot set the first weekday; the calendar can.
- Unused `val motion`: `C/WeaveInputs.kt:126`, `E/WeaveListsExtended.kt:216`, `E/WeaveInputsExtended.kt:322`.

### Internationalisation and RTL

- No string resources. English is hardcoded in "Back", "Close", "Clear search", "Dismiss", "Remove …", "Decrease", "Increase", "Previous month", "Next month", "Copy code", "New", "Line chart: …". Others are overridable defaults ("OK", "Cancel", "Done", "Search", "Message", "Choose").
- Equal-width rows, selection pills, slider, progress bar, drawer, swipe and charts place or draw left-to-right. Directional icons do not mirror. RTL is likely broken in these parts **[inferred]**.

### Known open work in the repo's plans

- Full QA and rebuild of Tier 2 and Tier 3 (PLAN phases E and F) is **not done**. Treat their visuals as less settled than Core.
- Open items: Markdown lacks bare links, check items and line breaks; no supported way to keep an overlay composed while it closes; Quill dark danger text contrast; Tide today marker is invisible because accent equals text.

### Stale documentation

| Where | Says | Truth |
|---|---|---|
| `SPEC.md:127,129` | `density` is a theme flag; `navLabels` is always/selectedOnly/none | `compact` is a theme parameter; `navLabels` is a boolean |
| `SPEC.md:37`, `components-data/build.gradle.kts:7` | calendar is in the data tier | it is in extended |
| `components-extended` and `components-data` `build.gradle.kts:10` | building blocks still await moving to Layer 0 | already moved |
| `components/build.gradle.kts:13` | BackHandler is for the drawer | the drawer is in extended; Core uses it for `WeaveScreens` |
| `docs/tokens.md:25` | 13 text roles | 14 including `prose` |
| `PLAN.md:62-63` | release 0.1.0 and Northstar migration unchecked | both done |
| `lint/…/MaterialDetector.kt:64` | suggests `WeaveTextField(secure = true)` | no such parameter |
| `PROGRESS.md:35` | effect stiffness max 1600 | 4000 in `TokenSpec.kt:87` |
| `AGENTS.md:19`, `SPEC.md:35`, `docs/using-weave.md:14` | Core has ~25 components | Core has over 40 |

---

## 8. Feature-coverage audit

Ratings judge **Weave itself**. App-local solutions are noted but do not raise a rating.
**Covered** = usable as is. **Partial** = pieces exist. **Missing** = nothing dedicated.

### App structure & navigation

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| App shell | Covered | `WeaveScaffold`, `WeaveNavBar`, `WeaveTabScreens`, `WeaveScreens` | Phone only |
| Top app bar | Partial | `WeaveTopBar` | Collapsing large title, scroll-under state, contextual selection mode |
| Bottom nav / tab bar | Covered | `WeaveNavBar` | No floating style (Northstar built one) |
| Side nav / nav rail | Missing | – | Everything |
| Tabs | Partial | `WeaveTabs` | Scrollable tabs, icons, badges, disabled, swipeable pages |
| Segmented control | Covered | `WeaveSegmented` | Text only, no disabled |
| Breadcrumbs | Missing | – | Everything |
| Drawer | Partial | `WeaveDrawer` | Edge drag, nav-item component, permanent form |
| Command palette | Missing | – | Everything |
| Multi-pane / master-detail | Missing | – | Panes, window-size logic |
| Deep hierarchy navigation | Partial | `WeaveScreens`, `WeaveSheetPages` | Path display, jump to ancestor, predictive-back preview |

### Entry flows

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Splash | Missing | – | Splash theme, branded hand-off |
| Onboarding / walkthrough | Partial | `WeaveOnboardingPage`, `WeaveCarousel`, `WeavePageDots` | Multi-page flow, skip, progress; page does not scroll |
| Sign in / up | Partial | `WeaveTextField`, `WeaveButton(loading)`, `WeaveBanner` | Auth template, provider buttons, show-password, strength meter |
| OTP | Missing | – | Code cells, resend timer, autofill |
| Forgot password | Partial | fields, buttons, banner | Template and sent state |
| Biometric prompt | Missing | – | Lock-screen template, fingerprint/face icons |
| Permission request screens | Partial | `WeaveOnboardingPage`, `WeaveBanner` | Rationale and denied-forever templates |

### Data display

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Simple lists | Covered | `WeaveListRow`, `WeaveGroup` | – |
| Rich lists | Partial | `WeaveListRow` slots, `WeaveMetaChip` | Long-press, metadata line, third text line, strong/unread title |
| Grouped lists | Partial | `WeaveGroup` | Lazy version |
| Sectioned lists | Partial | `WeaveSectionHeader` | Sticky and collapsible headers |
| Swipe actions | Partial | `WeaveSwipeActions` | Several actions per side, two-stage swipe, accessible alternative |
| Reorderable lists | Partial | `WeaveReorderableList` | Drag handle, auto-scroll, sections, use in an existing list |
| Infinite / paginated lists | Missing | spinner only | Load-more footer, end and retry states |
| Tables / data grids | Missing | – | Everything |
| Cards | Covered | `WeaveCard`, `WeaveThumbnailCard` | No selected or disabled state |
| Detail page | Covered | `DetailRecipe`, `WeaveDetailGroup` | No hero header |
| Key-value rows | Covered | `WeaveDetailGroup`, `WeaveDetailRow` | – |
| Timeline / activity feed | Missing | – | Connector line, nodes, time grouping |
| Tree view | Missing | `WeaveDisclosureRow` only | Indent levels, nesting |
| Kanban board | Missing | – | Columns, cross-column drag |
| Calendar: month | Partial | `WeaveCalendarMonth` | Built-in header, adjacent days, ranges, event content, today emphasis |
| Calendar: day | Missing | – | Time grid, events |
| Calendar: week | Missing | – | Time grid, week strip |
| Calendar: agenda | Missing | – | Date-grouped event list |
| Stats / KPI tiles | Partial | `WeaveStatRow`, `WeaveSparkline` | Tile, delta/trend, goal |
| Charts | Partial | `WeaveLineChart`, `WeaveBarChart`, `WeaveStackedBar`, `WeaveSparkline`, `WeaveHeatmap` | Axes values, touch inspection, area, donut, grouped bars, negatives, empty and loading states, descriptions |
| Progress / streaks | Partial | `WeaveProgressBar`, `WeaveProgressRing`, `WeaveHeatmap` | Streak counter, milestones, segmented progress |
| Badges / tags / chips | Covered | `WeaveBadge`, `WeaveMetaChip`, `WeaveChip` | Removable chip |
| Avatars | Partial | `WeaveAvatar` | Presence, size steps, scaling initials |
| Avatar groups | Missing | – | Overlap, +N |
| Media gallery | Partial | `WeaveImage`, `WeaveThumbnailCard`, `WeaveCarousel` | Grid, selection, full-screen zoom, video |
| File list | Partial | `WeaveListRow`, `WeaveIconTile` | File types, size, transfer state |
| Markdown rendering | Partial | `WeaveMarkdown` | Tables, quotes, images, task lists, nested lists, rules, bare links |
| Code rendering | Partial | `WeaveCodeBlock`, `WeaveInlineCode` | Highlighting, line numbers, wrap |
| Diff view | Missing | Quill `diffAdded` extra only | Everything |

### Input

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Text field variants | Partial | `WeaveTextField`, `WeaveInlineTextField` | Password toggle, prefix/suffix, counter, clear, read-only, success |
| Textarea | Covered | `WeaveTextField(singleLine = false, minLines)` | No max lines or counter |
| Rich-text / Markdown editor | Missing | – | Toolbar, formatting, preview |
| Search with suggestions | Partial | `WeaveSearchField` | Suggestion list, recents, submit action |
| Select | Covered | `WeaveDropdownField` + `WeaveMenu` / `WeaveOptionSheet` | Error and disabled states |
| Combobox | Missing | – | Type-to-filter select |
| Multi-select | Partial | `WeaveChip`, `WeaveCheckbox` | Multi-select sheet/field, select-all |
| Date picker | Partial | `WeaveDatePicker` | Min/max, year jump, clear, quick picks, first weekday |
| Time picker | Covered | `WeaveTimePicker` | Material clock only, no text entry |
| Range picker | Missing | – | Date and time ranges |
| Recurrence picker | Missing | `WeaveDayPicker` only | Frequency, interval, end rule |
| Slider | Partial | `WeaveSlider` | Range, label, value bubble |
| Stepper | Covered | `WeaveStepper` | Integers only, no typing |
| Switch / checkbox / radio | Covered | `WeaveSwitch`, `WeaveCheckbox`, `WeaveRadioList` | Indeterminate; per-option disabled |
| Chip / tag input | Missing | – | Tokens in a field, create, remove |
| File upload / drag-drop | Missing | – | Picker tile, progress, drop target |
| Image picker / cropper | Missing | – | Everything |
| Colour picker | Partial | `WeaveSwatchPicker` | Compact dot grid, custom colour |
| Rating | Missing | – | Everything |
| OTP input | Missing | – | Everything |
| Form layout + validation | Partial | `FormRecipe`, `WeaveFullScreenSheet`, field `error` | Form container, error summary, focus first error |
| Multi-step wizard | Missing | `sharedAxis` motion only | Step indicator, back/next bar |
| Inline edit | Covered | `WeaveInlineTextField` | – |

### Actions

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Button hierarchy | Covered | `WeaveButton` (6 kinds, 2 sizes) | Trailing icon, large size |
| Icon buttons | Covered | `WeaveIconButton`, `WeaveIconButtonPair` | Toggle, badge, small size, loading |
| FAB | Covered | `WeaveFab` | Hide on scroll, speed dial |
| Split button | Missing | – | Everything |
| Menus | Partial | `WeaveMenu`, `WeaveMenuItem` | Sections, dividers, submenus, disabled, shortcuts |
| Context menus | Missing | – | Long-press or right-click at the pointer |
| Bulk selection + action bar | Missing | – | Selection mode and bar |
| Undo | Covered | `WeaveSnackbarHostState.show(…, "Undo")` | No countdown |
| Drag and drop | Missing | reorder only | Cross-container and external drag |
| Keyboard shortcuts | Missing | – | Handling, hints, help |

### Feedback & status

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Toast / snackbar | Covered | `WeaveSnackbar`, host, state | Tone or icon, custom duration |
| Banner | Covered | `WeaveBanner` | Live region |
| Dialog / alert / confirmation | Covered | `WeaveDialog` | Confirm loading/disabled |
| Bottom sheet | Partial | `WeaveSheet`, `WeaveSheetPages`, `WeaveOptionSheet` | Partial heights, non-modal |
| Popover | Missing | `WeaveMenu` only | Free-content popover |
| Tooltip | Partial | `WeaveTooltip` | Hover, focus, rich text |
| Spinner | Covered | `WeaveSpinner` | – |
| Skeleton | Covered | `WeaveSkeleton` | Hide from screen readers |
| Progress bar | Partial | `WeaveProgressBar` | Indeterminate, label, buffer |
| Empty states | Covered | `WeaveEmptyState` | Illustration slot, secondary action |
| Error: inline | Covered | field `error`, `WeaveBanner(Danger)` | – |
| Error: page | Partial | `WeaveEmptyState` can be reused | Error template with details |
| Error: offline | Partial | `WeaveBanner`, `offline` icon | Offline page and stale-data pattern |
| Success states | Partial | `WeaveBanner(Success)`, snackbar | Success page, completion moment |
| Sync / offline indicator | Missing | – | Syncing, pending, failed, last-synced |
| Notification center | Missing | – | Inbox, unread, grouping |
| Count badges | Partial | `WeaveNavBadge`, `WeaveBadge(solid)` | Badge on any icon or avatar |

### Search & filter

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Search page | Partial | `WeaveSearchField`, `ListRecipe` | Recents, scopes, no-results template |
| Filter panel / sheet | Partial | `TabsSheetsRecipe` | Apply/reset footer, active count |
| Sort | Covered | `WeaveOptionSheet` | Direction toggle |
| Faceted filters | Missing | – | Facet groups with counts |
| Saved views | Missing | – | Everything |
| Result highlighting | Partial | `WeaveText(AnnotatedString)` | Highlight style and matcher |

### Communication & AI

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Chat thread | Missing | – | Bubbles, grouping, date separators, scroll-to-latest |
| Message composer | Covered | `WeaveComposer` | Attachments previews, mentions, several context chips |
| Streaming text | Missing | `WeaveMarkdown` re-parses whole text | Incremental rendering, cursor |
| AI assistant panel | Missing | `WeaveThinking`, `WeaveComposer`, `WeaveCanvas` as parts | Layout, suggestions, feedback row, sources |
| Agent / tool-call steps | Partial | `WeaveDisclosureRow`, `WeaveThinking` | Step status, duration, nesting, approval |
| Task / job queue status | Missing | – | Queue rows, status set, retry/cancel |
| Comments / threads | Missing | – | Everything |

### Productivity

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Task / todo item | Partial | `WeaveListRow`, `WeaveCheckbox` | Round check, strikethrough, priority, metadata |
| Subtasks | Missing | – | Nesting, progress |
| Due dates / reminders | Partial | pickers, `WeaveMetaChip` | Relative dates, overdue style, reminder editor |
| Timers / pomodoro | Missing | `WeaveProgressRing`, `WeaveRollingNumber` as parts | Countdown, controls, sessions |
| Scheduling | Missing | – | Time slots, availability |

### Learning

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Flashcards | Missing | `WeaveCarousel` as a part | Flip, swipe to grade |
| Quizzes | Missing | – | Answer states, feedback, score |
| Spaced-repetition session | Missing | – | Grade buttons, session progress, summary |
| Learning progress | Partial | `WeaveAccordion(progress)`, `WeaveProgressRing`, `WeaveHeatmap` | Path, mastery levels |

### Finance & data-heavy

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Transaction list | Partial | `WeaveListRow(value)` | Amount style, sign, pending, day totals |
| Currency / amount formatting | Missing | `WeaveRollingNumber` shows any string | Formatter, amount text, amount input |
| Budget bars | Partial | `WeaveProgressBar`, `WeaveStackedBar` | Over-budget state, limit marker, labels |
| Statement / summary views | Partial | `WeaveDetailGroup`, `WeaveStatRow` | Totals row, period switcher |

### System & dev tooling

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Logs / terminal output | Missing | `WeaveCodeBlock` static only | Live tail, levels, filter |
| Health / status dashboard | Missing | `WeaveBadge` as a part | Status dot, service rows, uptime |
| Device gauges (CPU / temp) | Partial | `WeaveProgressRing` | Thresholds, units, arc gauge |
| Usage analytics | Partial | charts, `WeaveStatRow` | Dashboard layout, period picker, comparison |

### Settings & account

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Settings list patterns | Covered | `SettingsRecipe` | – |
| Profile | Partial | `WeaveAvatar`, `WeaveListRow` | Header, edit photo |
| Preferences | Covered | `SettingsRecipe`, switches, option sheet, slider | – |
| Theme switcher | Partial | `WeaveSwatchPicker`, `WeaveSegmented`, `WeaveThemeReveal` | Packaged system/light/dark pattern |
| Integrations / connected accounts | Missing | – | Connection row and states |
| Data import / export | Missing | – | Flow, progress, summary |
| About / version | Missing | rows can be composed | Template, licences |

### Platform & quality

| Archetype | Rating | Weave pieces | What's lacking |
|---|---|---|---|
| Responsive: phone | Covered | all | Landscape and cutout insets not handled |
| Responsive: tablet | Missing | – | Window sizes, max content width, panes |
| Responsive: desktop | Missing | – | Hover, pointer, focus, dense sizes |
| Home-screen widgets | Missing | themes expose colours outside composition (`extrasOf(mode)`) | Glance components and theme bridge |
| System notifications | Missing | – | Style, channels, icon guidance |
| Desktop window chrome / menu bar / tray | Missing | Android only | Everything |
| Dark mode | Covered | two modes per theme, validated | Contrast gaps in section 7 |
| Font scaling | Partial | screenshots at 1.0 and 2.0 | Avatar initials, some single-line truncation; bar labels capped at 1.3× |
| Screen readers | Partial | roles from Layer 0 | Gaps in section 7 |
| Reduced motion | Covered | central in `Weave.motion` | – |
| RTL / i18n | Missing | week names follow locale | Mirroring, string resources |

---

## 9. Additional gaps not in the checklist

**Foundations**
- No tokens for opacity, z-index, window size or disabled treatment.
- No `dangerText`-style role, although `accentText` exists for the same problem.
- No good/bad or trend colours beyond status, and no chart-specific roles.
- No focus-visible or hover layer in Layer 0.
- No public overlay host that keeps content while closing. Northstar wrote one.
- No generic popup or window primitive; `OverlayWindow` is internal, so a new overlay must live in Core or Core must expose one.

**Components and patterns**
- Status dot, presence dot and generic dot (Northstar has `ColorDot`).
- Link-style and chip-style filter summary ("3 filters · Clear").
- Secure/secret value: mask, reveal, copy, auto-hide.
- Full-screen viewer for images and PDFs.
- Sticky bottom action bar for ordinary screens (only `WeaveFullScreenSheet` has one).
- Inline "add another" row.
- Lock or privacy cover for sensitive apps.
- What's-new/changelog, update-available and feedback flows.
- Rate-limit, quota and paywall states.
- Audio recording and playback (mic icon and voice callback exist; no waveform or recording state).
- Map or location display, QR/barcode display and scan.
- Print/share preview.

**Quality**
- No automated accessibility test; tests are visual and behavioural.
- No RTL, landscape, tablet-width or long-text (locale) screenshots.
- `components-data` has had no app usage, so its API is unproven.

---

## 10. Open questions

1. **Targets.** Do tablet, foldable, desktop and web belong in the expansion, or does Weave stay phone-first Android?
2. **Tiering.** Where do new pieces go: existing tiers, or new opt-in modules such as chat, finance or learning?
3. **Templates.** Should screen templates ship as published components, or stay copyable catalog recipes?
4. **Domain boundary.** The rule keeps one app's domain UI in that app. Are task rows, flashcards and transactions now shared enough to enter Weave?
5. **Order.** Must PLAN phases E and F (rebuilding Tier 2 and 3) finish before new components are added on top?
6. **Focus and hover.** Is a focus ring in Layer 0 a prerequisite for the expansion?
7. **Tide "pills".** Is 4dp for `pill` deliberate for every new round element, such as avatars, dots and toggles?
8. **Status text contrast.** Should failing pairs be fixed in token values, or by new `*Text` roles?
9. **Localisation.** Should component strings move to resources, to parameters, or stay English?
10. **Dates.** Should `WeaveDatePicker` move from millis to `LocalDate` before range and recurrence pickers copy it?
11. **Navigation.** Should the floating tab bar from Northstar become a `WeaveNavBar` style?
12. **Dependencies.** May Weave add libraries for charts, image loading, syntax highlighting, camera or Glance? Today it has none of these.
13. **Compatibility.** Is breaking API acceptable before 1.0.0?

---

## 11. Build, run & verify commands

Run from the repo root. Needs JDK 17 and the Android SDK; `local.properties` must set `sdk.dir`. Tests run on a JDK 21 toolchain that Gradle can download itself. No device is needed except to launch the catalog. *Read from build files; not executed during this audit.*

### Everything

```bash
./gradlew weaveCheck        # the one gate; CI runs exactly this
```
It runs each module's `check` (compile, unit tests, Android lint with Weave rules, API dump, stability), the architecture and docs-freshness tests, screenshot verification, catalog smoke tests, and the build-logic token tests. Recent CI runs of this job took up to about 11 minutes.

### Individual steps

| Goal | Command |
|---|---|
| Compile / type-check one tier | `./gradlew :components:compileDebugKotlin` (or `:components-extended:`, `:components-data:`) |
| Build the catalog APK | `./gradlew :catalog:assembleRelease` |
| Android + Weave lint | `./gradlew :components:lintDebug :catalog:lintDebug` |
| Unit tests for one tier | `./gradlew :components:testDebugUnitTest` |
| Source rules + docs freshness | `./gradlew :architecture:test` |
| Verify screenshots | `./gradlew :components:verifyRoborazziDebug` |
| Record screenshots | `./gradlew :components:recordRoborazziDebug` |
| Public API check / update | `./gradlew :components:weaveAbiCheck` / `:components:weaveAbiUpdate` |
| Recomposition stability | `./gradlew :components:weaveStabilityCheck` |
| Regenerate component docs | `./gradlew weaveDocs` |
| Token validator tests | `./gradlew -p build-logic test` |

There is no separate formatter or ktlint/detekt step.

### Launch the catalog

```bash
./gradlew :catalog:installRelease
adb shell am start -n com.muthukumar.weave.catalog/.CatalogActivity
```
Judge motion on the release build only; debug Compose stutters.

### Verify one new component

Example: `WeaveThing` in Core.

```bash
# 1. It compiles
./gradlew :components:compileDebugKotlin

# 2. It renders: run only its test and write the images
./gradlew :components:testDebugUnitTest --tests '*WeaveThingTest' -Proborazzi.test.record=true

# 3. It renders in the catalog in every theme
./gradlew :catalog:testDebugUnitTest --tests '*CatalogSmokeTest'

# 4. It obeys the source rules
./gradlew :architecture:test
```

Then **look at** the images in `components/src/test/snapshots/WeaveThing/`. Names follow `northstar_geistDark_font1.0.png`; the default matrix writes 12 files. Recording always succeeds, so a passing record step does not prove the component looks right. The preview can also be opened in Android Studio. Finish with `./gradlew weaveCheck`.

The `-Proborazzi.test.record=true` form is standard Roborazzi usage, not something this repo documents **[inferred]**. The repo's own documented command is `recordRoborazziDebug`.

---

## 12. Shared touchpoints

There are **no barrel or index exports**. A public Kotlin function in the module's package is exported automatically.

### Start with the generator

```bash
./gradlew newComponent --name=Thing --category=Display --tier=core   # core | extended | data
```

It creates the component, creates its test, and registers it in the catalog. The stub KDoc contains `TODO`, which deliberately fails the architecture test until written.

### Files to touch for one component

`<module>` is `components`, `components-extended` or `components-data`.

| File | Own / shared | How it changes |
|---|---|---|
| `<module>/src/main/kotlin/com/muthukumar/weave/components/WeaveThing.kt` | own | generated, then written |
| `<module>/src/test/kotlin/com/muthukumar/weave/components/WeaveThingTest.kt` | own | generated, then extended |
| `<module>/src/test/snapshots/WeaveThing/*.png` | own | `recordRoborazziDebug`; commit |
| `catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt` | **shared, by hand or generator** | import + entry above the markers |
| `<module>/api/<module>.api` | **shared, generated** | `./gradlew :<module>:weaveAbiUpdate`; commit |
| `docs/components.md`, `docs/components.json` | **shared, generated** | `./gradlew weaveDocs`; commit, never hand-edit |
| `SPEC.md` › Component Tiers | **shared, by hand** | add the name to its tier list. Not enforced, but the last component addition did it |

**Showcase navigation needs no edit.** The catalog list groups `catalogEntries` by category and opens each entry by name.

### Registering one component

`catalog/src/main/kotlin/com/muthukumar/weave/catalog/CatalogEntries.kt`:

```kotlin
import com.muthukumar.weave.components.WeaveThing
// weave:catalog-imports (newComponent adds imports above this line)

internal val catalogEntries: List<CatalogEntry> = listOf(
    // …existing entries…
    CatalogEntry("WeaveThing", WeaveCategory.Display) { WeaveThing("WeaveThing") },
    // weave:catalog-entries (newComponent adds entries above this line)
)
```

Keep the marker comments: the generator fails without them. A stateful entry holds its own `remember` state. Overlays use the local helper `OverlayDemo("Open sheet") { open, close -> … }`.

### Only when the component needs it

| Need | Files |
|---|---|
| New icon role | `tools/icons/build.mjs` (role → Lucide name) and `F/WeaveIcons.kt`; run `node tools/icons/build.mjs` (writes `F/WeaveDefaultIcons.kt`); `:foundation:weaveAbiUpdate`; the icon snapshot |
| New colour, type, shape or space role | `build-logic/src/main/kotlin/weave/tokens/TokenSpec.kt` (and parser/validator if it has a rule); `F/WeaveColors.kt`, `WeaveType.kt`, `WeaveShapes.kt` or `WeaveSpace.kt`; for a colour also the fade list in `F/WeaveTheme.kt`; all four `tokens/*.tokens.json` unless derived; `docs/tokens.md`; foundation API dump; affected snapshots |
| New motion | `F/WeaveMotion.kt`, `SPEC.md` › Motion, `CAT/MotionScreen.kt`, and the count of 19 in `CatalogSmokeTest`. The vocabulary is closed, so this needs the owner's decision |
| New category | `F/WeaveComponent.kt` (`WeaveCategory`) |
| Replaces a Material component | `lint/src/main/kotlin/com/muthukumar/weave/lint/MaterialDetector.kt` (`REPLACEMENTS`) and its test |
| Parameter type from an outside library | `gradle/compose-stability.conf` |
| New recipe | file in `CAT/recipes/`, a `Demo(…)` line in `CAT/PatternsScreen.kt`, a row in `docs/recipes/README.md` |
| New theme | `./gradlew newTheme --name=atlas` edits the settings, catalog, version catalog and every `TestThemes.kt` through markers |
| Release | `weave.version` in `gradle.properties`, the version in `gradle/libs.versions.toml`, `versionName` in `catalog/build.gradle.kts`; pushing tag `v<version>` makes CI publish |

### Parallel-work note

`CatalogEntries.kt`, the `.api` files and `docs/components.*` change for **every** component, so parallel branches will conflict there. Resolve `CatalogEntries.kt` by keeping both sides, then regenerate the other two instead of merging them **[inferred]**.

---

## Appendix A. Full component signatures

Generated from `docs/components.json`. All are `@Composable public fun`; a default means the parameter is optional.

```kotlin
WeaveAccordion(title: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, progress: Float? = null, content: @Composable ColumnScope.() -> Unit)
WeaveAvatar(name: String, modifier: Modifier = Modifier, size: Dp = Weave.size.touchMin - Weave.space.space1, picture: Painter? = null, color: Color = Weave.colors.brand)
WeaveBadge(text: String, modifier: Modifier = Modifier, tone: WeaveTone = WeaveTone.Neutral, solid: Boolean = false)
WeaveBanner(message: String, modifier: Modifier = Modifier, tone: WeaveTone = WeaveTone.Info, title: String? = null, actionText: String? = null, onAction: (() -> Unit)? = null, onDismiss: (() -> Unit)? = null)
WeaveBarChart(values: List<Float>, labels: List<String>, modifier: Modifier = Modifier, height: Dp = Weave.space.space18 * 2, color: Color = Weave.colors.accent)
WeaveButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, kind: WeaveButtonKind = WeaveButtonKind.Primary, enabled: Boolean = true, loading: Boolean = false, fullWidth: Boolean = false, icon: ImageVector? = null, size: WeaveButtonSize = WeaveButtonSize.Medium)
WeaveCalendarMonth(month: YearMonth, modifier: Modifier = Modifier, selected: LocalDate? = null, onSelect: (LocalDate) -> Unit = {}, marked: Set<LocalDate> = emptySet(), firstDay: DayOfWeek = DayOfWeek.SUNDAY)
WeaveCanvas(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
WeaveCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)
WeaveCarousel(state: PagerState, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit)
WeaveCheckbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, label: String? = null, enabled: Boolean = true)
WeaveChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, leading: (@Composable () -> Unit)? = null)
WeaveChipRow(modifier: Modifier = Modifier, singleChoice: Boolean = false, content: @Composable RowScope.() -> Unit)
WeaveCodeBlock(code: String, modifier: Modifier = Modifier, language: String? = null)
WeaveComposer(text: String, onTextChange: (String) -> Unit, onSend: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "Message", busy: Boolean = false, onStop: () -> Unit = {}, onVoice: (() -> Unit)? = null, onAdd: (() -> Unit)? = null, contextLabel: String? = null, onRemoveContext: () -> Unit = {})
WeaveCopyButton(text: String, modifier: Modifier = Modifier, label: String = "Copy", copiedLabel: String = "Copied")
WeaveDatePicker(visible: Boolean, onDismiss: () -> Unit, onConfirm: (Long?) -> Unit, modifier: Modifier = Modifier, initialMillis: Long? = null, title: String = "Pick a date")
WeaveDayPicker(selected: Set<DayOfWeek>, onSelectedChange: (Set<DayOfWeek>) -> Unit, modifier: Modifier = Modifier, firstDay: DayOfWeek = DayOfWeek.SUNDAY)
WeaveDetailGroup(modifier: Modifier = Modifier, layout: WeaveDetailLayout = WeaveDetailLayout.Stacked, content: WeaveDetailGroupScope.() -> Unit)
WeaveDetailRow(label: String, value: String, modifier: Modifier = Modifier, mono: Boolean = false, trailing: (@Composable () -> Unit)? = null)
WeaveDialog(visible: Boolean, onDismiss: () -> Unit, title: String, modifier: Modifier = Modifier, text: String? = null, confirmText: String? = "OK", onConfirm: () -> Unit = {}, dismissText: String? = "Cancel", danger: Boolean = false, checkboxLabel: String? = null, checked: Boolean = false, onCheckedChange: (Boolean) -> Unit = {}, content: (@Composable () -> Unit)? = null)
WeaveDisclosureRow(text: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)
WeaveDivider(modifier: Modifier = Modifier, inset: Dp = 0.dp, color: Color = Weave.colors.divider)
WeaveDrawer(open: Boolean, onOpenChange: (Boolean) -> Unit, drawerContent: @Composable ColumnScope.() -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit)
WeaveDropdownField(value: String?, onClick: () -> Unit, modifier: Modifier = Modifier, label: String? = null, placeholder: String = "Choose")
WeaveEmptyState(title: String, modifier: Modifier = Modifier, message: String? = null, icon: ImageVector? = null, actionText: String? = null, onAction: (() -> Unit)? = null)
WeaveFab(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, text: String? = null)
WeaveFootnote(text: String, modifier: Modifier = Modifier)
WeaveFullScreenSheet(visible: Boolean, onDismiss: () -> Unit, title: String, actionText: String?, onAction: () -> Unit, modifier: Modifier = Modifier, actionEnabled: Boolean = true, actionLoading: Boolean = false, bottomBar: (@Composable () -> Unit)? = null, contentInset: Dp = Weave.space.screenGutter, content: @Composable ColumnScope.() -> Unit)
WeaveGroup(modifier: Modifier = Modifier, separator: WeaveGroupSeparator = WeaveGroupSeparator.Gap, dividerInset: Dp = Dp(0f), content: WeaveGroupScope.() -> Unit)
WeaveHeatmap(values: List<Float>, columns: Int, modifier: Modifier = Modifier, color: Color = Weave.colors.accent)
WeaveIcon(icon: ImageVector, contentDescription: String?, modifier: Modifier = Modifier, tint: Color = Weave.contentColor, size: Dp = Weave.size.iconMd)
WeaveIcon(icon: ImageVector, contentDescription: String?, tint: ColorProducer, modifier: Modifier = Modifier, size: Dp = Weave.size.iconMd)
WeaveIconButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, tint: Color = Weave.colors.text, ground: Boolean = true)
WeaveIconButtonPair(first: WeaveIconAction, second: WeaveIconAction, modifier: Modifier = Modifier)
WeaveIconTile(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = Weave.colors.accent)
WeaveImage(painter: Painter, contentDescription: String?, modifier: Modifier = Modifier, loaded: Boolean = true, contentScale: ContentScale = ContentScale.Crop, shape: Shape = Weave.shapes.container)
WeaveInlineCode(text: String, modifier: Modifier = Modifier)
WeaveInlineTextField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String? = null, style: TextStyle = Weave.type.body, color: Color = Weave.colors.text, singleLine: Boolean = true, minLines: Int = 1, enabled: Boolean = true, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default, visualTransformation: VisualTransformation = VisualTransformation.None)
WeaveInlineTextField(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, modifier: Modifier = Modifier, placeholder: String? = null, style: TextStyle = Weave.type.body, color: Color = Weave.colors.text, singleLine: Boolean = true, minLines: Int = 1, enabled: Boolean = true, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default, visualTransformation: VisualTransformation = VisualTransformation.None)
WeaveLineChart(series: List<WeaveSeries>, modifier: Modifier = Modifier, height: Dp = Weave.space.space18 * 2, legend: Boolean = true)
WeaveLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, external: Boolean = false)
WeaveListRow(title: String, modifier: Modifier = Modifier, subtitle: String? = null, value: String? = null, chevron: Boolean = false, leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = null, enabled: Boolean = true, control: (@Composable () -> Unit)? = null, quiet: Boolean = false, selected: Boolean? = null)
WeaveMarkdown(markdown: String, modifier: Modifier = Modifier, onLinkClick: (String) -> Unit = {})
WeaveMenu(expanded: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, matchAnchorWidth: Boolean = false, content: @Composable ColumnScope.() -> Unit)
WeaveMenuItem(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, subtitle: String? = null, selected: Boolean = false, danger: Boolean = false)
WeaveMetaChip(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Weave.colors.textSecondary)
WeaveNavBar(items: List<WeaveNavItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
WeaveOnboardingPage(title: String, actionText: String, onAction: () -> Unit, modifier: Modifier = Modifier, bullets: List<WeaveBullet> = emptyList(), illustration: (@Composable () -> Unit)? = null, secondaryText: String? = null, onSecondary: () -> Unit = {})
WeaveOptionSheet(visible: Boolean, onDismiss: () -> Unit, title: String, options: List<T>, selected: T?, onSelect: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier)
WeavePageDots(count: Int, current: Int, modifier: Modifier = Modifier)
WeaveProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = Weave.colors.accent)
WeaveProgressRing(progress: Float, modifier: Modifier = Modifier, size: Dp = Weave.space.space14, color: Color = Weave.colors.accent, showNumber: Boolean = true, center: (@Composable () -> Unit)? = null)
WeavePullToRefresh(refreshing: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit)
WeaveRadioList(options: List<T>, selected: T?, onSelect: (T) -> Unit, label: (T) -> String, modifier: Modifier = Modifier, subtitle: (T) -> String? = { null })
WeaveReorderableList(items: List<T>, key: (T) -> Any, onMove: (from: Int, to: Int) -> Unit, modifier: Modifier = Modifier, itemContent: @Composable (item: T, dragging: Boolean) -> Unit)
WeaveRollingNumber(text: String, modifier: Modifier = Modifier, style: TextStyle = Weave.type.numeral, color: Color = Weave.colors.text)
WeaveScaffold(modifier: Modifier = Modifier, topBar: @Composable () -> Unit = {}, bottomBar: @Composable () -> Unit = {}, floatingAction: @Composable () -> Unit = {}, snackbarHostState: WeaveSnackbarHostState? = null, content: @Composable () -> Unit)
WeaveScreens(stack: List<T>, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, keepState: (T) -> Boolean = { true }, screen: @Composable (T) -> Unit)
WeaveScreens(state: WeaveScreensState<T>, modifier: Modifier = Modifier, keepState: (T) -> Boolean = { true }, screen: @Composable (T) -> Unit)
WeaveSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search", collapsible: Boolean = false)
WeaveSearchField(onClick: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search")
WeaveSectionHeader(text: String, modifier: Modifier = Modifier, actionText: String? = null, onAction: (() -> Unit)? = null, leading: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, color: Color = Color.Unspecified, onClick: (() -> Unit)? = null)
WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
WeaveSheet(visible: Boolean, onDismiss: () -> Unit, modifier: Modifier = Modifier, title: String? = null, onBack: (() -> Unit)? = null, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)
WeaveSheetPages(stack: List<T>, modifier: Modifier = Modifier, page: @Composable (T) -> Unit)
WeaveSkeleton(loading: Boolean, modifier: Modifier = Modifier, shape: Shape = weaveItemShape(), content: @Composable () -> Unit)
WeaveSlider(value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier, valueRange: ClosedFloatingPointRange<Float> = 0f..1f, steps: Int = 0, enabled: Boolean = true)
WeaveSnackbar(message: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: () -> Unit = {})
WeaveSnackbarHost(state: WeaveSnackbarHostState, modifier: Modifier = Modifier)
WeaveSparkline(values: List<Float>, modifier: Modifier = Modifier, color: Color = Weave.colors.accent)
WeaveSpinner(modifier: Modifier = Modifier, color: Color = Weave.colors.accent, size: Dp = Weave.size.iconMd)
WeaveStackedBar(segments: List<WeaveSegment>, modifier: Modifier = Modifier, format: (Float) -> String = { "%.0f".format(it) })
WeaveStatRow(stats: List<WeaveStat>, modifier: Modifier = Modifier)
WeaveStepper(value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier, range: IntRange = 0..99, step: Int = 1)
WeaveSwatchPicker(swatches: List<WeaveSwatch>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
WeaveSwipeActions(modifier: Modifier = Modifier, startAction: WeaveSwipeAction? = null, endAction: WeaveSwipeAction? = null, content: @Composable () -> Unit)
WeaveSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)
WeaveTabScreens(selected: T, modifier: Modifier = Modifier, screen: @Composable (T) -> Unit)
WeaveTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
WeaveText(text: String, modifier: Modifier = Modifier, style: TextStyle = Weave.textStyle, color: Color = Weave.contentColor, maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Ellipsis, textAlign: TextAlign? = null)
WeaveText(text: String, color: ColorProducer, modifier: Modifier = Modifier, style: TextStyle = Weave.textStyle, maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Ellipsis)
WeaveText(text: AnnotatedString, modifier: Modifier = Modifier, style: TextStyle = Weave.textStyle, color: Color = Weave.contentColor, maxLines: Int = Int.MAX_VALUE, overflow: TextOverflow = TextOverflow.Ellipsis)
WeaveTextField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier, label: String? = null, placeholder: String? = null, helper: String? = null, error: String? = null, singleLine: Boolean = true, minLines: Int = 1, mono: Boolean = false, enabled: Boolean = true, leadingIcon: ImageVector? = null, keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default, visualTransformation: VisualTransformation = VisualTransformation.None, trailing: (@Composable () -> Unit)? = null)
WeaveThemeReveal(state: WeaveThemeRevealState, modifier: Modifier = Modifier, content: @Composable () -> Unit)
WeaveThinking(modifier: Modifier = Modifier, verbs: List<String> = listOf("Thinking"))
WeaveThumbnailCard(title: String, modifier: Modifier = Modifier, meta: String? = null, onClick: (() -> Unit)? = null, preview: @Composable () -> Unit)
WeaveTimePicker(visible: Boolean, onDismiss: () -> Unit, onConfirm: (hour: Int, minute: Int) -> Unit, modifier: Modifier = Modifier, initialHour: Int = 9, initialMinute: Int = 0, is24Hour: Boolean = false, title: String = "Pick a time")
WeaveTooltip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit)
WeaveTopBar(title: String, modifier: Modifier = Modifier, subtitle: String? = null, onBack: (() -> Unit)? = null, largeTitle: Boolean = false, actions: @Composable RowScope.() -> Unit = {}, search: (@Composable () -> Unit)? = null, leading: (@Composable () -> Unit)? = null, titleLeading: (@Composable () -> Unit)? = null)
WeaveVisible(value: T?, modifier: Modifier = Modifier, content: @Composable (T) -> Unit)
```
