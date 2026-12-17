plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.roborazzi) apply false
    id("weave.root") // newComponent, newTheme
}

/**
 * The one command. Everything that must hold for Weave to be correct runs here; CI runs the same checks,
 * split across parallel jobs named after the shard tasks below. Contributors (human or model) run
 * `./gradlew weaveCheck` before every commit.
 */
val checkable = subprojects.filter { it.buildFile.exists() }

val weaveShardModules = mapOf(
    "Fast" to setOf(":architecture", ":lint", ":version-catalog", ":themes:northstar"),
    "Core" to setOf(":foundation", ":components", ":testing"),
    "Extended" to setOf(":components-extended", ":components-data"),
    "Templates" to setOf(":templates"),
    "Catalog" to setOf(":catalog"),
)
require(checkable.all { it.path in weaveShardModules.values.flatten() }) {
    "Add new modules to a weaveCheck CI shard in build.gradle.kts: " +
        checkable.map { it.path }.filter { path -> weaveShardModules.values.none { path in it } }
}

val weaveShardTasks = weaveShardModules.map { (name, paths) ->
    val selected = checkable.filter { it.path in paths }
    tasks.register("weaveCheck$name") {
        group = "verification"
        description = "CI shard $name of weaveCheck: " + selected.joinToString { it.path } + "."
        dependsOn(selected.map { "${it.path}:check" })
        // Screenshot tests: verify against the recorded snapshots (record with ./gradlew recordRoborazziDebug).
        dependsOn(
            selected.filter { it.pluginManager.hasPlugin("io.github.takahirom.roborazzi") }
                .map { "${it.path}:verifyRoborazziDebug" },
        )
        if (name == "Fast") {
            // Token contract, validator and code generator tests (every tokens/*.tokens.json must be valid).
            dependsOn(gradle.includedBuild("build-logic").task(":test"))
        }
    }
}

tasks.register("weaveCheck") {
    group = "verification"
    description = "Runs every Weave guardrail: token validation, build, lint, unit + architecture + screenshot tests."
    dependsOn(weaveShardTasks)
}
