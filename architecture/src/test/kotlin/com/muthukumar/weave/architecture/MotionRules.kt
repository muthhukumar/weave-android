package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.container.KoScope
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * tokens/motion.json ↔ code. Statuses (SPEC "Motion"):
 * - `named-in-spec`: public code allowed; `approved`: the user approved it (with `approvedOn`);
 * - `proposed`: catalog preview only, never public API.
 */
object MotionRules {
    data class Entry(val name: String, val status: String, val approvedOn: String?)

    /** A `@WeaveMotionApi("name")` declaration. */
    data class Api(val name: String, val public: Boolean, val where: String)

    private val STATUSES = setOf("named-in-spec", "proposed", "approved")
    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")

    fun parse(json: String): List<Entry> =
        Json.parseToJsonElement(json).jsonObject.getValue("motions").jsonArray.map { e ->
            val o = e.jsonObject
            Entry(
                name = o.getValue("name").jsonPrimitive.content,
                status = o.getValue("status").jsonPrimitive.content,
                approvedOn = o["approvedOn"]?.takeIf { it != JsonNull }?.jsonPrimitive?.content,
            )
        }

    /** Every @WeaveMotionApi function or property in [scope]. */
    fun apis(scope: KoScope): List<Api> {
        fun arg(text: String) = Regex("""@WeaveMotionApi\(\s*(?:name\s*=\s*)?"([^"]+)"""").find(text)?.groupValues?.get(1)
        val fns = scope.functions(true, false).filter { it.hasAnnotationWithName("WeaveMotionApi") }
            .map { Api(arg(it.text) ?: "?", it.hasPublicOrDefaultModifier, "${it.containingFile.name}: ${it.name}") }
        val props = scope.properties(true).filter { it.hasAnnotationWithName("WeaveMotionApi") }
            .map { Api(arg(it.text) ?: "?", it.hasPublicOrDefaultModifier, "${it.containingFile.name}: ${it.name}") }
        return fns + props
    }

    /**
     * Public motion API that is not annotated: public functions of `class WeaveMotion`, and public
     * top-level functions in WeaveMotion*.kt files.
     */
    fun unannotated(scope: KoScope): List<String> {
        val members = scope.classes().filter { it.name == "WeaveMotion" }.flatMap { it.functions() }
        val topLevel = scope.functions(false, false).filter { it.isTopLevel && it.containingFile.name.startsWith("WeaveMotion") }
        return (members + topLevel)
            .filter { it.hasPublicOrDefaultModifier && !it.hasAnnotationWithName("WeaveMotionApi") }
            .map { "${it.containingFile.name}: ${it.name}" }
    }

    fun violations(entries: List<Entry>, apis: List<Api>, unannotated: List<String>): List<String> {
        val out = mutableListOf<String>()
        val byName = entries.associateBy { it.name }
        entries.groupBy { it.name }.filter { it.value.size > 1 }.keys.forEach {
            out += "motion.json: \"$it\" is listed twice. Fix: keep one entry"
        }
        for (e in entries) {
            if (e.status !in STATUSES) out += "motion.json: \"${e.name}\" has unknown status \"${e.status}\". Fix: use one of $STATUSES"
            if (e.status == "approved" && (e.approvedOn == null || !DATE.matches(e.approvedOn))) {
                out += "motion.json: \"${e.name}\" is approved without an approvedOn date. Fix: set approvedOn to the yyyy-MM-dd the user approved it"
            }
            if (e.status != "approved" && e.approvedOn != null) {
                out += "motion.json: \"${e.name}\" has approvedOn but status ${e.status}. Fix: only the user approves; clear approvedOn"
            }
            val publicCode = apis.any { it.public && it.name == e.name }
            if (e.status != "proposed" && !publicCode) {
                out += "motion.json: \"${e.name}\" (${e.status}) has no public @WeaveMotionApi(\"${e.name}\") code. Fix: implement it in " +
                    "foundation's WeaveMotion, or set it back to proposed"
            }
        }
        for (a in apis) {
            val e = byName[a.name]
            when {
                e == null -> out += "${a.where}: @WeaveMotionApi(\"${a.name}\") is not in tokens/motion.json. Fix: add it as " +
                    "\"proposed\" and keep its code internal (catalog preview only) until the user approves it"
                e.status == "proposed" && a.public -> out += "${a.where}: \"${a.name}\" is proposed, so it cannot be public API. " +
                    "Fix: make it internal (catalog preview only); it becomes public after the user approves it"
            }
        }
        for (u in unannotated) {
            out += "$u: public motion API without @WeaveMotionApi. Fix: annotate it @WeaveMotionApi(\"<registry name>\")"
        }
        return out
    }
}
