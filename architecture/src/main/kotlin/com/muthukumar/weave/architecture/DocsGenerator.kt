package com.muthukumar.weave.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

/**
 * Generates docs/components.md, docs/components.json and docs/index.md from each public component's
 * `@WeaveComponent` (or template's `@WeaveTemplate`), KDoc, keywords, parameters and `@Preview` (used as the
 * example). Never edit those files by hand: run `./gradlew weaveDocs`. `weaveCheck` fails when they are stale.
 */
object DocsGenerator {
    data class Param(val name: String, val type: String, val default: String?, val doc: String)

    /**
     * One documented composable: a component ([kind] null, [category] a `WeaveCategory`) or a screen template
     * ([kind] its `WeaveTemplateKind`, [category] "Templates").
     */
    data class Component(
        val name: String, val category: String, val since: String, val summary: String,
        val params: List<Param>, val example: String, val file: String,
        val keywords: List<String> = emptyList(), val kind: String? = null,
    ) {
        /**
         * What the index lists in its "I need …" column: the annotation's keywords, or the KDoc's first sentence
         * while a component has none yet (Wave 1 adds keywords). KDoc links show as plain names, and a sentence
         * never ends inside "e.g." or "i.e.".
         */
        val findAs: String
            get() = when {
                keywords.isNotEmpty() -> keywords.joinToString(", ")
                else -> summary.replace(Regex("""\s+"""), " ").trim()
                    .let { plainLinks(it) }
                    .let { it.substring(0, (DocsGenerator.firstSentenceEnd(it).takeIf { i -> i >= 0 } ?: it.length)) }
                    .removeSuffix(".")
                    .let { if (it.length <= 160) it else it.take(it.lastIndexOf(' ', 160)).trimEnd() + "…" }
                    .ifEmpty { name }
            }

        /** The docs page a reader lands on. */
        val link: String
            get() = if (kind != null) "patterns/templates/$name.md" else "components.md#${name.lowercase()}"
    }

    /** The three generated files, as text. */
    data class Docs(val markdown: String, val json: String, val index: String)

    /** A runnable journey from the catalog's Flows tab. */
    data class Flow(val title: String)

    /** Category order, read from `enum class WeaveCategory` in foundation. */
    fun categories(foundationText: String): List<String> =
        Regex("""enum class WeaveCategory\s*\{([^}]*)\}""").find(foundationText)?.groupValues?.get(1)
            ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    /** Template kind order, read from `enum class WeaveTemplateKind` in foundation. */
    fun templateKinds(foundationText: String): List<String> =
        Regex("""enum class WeaveTemplateKind\s*\{([^}]*)\}""").find(foundationText)?.groupValues?.get(1)
            ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    fun components(scope: KoScope): List<Component> =
        ComponentRules.publicComposables(scope).mapNotNull { f ->
            // An old overload that only keeps callers compiling is not something to choose from the docs.
            if (f.annotations.any { it.name == "Deprecated" }) return@mapNotNull null
            val component = f.annotations.firstOrNull { it.name == "WeaveComponent" }
            val template = f.annotations.firstOrNull { it.name == "WeaveTemplate" }
            when {
                component != null -> documented(f, component.text, category = Regex("""WeaveCategory\.(\w+)""").find(component.text)?.groupValues?.get(1) ?: "?", kind = null)
                template != null -> documented(f, template.text, category = "Templates", kind = Regex("""WeaveTemplateKind\.(\w+)""").find(template.text)?.groupValues?.get(1) ?: "?")
                else -> null
            }
        }.sortedBy { it.name }

    private fun documented(f: KoFunctionDeclaration, annotation: String, category: String, kind: String?): Component {
        val kdoc = f.kDoc
        val paramDocs = kdoc?.paramTags?.associate { it.value to it.description.trim() } ?: emptyMap()
        return Component(
            name = f.name,
            category = category,
            since = Regex("""since\s*=\s*"([^"]+)"""").find(annotation)?.groupValues?.get(1) ?: "?",
            summary = kdoc?.description?.trim().orEmpty(),
            params = f.parameters.map { p -> Param(p.name, p.type.text, p.defaultValue, paramDocs[p.name].orEmpty()) },
            example = example(f),
            file = modulePath(f.containingFile.path),
            keywords = keywords(annotation),
            kind = kind,
        )
    }

    /** `keywords = ["otp", "pin"]` → `["otp", "pin"]`. */
    fun keywords(annotation: String): List<String> {
        val list = Regex("""keywords\s*=\s*\[([^\]]*)]""", RegexOption.DOT_MATCHES_ALL).find(annotation)?.groupValues?.get(1) ?: return emptyList()
        return Regex("\"([^\"]*)\"").findAll(list).map { it.groupValues[1] }.toList()
    }

    /** `components-extended/src/main/…/X.kt`: the path from the component's module down. */
    internal fun modulePath(path: String): String {
        val normalized = path.invariantSeparatorsPath
        val module = ComponentRules.ALL_MODULES.sortedByDescending { it.length }.firstOrNull { "/$it/src/" in normalized }
        return if (module != null) "$module/src/" + normalized.substringAfter("/$module/src/") else "components/" + normalized.substringAfter("/components/")
    }

    /** The body of the component's @Preview function, which shows typical use. */
    private fun example(f: KoFunctionDeclaration): String {
        val call = Regex("""\b${f.name}\s*[({]""")
        val preview = f.containingFile.functions(false, false)
            .firstOrNull { it.hasAnnotationWithName("Preview") && call.containsMatchIn(it.text) } ?: return ""
        val text = preview.text
        val body = if (Regex("""\)\s*=""").containsMatchIn(text.substringBefore("{"))) {
            text.substringAfter("=").trim()
        } else {
            text.substringAfter(") {").substringBeforeLast("}")
        }
        return body.trimIndent().trim()
    }

    fun markdown(components: List<Component>, categories: List<String>, kinds: List<String> = emptyList()): String = buildString {
        appendLine("# Weave components")
        appendLine()
        appendLine("Generated by `./gradlew weaveDocs` from each component's `@WeaveComponent`, KDoc and `@Preview`,")
        appendLine("and each screen template's `@WeaveTemplate`. Do not edit by hand; `./gradlew weaveCheck` fails when")
        appendLine("this file is stale. To find something by what it does, read [index.md](index.md).")
        appendLine()
        val componentsOnly = components.filter { it.kind == null }
        if (components.isEmpty()) {
            appendLine("No components yet.")
            return@buildString
        }
        val order = categories + (componentsOnly.map { it.category }.distinct() - categories.toSet())
        for (cat in order) {
            val inCat = componentsOnly.filter { it.category == cat }
            if (inCat.isEmpty()) continue
            appendLine("## $cat")
            appendLine()
            for (c in inCat) appendSection(c)
        }
        val templates = components.filter { it.kind != null }
        if (templates.isNotEmpty()) {
            val kindOrder = kinds + (templates.mapNotNull { it.kind }.distinct() - kinds.toSet())
            for (kind in kindOrder) {
                val inKind = templates.filter { it.kind == kind }
                if (inKind.isEmpty()) continue
                appendLine("## Templates · $kind")
                appendLine()
                for (c in inKind) appendSection(c)
            }
        }
    }.trimEnd() + "\n"

    private fun StringBuilder.appendSection(c: Component) {
        appendLine("### ${c.name}")
        appendLine()
        if (c.summary.isNotEmpty()) appendLine(c.summary).also { appendLine() }
        appendLine("Since ${c.since} · `${c.file}`")
        appendLine()
        if (c.params.isNotEmpty()) {
            appendLine("| Parameter | Type | Default | Description |")
            appendLine("|---|---|---|---|")
            for (p in c.params) {
                fun cell(s: String) = s.replace("|", "\\|").replace("\n", " ")
                appendLine("| `${p.name}` | `${cell(p.type)}` | ${p.default?.let { "`${cell(it)}`" } ?: "—"} | ${cell(p.doc)} |")
            }
            appendLine()
        }
        if (c.example.isNotEmpty()) {
            appendLine("```kotlin")
            appendLine(c.example)
            appendLine("```")
            appendLine()
        }
    }

    fun json(components: List<Component>): String {
        val arr: JsonArray = buildJsonArray {
            for (c in components) add(
                buildJsonObject {
                    put("name", c.name)
                    put("category", c.category)
                    put("kind", c.kind?.let { JsonPrimitive(it) } ?: JsonNull)
                    put("since", c.since)
                    put("summary", c.summary)
                    put("keywords", buildJsonArray { c.keywords.forEach { add(JsonPrimitive(it)) } })
                    put("file", c.file)
                    put(
                        "parameters",
                        buildJsonArray {
                            for (p in c.params) add(
                                buildJsonObject {
                                    put("name", p.name)
                                    put("type", p.type)
                                    put("default", p.default?.let { JsonPrimitive(it) } ?: JsonNull)
                                    put("description", p.doc)
                                },
                            )
                        },
                    )
                    put("example", c.example)
                },
            )
        }
        return Json { prettyPrint = true }.encodeToString(JsonArray.serializer(), arr) + "\n"
    }

    /**
     * docs/index.md: "I need … → use …", built from keywords (or a component's first KDoc sentence until Wave 1
     * adds them), grouped by category, then templates by kind and the flows. Agents search this page first.
     */
    fun index(components: List<Component>, categories: List<String>, kinds: List<String>, flows: List<Flow>): String = buildString {
        appendLine("# Weave index")
        appendLine()
        appendLine("Generated by `./gradlew weaveDocs` from each component's `@WeaveComponent` and each template's")
        appendLine("`@WeaveTemplate` keywords, with the first sentence of the KDoc while a component has none yet. Do not")
        appendLine("edit by hand; `./gradlew weaveCheck` fails when this file is stale.")
        appendLine()
        appendLine("Looking for a piece of UI? Find the words below, then open the component or template it names.")
        appendLine("Nothing fits: compose the screen from smaller components, and report the missing piece to the Weave owner.")
        appendLine()
        val componentsOnly = components.filter { it.kind == null }
        val order = categories + (componentsOnly.map { it.category }.distinct() - categories.toSet())
        for (cat in order) {
            val inCat = componentsOnly.filter { it.category == cat }
            if (inCat.isEmpty()) continue
            appendLine("## $cat")
            appendLine()
            appendIndexTable(inCat)
        }
        val templates = components.filter { it.kind != null }
        if (templates.isNotEmpty()) {
            appendLine("## Templates")
            appendLine()
            appendLine("A template is a whole screen: copy its recipe and fill the slots with your data.")
            appendLine()
            val kindOrder = kinds + (templates.mapNotNull { it.kind }.distinct() - kinds.toSet())
            for (kind in kindOrder) {
                val inKind = templates.filter { it.kind == kind }
                if (inKind.isEmpty()) continue
                appendLine("### $kind")
                appendLine()
                appendIndexTable(inKind)
            }
        }
        if (flows.isNotEmpty()) {
            appendLine("## Flows")
            appendLine()
            appendLine("A flow is a whole journey, screen by screen, running in the catalog's Flows tab.")
            appendLine()
            appendLine("| I need… | Use |")
            appendLine("|---|---|")
            for (flow in flows) appendLine("| a whole task, start to finish | **${flow.title}** (catalog's Flows tab) |")
            appendLine()
        }
    }.trimEnd() + "\n"

    private fun StringBuilder.appendIndexTable(items: List<Component>) {
        appendLine("| I need… | Use |")
        appendLine("|---|---|")
        // Overloads of one component share its name and docs anchor: list the component once.
        for (c in items.distinctBy { it.name }) appendLine("| ${c.findAs.replace("|", "\\|")} | [`${c.name}`](${c.link}) |")
        appendLine()
    }

    /** Flow titles in the catalog's registry text, in registry order (empty when nothing is registered). */
    fun flows(registry: String): List<Flow> =
        Regex("""FlowEntry\("([^"]+)\"""").findAll(registry).map { Flow(it.groupValues[1]) }.toList()

    /** Flows from the catalog's registry file, if there is one. */
    fun flows(root: File): List<Flow> {
        val registry = File(root, "catalog/src/main/kotlin/com/muthukumar/weave/catalog/FlowEntries.kt")
        return if (registry.exists()) flows(registry.readText()) else emptyList()
    }

    /**
     * Where a KDoc's first sentence ends, or -1 when it is one sentence. "e.g." and "i.e." do not end one:
     * "… joined on one pill ground (e.g. copy and share)" stays whole.
     */
    fun firstSentenceEnd(text: String): Int =
        Regex("""(?<!e\.g)(?<!i\.e)\.\s""").find(text)?.range?.first ?: -1

    /**
     * KDoc links as plain names: `[WeaveText]` → `WeaveText`, and a fully qualified target keeps its last segment.
     * Markdown links (`[text](url)`) and text in backticks stay as they are.
     */
    fun plainLinks(text: String): String = text.split('`').mapIndexed { i, part ->
        if (i % 2 == 1) part else part.replace(KDOC_LINK) { m -> m.groupValues[1].substringAfterLast('.') }
    }.joinToString("`")

    /** A bracketed target not followed by `(`: a KDoc link, not a Markdown link. */
    private val KDOC_LINK = Regex("""\[([^\[\]]+)](?!\()""")

    /** (markdown, json, index) for the real sources; paths are relative to the project root. */
    fun generate(root: File): Docs {
        val components = components(Konsist.scopeFromDirectories(ComponentRules.ALL_MODULES.map { "$it/src/main" }))
        val foundation = File(root, "foundation/src/main/kotlin/com/muthukumar/weave/WeaveComponent.kt").readText()
        val cats = categories(foundation)
        val kinds = templateKinds(foundation)
        return Docs(
            markdown = markdown(components, cats, kinds),
            json = json(components),
            index = index(components, cats, kinds, flows(root)),
        )
    }
}

/** `./gradlew weaveDocs` */
fun main(args: Array<String>) {
    val root = File(args.firstOrNull() ?: ".")
    val docs = DocsGenerator.generate(root)
    File(root, "docs").mkdirs()
    File(root, "docs/components.md").writeText(docs.markdown)
    File(root, "docs/components.json").writeText(docs.json)
    File(root, "docs/index.md").writeText(docs.index)
    println("Wrote docs/components.md, docs/components.json and docs/index.md")
}
