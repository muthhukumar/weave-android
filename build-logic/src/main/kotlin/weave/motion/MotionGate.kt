package weave.motion

import groovy.json.JsonSlurper

/**
 * Release gate for tokens/motion.json: a version can be published only when every motion that has code
 * is `approved` by the user (from the catalog Motion screen). `proposed` motions have no public code, so
 * they do not block a release.
 */
object MotionGate {
    fun problems(json: String): List<String> {
        val root = JsonSlurper().parseText(json) as Map<*, *>
        val motions = root["motions"] as List<*>
        return motions.map { it as Map<*, *> }
            .filter { it["status"] == "named-in-spec" }
            .map { "${it["name"]}: status is named-in-spec, not approved" }
    }

    /**
     * [json] with motion [name] set to approved on [date] (yyyy-MM-dd). Edits only that entry's line, so the
     * file keeps its layout. Run by the user from the catalog's "Copy approve command".
     */
    fun approve(json: String, name: String, date: String): String {
        val lines = json.lines()
        val index = lines.indexOfFirst { it.contains("\"name\": \"$name\"") }
        if (index < 0) {
            val known = Regex("\"name\": \"([^\"]+)\"").findAll(json).map { it.groupValues[1] }.toList()
            throw IllegalArgumentException(
                "No motion named \"$name\" in tokens/motion.json.\nFix: use one of ${known.joinToString()}.",
            )
        }
        val line = lines[index]
            .replace(Regex("\"status\": \"[^\"]*\""), "\"status\": \"approved\"")
            .replace(Regex("\"approvedOn\": (null|\"[^\"]*\")"), "\"approvedOn\": \"$date\"")
        return lines.toMutableList().apply { set(index, line) }.joinToString("\n")
    }

    fun message(problems: List<String>): String = buildString {
        appendLine("Publishing is blocked: these motions have code but the user has not approved them yet.")
        for (p in problems) appendLine("  $p")
        append(
            "Fix: the user reviews each motion on the catalog app's Motion screen and runs " +
                "`./gradlew approveMotion --name=<motion>` for each one they approve. Only the user approves a motion.",
        )
    }
}
