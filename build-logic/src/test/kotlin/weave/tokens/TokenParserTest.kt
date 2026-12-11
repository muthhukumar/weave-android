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
        assertEquals(m.colors.getValue("surfaceRaised"), m.colors.getValue("surfaceOverlay"))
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
