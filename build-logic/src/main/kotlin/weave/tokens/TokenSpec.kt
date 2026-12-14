package weave.tokens

/**
 * The Weave token contract: every key a theme's `tokens/<theme>.tokens.json` may or must contain.
 * This file is the single source of truth for the token format. The validator, the code generator and
 * docs/tokens.md all follow it. To add a token role: add it here (with a derivation if it is optional),
 * add the field to the matching runtime class in :foundation, and regenerate.
 */
object TokenSpec {
    /** The four status roles. Each has a `*Subtle` ground, a `*Text` ink and a `*Text` contrast rule. */
    val statusRoles = listOf("danger", "success", "warning", "info")

    /** Every role that reads as code, a chart, a diff or a trend; each derives from an existing role. */
    val codeRoles = listOf(
        "chartGrid", "chartAxis", "codeInline", "codeInlineGround", "diffAddedGround", "diffRemovedGround",
        "syntaxKeyword", "syntaxString", "syntaxNumber", "syntaxComment", "syntaxType", "syntaxFunction",
        "trendUp", "trendDown",
    )

    /** The grounds a status ink must read on: the status's own tinted ground and every surface text sits on. */
    private fun statusInkGrounds(status: String) = listOf("${status}Subtle", "background", "surface", "surfaceOverlay")

    /** Colour roles every mode must set. */
    val requiredColors = listOf(
        "background", "surface", "surfaceRaised", "scrim",
        "divider", "border", "borderStrong",
        "text", "textSecondary", "textTertiary",
        "accent", "onAccent",
        "danger", "success", "warning", "info",
    )

    /**
     * Optional colour roles and how each is derived when a theme leaves it out. Order matters: a derivation
     * may only use required roles or optional roles listed before it.
     */
    val derivedColors: List<Pair<String, Derivation>> = listOf(
        "surfaceOverlay" to Derivation.Copy("surfaceRaised"),
        "textDisabled" to Derivation.Mix("background", "text", 0.38),
        "accentText" to Derivation.Copy("accent"),
        "primary" to Derivation.Copy("accent"),
        "onPrimary" to Derivation.Copy("onAccent"),
        "accentSubtle" to Derivation.Mix("background", "accent", 0.16),
        "onDanger" to Derivation.BestContrast("danger"),
        "dangerSubtle" to Derivation.Mix("background", "danger", 0.14),
        "successSubtle" to Derivation.Mix("background", "success", 0.14),
        "warningSubtle" to Derivation.Mix("background", "warning", 0.14),
        "infoSubtle" to Derivation.Mix("background", "info", 0.14),
        // Status ink (badge and banner text, status rows): the first mix of the status colour toward `text`
        // that reads on the status's own tinted ground and on every surface.
        "dangerText" to Derivation.ContrastMix("danger", "text", statusInkGrounds("danger"), 4.5),
        "successText" to Derivation.ContrastMix("success", "text", statusInkGrounds("success"), 4.5),
        "warningText" to Derivation.ContrastMix("warning", "text", statusInkGrounds("warning"), 4.5),
        "infoText" to Derivation.ContrastMix("info", "text", statusInkGrounds("info"), 4.5),
        // The ground behind search matches: the warning wash, 24% over the page.
        "highlight" to Derivation.Mix("background", "warning", 0.24),
        "chartGrid" to Derivation.Copy("divider"),
        "chartAxis" to Derivation.Copy("textTertiary"),
        "codeInline" to Derivation.Copy("accentText"),
        "codeInlineGround" to Derivation.Copy("accentSubtle"),
        "diffAddedGround" to Derivation.Copy("successSubtle"),
        "diffRemovedGround" to Derivation.Copy("dangerSubtle"),
        "syntaxKeyword" to Derivation.Copy("accentText"),
        "syntaxString" to Derivation.Copy("successText"),
        "syntaxNumber" to Derivation.Copy("warningText"),
        "syntaxComment" to Derivation.Copy("textTertiary"),
        "syntaxType" to Derivation.Copy("infoText"),
        "syntaxFunction" to Derivation.Copy("text"),
        "trendUp" to Derivation.Copy("successText"),
        "trendDown" to Derivation.Copy("dangerText"),
        "focusRing" to Derivation.Copy("accentText"),
        "selection" to Derivation.Alpha("accent", 0.30),
        "controlGround" to Derivation.Copy("surfaceRaised"),
        "navSelected" to Derivation.Copy("accentSubtle"),
        "onNavSelected" to Derivation.Copy("accentText"),
        "brand" to Derivation.Copy("accent"),
        // The loading placeholder's fill: 17% of the text colour over surface, visible on any ground.
        "skeleton" to Derivation.Mix("surface", "text", 0.17),
        // The ground of sheets: grouped `surface` rows sit on it, so it must stay apart from surface.
        "sheetGround" to Derivation.Copy("background"),
    )

    val allColors: List<String> = requiredColors + derivedColors.map { it.first }

    const val PALETTE_SIZE = 8

    /**
     * Contrast rules, checked in every mode after compositing translucent colours over `background`.
     * (foreground, ground, minimum ratio). WCAG 2.2: 4.5 for text, 3.0 for UI parts and status colours.
     */
    val contrastRules: List<Triple<String, String, Double>> = buildList {
        for (fg in listOf("text", "textSecondary", "textTertiary")) {
            for (bg in listOf("background", "surface", "surfaceRaised")) add(Triple(fg, bg, 4.5))
        }
        add(Triple("accentText", "background", 4.5))
        add(Triple("accentText", "surface", 4.5))
        add(Triple("onAccent", "accent", 4.5))
        add(Triple("onPrimary", "primary", 4.5))
        add(Triple("onDanger", "danger", 4.5))
        for (s in statusRoles) add(Triple(s, "background", 3.0))
        add(Triple("borderStrong", "background", 3.0))
        add(Triple("focusRing", "background", 3.0))
        add(Triple("onNavSelected", "navSelected", 4.5))
        add(Triple("brand", "background", 3.0))
        // Status ink (badge and banner text, status rows) on its own tinted ground and on every surface.
        for (s in statusRoles) {
            add(Triple("${s}Text", "${s}Subtle", 4.5))
            for (ground in listOf("background", "surface", "surfaceOverlay")) add(Triple("${s}Text", ground, 4.5))
        }
        // Unchecked boxes and switch tracks are outlined with borderStrong: it must read on both surfaces.
        add(Triple("borderStrong", "surface", 3.0))
        add(Triple("borderStrong", "surfaceRaised", 3.0))
        // A focus ring is drawn on the page and on cards.
        add(Triple("focusRing", "surface", 3.0))
        // Text over a search highlight, and code on a raised code block.
        add(Triple("text", "highlight", 4.5))
        for (role in codeRoles.filter { it.startsWith("syntax") }) add(Triple(role, "surfaceRaised", 4.5))
    }

    /**
     * Adjacent-surface separation (SPEC › Token Validator Rules), checked in every mode as WCAG contrast
     * ratios after compositing over `background`. Grounds that should read as different layers must differ
     * by at least [TIER_MIN]; a border that is the only thing separating two grounds by at least [BORDER_MIN].
     */
    const val TIER_MIN = 1.06
    const val BORDER_MIN = 1.30

    /** The surface tiers from lowest to highest. */
    val surfaceTiers = listOf("background", "surface", "surfaceRaised", "surfaceOverlay")

    /** `skeleton` (the loading placeholder's fill) must stand out from both `background` and `surface` by this. */
    const val SKELETON_MIN = 1.10

    /** Effects springs (`enter`, `color`) settle to 95% in about 4.74/√stiffness s: 330–4000 keeps that 75–260 ms. */
    val effectsStiffness: ClosedFloatingPointRange<Double> = 330.0..4000.0

    val requiredTypeRoles = listOf(
        "display", "headline", "title", "titleSmall", "body", "bodyStrong",
        "callout", "label", "caption", "overline", "mono", "code", "numeral", "figure",
    )

    /**
     * Type roles that show figures (counts, totals, timers, IDs, code). Their digits must be tabular, or a
     * number "jumps" sideways as it changes and columns of figures do not line up.
     */
    val tabularTypeRoles = listOf("figure", "numeral", "mono", "code")

    /**
     * A role in one theme that still sets proportional figures, as "theme/role". Turning `tnum` on moves every
     * digit, which changes that theme's recorded screenshots: the role is switched on with the package that
     * records them again. Remove the entry in the same commit that sets `"tabular": true`.
     *
     * - `northstar/numeral`: Northstar's big numbers keep proportional digits until WeaveRollingNumber's
     *   screenshots are re-recorded with tabular figures.
     */
    val tabularExceptions: Set<String> = setOf("northstar/numeral")

    /** Optional type roles and the role each copies when a theme leaves it out. */
    val derivedTypeRoles: List<Pair<String, String>> = listOf(
        "prose" to "body",
    )

    val typeRoles: List<String> = requiredTypeRoles + derivedTypeRoles.map { it.first }

    val requiredShapeRoles = listOf("control", "container", "sheet", "dialog", "pill", "indicator")

    /** Optional shape roles and the role each copies when a theme leaves it out. */
    val derivedShapeRoles: List<Pair<String, String>> = listOf(
        "button" to "control",
    )

    val shapeRoles: List<String> = requiredShapeRoles + derivedShapeRoles.map { it.first }

    val spaceRoles = listOf("screenGutter", "sectionGap", "rowGap", "sheetInset", "cardInset")

    val sizeRoles = listOf("touchMin", "rowComfortable", "rowCompact", "iconSm", "iconMd", "iconLg")

    val durations = listOf("instant", "fast", "base", "slow", "deliberate")
    val easings = listOf("standard", "enter")

    /** Spatial springs (movement, size, scale): damping and stiffness tuned per theme. */
    val spatialSprings = listOf("snappy", "gentle")

    /** Effects springs (opacity, colour): only stiffness is tuned; damping is always 1.0, so they never overshoot. */
    val effectsSprings = listOf("enter", "color")
    val springs = spatialSprings + effectsSprings

    val elevationStyles = listOf("borders", "shadows", "tonal")

    /** `style.icons`: Weave's default icon set, or the theme module's own `<App>Icons`. */
    val iconSets = listOf("default", "custom")

    /** `style.headerCase`: section headers in capitals (overline look) or as written. */
    val headerCases = listOf("upper", "sentence")

    val topLevelKeys = setOf(
        "\$comment", "name", "displayName", "modes", "defaultModes", "fonts", "color", "palette",
        "type", "shape", "space", "size", "motion", "style", "extras",
    )
}

sealed interface Derivation {
    data class Copy(val from: String) : Derivation
    /** `base` moved `amount` (0..1) of the way toward `toward`. */
    data class Mix(val base: String, val toward: String, val amount: Double) : Derivation
    data class Alpha(val from: String, val alpha: Double) : Derivation
    data class BestContrast(val on: String) : Derivation

    /**
     * `base` moved toward `toward` in 5% steps (0%, 5% … 100%), taking the first step that reaches [min]
     * contrast on every one of [grounds]. Translucent colours are composited over `background` first.
     * If even the last step (the `toward` role itself) fails, the role keeps that value and the contrast
     * rule reports it, so the theme can set the role explicitly.
     */
    data class ContrastMix(
        val base: String,
        val toward: String,
        val grounds: List<String>,
        val min: Double,
    ) : Derivation
}
