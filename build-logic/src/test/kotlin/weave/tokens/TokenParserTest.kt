package weave.tokens

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class TokenParserTest {
    private val tokensDir = generateSequence(File("").absoluteFile) { it.parentFile }
        .map { it.resolve("tokens") }.first { it.resolve("template.tokens.json").exists() }

    private fun template(): MutableMap<String, Any?> {
        @Suppress("UNCHECKED_CAST")
        return JsonSlurper().parseText(tokensDir.resolve("template.tokens.json").readText()) as MutableMap<String, Any?>
    }

    private fun errorsFor(edit: (MutableMap<String, Any?>) -> Unit): List<String> {
        val t = template()
        edit(t)
        return try {
            TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(t))
            emptyList()
        } catch (e: TokenException) {
            e.errors
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun MutableMap<String, Any?>.obj(key: String) = this[key] as MutableMap<String, Any?>

    @Test
    fun everyThemeInTokensIsValid() {
        val files = tokensDir.listFiles { f -> f.name.endsWith(".tokens.json") }!!.sorted()
        assertTrue("expected token files", files.size >= 4)
        for (f in files) {
            try {
                TokenParser("tokens/${f.name}").parse(f.readText())
            } catch (e: TokenException) {
                fail("${f.name} is invalid:\n" + e.errors.joinToString("\n"))
            }
        }
    }

    @Test
    fun derivesOptionalRoles() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        assertEquals(TokenSpec.allColors.toSet(), m.colors.keys)
        // controlGround is left out of the template, so it copies surfaceRaised.
        assertEquals(m.colors.getValue("surfaceRaised"), m.colors.getValue("controlGround"))
        assertEquals(0.30, m.colors.getValue("selection").getValue("dark").a, 1e-9)
    }

    @Test
    fun missingRequiredColourIsReportedWithFix() {
        val e = errorsFor { it.obj("color").remove("danger") }
        assertTrue(e.joinToString(), e.any { "color.danger" in it && "required colour role is missing" in it && "Fix:" in it })
    }

    @Test
    fun lowContrastIsReported() {
        val e = errorsFor { (it.obj("color").obj("textTertiary"))["dark"] = "#303033" }
        assertTrue(e.joinToString(), e.any { "color.textTertiary (dark)" in it && "below 4.5:1" in it })
    }

    @Test
    fun unknownKeySuggestsNearestName() {
        val e = errorsFor { it.obj("color")["backgrond"] = it.obj("color")["background"] }
        assertTrue(e.joinToString(), e.any { "color.backgrond" in it && "did you mean \"background\"" in it })
    }

    @Test
    fun touchTargetsAreEnforced() {
        val e = errorsFor { it.obj("size")["rowCompact"] = 40 }
        assertTrue(e.joinToString(), e.any { "size.rowCompact" in it && "smaller than touchMin" in it })
    }

    @Test
    fun motionDurationsMustGrow() {
        val e = errorsFor { it.obj("motion").obj("durations")["fast"] = 500 }
        assertTrue(e.joinToString(), e.any { "durations must grow" in it })
    }

    @Test
    fun effectsSpringsCannotOvershoot() {
        // enter and color take only stiffness: damping is fixed at 1.0, so a theme cannot make them bounce.
        val e = errorsFor { it.obj("motion").obj("springs").obj("enter")["damping"] = 0.6 }
        assertTrue(e.joinToString(), e.any { "motion.springs.enter" in it && "damping" in it })
    }

    @Test
    fun removedMotionTokensAreRejected() {
        val e = errorsFor { it.obj("motion").obj("springs")["bouncy"] = mapOf("damping" to 0.6, "stiffness" to 500) }
        assertTrue(e.joinToString(), e.any { "bouncy" in it })
    }

    @Test
    fun effectsSpringsSettleInAReasonableTime() {
        val slow = errorsFor { it.obj("motion").obj("springs").obj("color")["stiffness"] = 120 }
        assertTrue(slow.joinToString(), slow.any { "motion.springs.color" in it && "75–260 ms" in it })
        assertTrue(errorsFor { it.obj("motion").obj("springs").obj("enter")["stiffness"] = 3800 }.isEmpty())
        val fast = errorsFor { it.obj("motion").obj("springs").obj("enter")["stiffness"] = 5000 }
        assertTrue(fast.joinToString(), fast.any { "motion.springs.enter" in it })
    }

    // region adjacent surfaces

    private fun MutableMap<String, Any?>.color(role: String, mode: String, hex: String) {
        val c = obj("color")
        val byMode = (c[role] as? MutableMap<String, Any?>) ?: mutableMapOf<String, Any?>().also { c[role] = it }
        byMode[mode] = hex
    }

    @Test
    fun templatePassesTheSurfaceChecks() {
        assertTrue(errorsFor { }.joinToString("\n"), errorsFor { }.isEmpty())
    }

    @Test
    fun collapsedLightSurfacesFailUnderTonalElevation() {
        val e = errorsFor {
            it.obj("style")["elevation"] = "tonal"
            it.color("surface", "light", "#FAFAF9") // same as background
        }
        assertTrue(e.joinToString("\n"), e.any { "color.surface (mode \"light\"" in it && "below 1.06:1" in it && "#FAFAF9" in it })
    }

    @Test
    fun invertedDarkElevationFails() {
        val e = errorsFor {
            it.obj("style")["elevation"] = "shadows"
            it.color("surfaceRaised", "dark", "#08080A") // darker than surface #18181B
        }
        assertTrue(e.joinToString("\n"), e.any { "dark elevation is inverted" in it && "surfaceRaised #08080A" in it })
    }

    @Test
    fun bordersThemeMayMatchSurfaceToBackgroundWithAClearBorder() {
        val ok = errorsFor { it.color("surface", "light", "#FAFAF9") }
        assertTrue(ok.joinToString("\n"), ok.isEmpty())
        val weak = errorsFor {
            it.color("surface", "light", "#FAFAF9")
            it.color("border", "light", "#EEEEEC")
        }
        assertTrue(weak.joinToString("\n"), weak.any { "color.border (mode \"light\"" in it && "below 1.3:1" in it })
    }

    @Test
    fun bordersThemeStillNeedsARaisedTier() {
        val e = errorsFor { it.color("surfaceRaised", "light", "#FFFFFF") }
        assertTrue(e.joinToString("\n"), e.any { "surfaceRaised #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun invisibleControlGroundFails() {
        val e = errorsFor { it.color("controlGround", "light", "#FFFFFF"); it.color("controlGround", "dark", "#202024") }
        assertTrue(e.joinToString("\n"), e.any { "controlGround #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun invisibleSkeletonFails() {
        val e = errorsFor { it.color("skeleton", "light", "#FFFFFF"); it.color("skeleton", "dark", "#31313A") }
        assertTrue(e.joinToString("\n"), e.any { "color.skeleton (mode \"light\"" in it && "skeleton #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun sheetGroundMatchingSurfaceFailsUnlessTheBorderSeparatesThem() {
        // Under "borders" a strong border is enough on its own…
        val ok = errorsFor { it.color("sheetGround", "light", "#FFFFFF"); it.color("sheetGround", "dark", "#101012") }
        assertTrue(ok.joinToString("\n"), ok.none { "color.sheetGround" in it })
        // …a faint one is not: grouped rows would vanish into the sheet.
        val e = errorsFor { it.color("sheetGround", "light", "#FFFFFF"); it.color("sheetGround", "dark", "#101012"); it.color("border", "light", "#FAFAFA") }
        assertTrue(e.joinToString("\n"), e.any { "color.sheetGround (mode \"light\"" in it && "sheetGround #FFFFFF vs surface #FFFFFF" in it })
    }

    @Test
    fun sheetGroundDefaultsToBackground() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        assertEquals(m.colors.getValue("background"), m.colors.getValue("sheetGround"))
    }

    @Test
    fun skeletonIsDerivedFromTextAndSurface() {
        val m = TokenParser("tokens/template.tokens.json").parse(tokensDir.resolve("template.tokens.json").readText())
        val c = m.colors
        val expected = c.getValue("surface").getValue("light").mix(c.getValue("text").getValue("light"), 0.17)
        assertEquals(expected, c.getValue("skeleton").getValue("light"))
    }

    // endregion

    @Test
    fun instantDurationCannotBeACut() {
        val errors = errorsFor { it.obj("motion").obj("durations")["instant"] = 0 }
        assertTrue(errors.toString(), errors.any { "motion.durations.instant" in it && "at least 60" in it })
    }

    @Test
    fun generatorEmitsThemeApi() {
        val m = TokenParser("tokens/tide.tokens.json").parse(tokensDir.resolve("tide.tokens.json").readText())
        val code = KotlinGenerator(m, "com.muthukumar.weave.theme.tide", "tokens/tide.tokens.json").generate()
        assertTrue(code.contains("public enum class TideMode { System, Pool, Foam }"))
        assertTrue(code.contains("public fun TideTheme("))
        assertTrue(code.contains("public data class TideExtraColors("))
        assertTrue(code.contains("public fun extrasOf(mode: WeaveMode): TideExtraColors"))
    }

    @Test
    fun customIconsAreWiredToTheThemeModule() {
        val t = template()
        t.obj("style")["icons"] = "custom"
        val m = TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(t))
        val code = KotlinGenerator(m, "com.example", "tokens/template.tokens.json").generate()
        assertTrue(code, code.contains("icons = TemplateIcons,"))
        val default = KotlinGenerator(template().let { TokenParser("tokens/template.tokens.json").parse(JsonOutput.toJson(it)) }, "com.example", "x").generate()
        assertTrue(!default.contains("icons ="))
    }

    @Test
    fun unknownIconSetIsReportedWithFix() {
        val e = errorsFor { it.obj("style")["icons"] = "material" }
        assertTrue(e.joinToString(), e.any { "style.icons" in it && "Fix:" in it && "custom" in it })
    }
}
