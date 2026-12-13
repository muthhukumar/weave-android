package weave.tokens

/**
 * The Weave token contract: every key a theme's `tokens/<theme>.tokens.json` may or must contain.
 * This file is the single source of truth for the token format. The validator, the code generator and
 * docs/tokens.md all follow it. To add a token role: add it here (with a derivation if it is optional),
 * add the field to the matching runtime class in :foundation, and regenerate.
 */
object TokenSpec {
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
        "accentPressed" to Derivation.Mix("accent", "text", 0.16),
        "accentSubtle" to Derivation.Mix("background", "accent", 0.16),
        "onDanger" to Derivation.BestContrast("danger"),
        "dangerSubtle" to Derivation.Mix("background", "danger", 0.14),
        "successSubtle" to Derivation.Mix("background", "success", 0.14),
        "warningSubtle" to Derivation.Mix("background", "warning", 0.14),
        "infoSubtle" to Derivation.Mix("background", "info", 0.14),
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
        for (s in listOf("danger", "success", "warning", "info")) add(Triple(s, "background", 3.0))
        add(Triple("borderStrong", "background", 3.0))
        add(Triple("focusRing", "background", 3.0))
        add(Triple("onNavSelected", "navSelected", 4.5))
        add(Triple("brand", "background", 3.0))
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
        "callout", "label", "caption", "overline", "mono", "code", "numeral",
    )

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

    val spaceRoles = listOf("screenGutter", "sectionGap", "rowGap", "sheetInset")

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
}
