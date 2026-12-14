package weave.stability

/** One composable of a Compose compiler report (`<module>-composables.txt`). */
data class ReportedComposable(val name: String, val restartable: Boolean, val skippable: Boolean, val parameters: List<ReportedParameter>)

/** [stability] is `stable`, `unstable`, or empty when the compiler could not tell (decided at run time). */
data class ReportedParameter(val name: String, val type: String, val stability: String)

/**
 * Reads the Compose compiler's composables report and finds what makes a component recompose for nothing: a
 * composable that cannot be skipped, or a parameter the compiler does not know to be stable.
 */
object StabilityReport {
    private val HEADER = Regex("""^((?:[a-z]+ )*)(?:scheme\(".*"\) )?fun ([\w.<>$]+)\((\)?).*$""")
    private val PARAMETER = Regex("""^ {2}((?:stable |unstable |unused |runtime )*)(\w+|<[\w-]+>): (.+?)(?: = .*)?$""")

    /** A type parameter (`T`, `K?`) or a collection of one (`List<T>`): whether it is stable is the caller's business. */
    private val TYPE_PARAMETER = Regex("""(?:[A-Z]|(?:List|Set|Map)<[A-Z](?:, [A-Z])*>)\??""")

    fun parse(report: String): List<ReportedComposable> {
        val out = mutableListOf<ReportedComposable>()
        var open: ReportedComposable? = null
        for (line in report.lines()) {
            val header = HEADER.matchEntire(line)
            if (header != null) {
                val flags = header.groupValues[1].trim().split(' ')
                val c = ReportedComposable(header.groupValues[2], "restartable" in flags, "skippable" in flags, emptyList())
                if (header.groupValues[3].isEmpty()) open = c else out += c
                continue
            }
            val current = open ?: continue
            if (line.startsWith(")")) {
                out += current
                open = null
                continue
            }
            PARAMETER.matchEntire(line)?.let { m ->
                val words = m.groupValues[1].trim().split(' ')
                val stability = listOf("unstable", "stable").firstOrNull { it in words }.orEmpty()
                open = current.copy(parameters = current.parameters + ReportedParameter(m.groupValues[2], m.groupValues[3], stability))
            }
        }
        return out
    }

    /** A public top-level composable in source: `@Composable` (and other annotations), then `public fun <T> Name(`. */
    private val PUBLIC_COMPOSABLE = Regex("""^@Composable\n(?:@.*\n)*public (?:inline )?fun (?:<.+?> )?(?:[\w<>]+\.)?(\w+)\(""", RegexOption.MULTILINE)

    /** Public composables of [sources] the report does not mention: a partial report would let them pass unchecked. */
    fun missing(module: String, report: String, sources: List<String>): List<String> {
        val reported = parse(report).map { it.name.substringAfterLast('.') }.toSet()
        return sources.flatMap { text -> PUBLIC_COMPOSABLE.findAll(text).map { it.groupValues[1] } }.distinct().filter { it !in reported }.map {
            "$module: $it is not in the Compose compiler's report, so its stability is unknown. " +
                "Fix: run `./gradlew :$module:compileDebugKotlin --rerun`; if it stays missing, WeaveStability no longer forces full compilations"
        }
    }

    /**
     * One line per problem, each with its `Fix:`. Only restartable composables count: inline ones and those that
     * return a value run with their caller and cannot be skipped by design. A module whose sources have no
     * `@Composable` at all has nothing to check and passes; an empty report for sources that do have one still fails.
     */
    fun violations(module: String, report: String, sources: List<String>): List<String> {
        val composables = parse(report)
        if (composables.isEmpty()) {
            if (sources.none { it.contains("@Composable") }) return emptyList()
            return listOf("$module: the Compose compiler reported no composables. Fix: check that WeaveStability still passes reportsDestination")
        }
        return composables.filter { it.restartable }.flatMap { c ->
            val name = c.name.substringAfterLast('.')
            val parameters = c.parameters.filter { it.stability != "stable" && !TYPE_PARAMETER.matches(it.type) }.map { p ->
                val what = if (p.stability == "unstable") "is unstable" else "is not known to be stable"
                "$module: $name's parameter `${p.name}: ${p.type}` $what, so $name recomposes when nothing changed. " +
                    "Fix: mark the type @Immutable or @Stable if it is ours; if it is a library type that never changes in place, " +
                    "add it to gradle/compose-stability.conf; otherwise pass what the component needs instead"
            }
            if (c.skippable) {
                parameters
            } else {
                parameters + "$module: $name can never be skipped. Fix: remove @NonSkippableComposable, or give it parameters the compiler can compare"
            }
        }
    }
}
