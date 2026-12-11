plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(libs.konsist)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

/** Regenerates docs/components.md and docs/components.json from the components' sources. */
tasks.register<JavaExec>("weaveDocs") {
    group = "documentation"
    description = "Generates docs/components.md and docs/components.json."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.muthukumar.weave.architecture.DocsGeneratorKt")
    workingDir = rootDir
    args(rootDir.absolutePath)
}

/**
 * Architecture tests read Weave's sources (not its classes), so the sources are declared as inputs:
 * any change to a component, the catalog or the motion registry re-runs them.
 */
tasks.test {
    val root = rootDir
    systemProperty("weave.root", root.absolutePath)
    inputs.files(
        fileTree(root) {
            include("foundation/src/**", "components/src/**", "components-extended/src/**", "components-data/src/**", "catalog/src/**", "tokens/motion.json", "docs/components.*")
        },
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}
