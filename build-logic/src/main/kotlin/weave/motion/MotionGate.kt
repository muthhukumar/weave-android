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

    fun message(problems: List<String>): String = buildString {
        appendLine("Publishing is blocked: these motions have code but the user has not approved them yet.")
        for (p in problems) appendLine("  $p")
        append(
            "Fix: open the catalog app's Motion screen, let the user review each motion, and record their " +
                "approval in tokens/motion.json (status \"approved\", approvedOn date). Only the user approves a motion.",
        )
    }
}
