plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(25) }

dependencies {
    implementation(libs.konsist)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

/** Regenerates docs/components.md, docs/components.json and docs/index.md from the components' sources. */
tasks.register<JavaExec>("weaveDocs") {
    group = "documentation"
    description = "Generates docs/components.md, docs/components.json and docs/index.md."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.muthukumar.weave.architecture.DocsGeneratorKt")
    workingDir = rootDir
    args(rootDir.absolutePath)
}

/**
 * Architecture tests read Weave's sources (not its classes), so the sources are declared as inputs:
 * any change to a component or the catalog re-runs them.
 */
tasks.test {
    val root = rootDir
    systemProperty("weave.root", root.absolutePath)
    inputs.files(
        fileTree(root) {
            include(
                "foundation/src/**", "components/src/**", "components-extended/src/**", "components-data/src/**",
                "templates/src/**", "catalog/src/**", "testing/src/**", "lint/src/**", "themes/northstar/src/**",
                "architecture/src/**", "docs/components.*", "docs/index.md",
            )
        },
    ).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("weaveArchitectureInputs")
}
