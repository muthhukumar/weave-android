package weave.app

import java.io.File

/**
 * Finds places where an app switches off Weave lint rules from outside the code, which lint itself
 * cannot see: `lint.xml` severity overrides, lint baselines, and `lint { disable/ignore … }` in Gradle
 * files. Matching is on the `Weave…` id prefix, so new Weave issues are covered without a list here.
 */
object WeaveAppCheck {
    data class Violation(val file: File, val line: Int, val text: String) {
        override fun toString() = "${file.path}:$line: $text"
    }

    /** `<issue id="WeaveX" …>` in lint.xml and baselines; `id="all"` would switch Weave off too. */
    private val XML = Regex("""<issue\b[^>]*\bid\s*=\s*"(Weave[A-Z]\w*|all)"""")

    /**
     * In a Gradle file: a Weave id given to lint's switch-off DSL (`disable += "WeaveRawColor"`,
     * `informational += …`, `warning += …`, `ignore(…)` in lint.xml-style DSLs), or any `checkOnly`, which
     * turns off every rule not listed, Weave's included.
     */
    private val GRADLE = Regex("""\b(?:disable|ignore|informational|warning)\b[^\n]*"Weave[A-Z]\w*"|\bcheckOnly\b""")

    private val SKIP_DIRS = setOf("build", ".gradle", ".git", ".idea", "node_modules", ".kotlin")

    fun scan(root: File): List<Violation> =
        root.walkTopDown()
            .onEnter { it == root || it.name !in SKIP_DIRS }
            .filter { it.isFile }
            .flatMap { scanFile(it) }
            .toList()

    fun scanFile(file: File): List<Violation> {
        val regex = when {
            file.name.endsWith(".xml") -> XML
            file.name.endsWith(".gradle.kts") || file.name.endsWith(".gradle") -> GRADLE
            else -> return emptyList()
        }
        val text = file.readText()
        val lines = text.lines()
        return regex.findAll(text).map { m ->
            val at = m.range.last // the line naming the id
            val line = text.substring(0, at).count { it == '\n' } + 1
            Violation(file, line, lines[line - 1].trim())
        }.toList()
    }

    fun message(violations: List<Violation>, root: File): String = buildString {
        appendLine("Weave lint rules are switched off outside the code. Weave rules cannot be disabled, ignored or baselined.")
        for (v in violations) appendLine("  ${v.file.relativeTo(root).path}:${v.line}: ${v.text}")
        append("Fix: delete these entries, run lint, and fix each reported issue as its message says.")
    }
}
