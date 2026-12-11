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
 * The one command. Everything that must hold for Weave to be correct runs here; CI runs exactly this.
 * Contributors (human or model) run `./gradlew weaveCheck` before every commit.
 */
tasks.register("weaveCheck") {
    group = "verification"
    description = "Runs every Weave guardrail: token validation, build, lint, unit + architecture + screenshot tests."
    dependsOn(subprojects.filter { it.buildFile.exists() }.map { "${it.path}:check" })
    // Screenshot tests: verify against the recorded snapshots (record with ./gradlew recordRoborazziDebug).
    dependsOn(
        subprojects.filter { it.pluginManager.hasPlugin("io.github.takahirom.roborazzi") }
            .map { "${it.path}:verifyRoborazziDebug" },
    )
    // Token contract, validator and code generator tests (every tokens/*.tokens.json must be valid).
    dependsOn(gradle.includedBuild("build-logic").task(":test"))
}
