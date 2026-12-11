plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(17) }

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.serialization.json)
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
            include("foundation/src/**", "components/src/**", "catalog/src/**", "tokens/motion.json")
        },
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}
