package weave.stability

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StabilityReportTest {
    private val good = """
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun com.weave.WeaveButton(
          stable text: String
          stable onClick: Function0<Unit>
          stable modifier: Modifier? = @static <expression>
          selected: T?
          options: List<T>
          unused stable extra: Int = @static 3
        )
        restartable skippable scheme("[androidx.compose.ui.UiComposable]") fun com.weave.WeaveButtonPreview()
        fun com.weave.rememberThing(
          unstable items: MutableList<String>
        ): Thing
        inline fun com.weave.Group(
          content: Function0<Unit>
        )
    """.trimIndent()

    @Test fun `reads flags, names and parameters`() {
        val c = StabilityReport.parse(good)
        assertEquals(listOf("com.weave.WeaveButton", "com.weave.WeaveButtonPreview", "com.weave.rememberThing", "com.weave.Group"), c.map { it.name })
        assertEquals(listOf(true, true, false, false), c.map { it.restartable })
        assertEquals(listOf("text", "onClick", "modifier", "selected", "options", "extra"), c.first().parameters.map { it.name })
        assertEquals(ReportedParameter("modifier", "Modifier?", "stable"), c.first().parameters[2])
        assertEquals("unstable", c[2].parameters.single().stability)
    }

    @Test fun `stable parameters, type parameters and composables that never restart pass`() {
        assertEquals(emptyList<String>(), StabilityReport.violations("components", good, listOf("@Composable\npublic fun WeaveButton(")))
    }

    @Test fun `an unstable or unknown parameter fails with its name and a fix`() {
        val v = StabilityReport.violations(
            "components",
            """
            restartable skippable scheme("[x]") fun com.weave.WeaveMonth(
              unstable month: YearMonth
              days: MutableList<T>
              stable modifier: Modifier? = @static <expression>
            )
            """.trimIndent(),
            listOf("@Composable\npublic fun WeaveMonth("),
        )
        assertEquals(2, v.size)
        assertTrue(v[0], "components: WeaveMonth's parameter `month: YearMonth` is unstable" in v[0])
        assertTrue(v[1], "`days: MutableList<T>` is not known to be stable" in v[1])
        assertTrue(v.all { "Fix: " in it && "gradle/compose-stability.conf" in it })
    }

    @Test fun `a composable that cannot be skipped fails`() {
        val v = StabilityReport.violations("foundation", "restartable scheme(\"[x]\") fun com.weave.Clock(\n  stable time: Long\n)", listOf("@Composable\npublic fun Clock("))
        assertEquals(1, v.size)
        assertTrue(v.single(), "foundation: Clock can never be skipped. Fix: " in v.single())
    }

    @Test fun `a public composable missing from a partial report fails`() {
        val source = """
            |@WeaveComponent(WeaveCategory.Actions)
            |@Composable
            |public fun WeaveButton(text: String) {}
            |
            |@Composable
            |@ReadOnlyComposable
            |public fun <T : Any> WeaveGone(items: List<T>) {}
            |
            |@Composable
            |private fun Hidden() {}
        """.trimMargin()
        val v = StabilityReport.missing("components", good, listOf(source))
        assertEquals(1, v.size)
        assertTrue(v.single(), "components: WeaveGone is not in the Compose compiler's report" in v.single() && "Fix: " in v.single())
    }

    @Test fun `an empty report fails instead of passing for nothing`() {
        assertTrue("Fix: " in StabilityReport.violations("components", "", listOf("@Composable\npublic fun WeaveButton(")).single())
    }

    @Test fun `a module with no composables has no stability to check`() {
        val docs = "/** What the module is for. */\npublic object WeaveTemplatesInfo"
        assertEquals(emptyList<String>(), StabilityReport.violations("templates", "", listOf(docs)))
    }
}
