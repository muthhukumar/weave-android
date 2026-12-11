/**
 * Publishes gradle/libs.versions.toml as com.muthukumar.weave:weave-catalog. Apps import it, so they build
 * with Weave's toolchain (AGP, Kotlin, Compose BOM, SDK levels) and pin Weave with one version.
 */
plugins {
    base
    `version-catalog`
    id("weave.publish")
}

val toml = rootProject.layout.projectDirectory.file("gradle/libs.versions.toml")

catalog {
    versionCatalog { from(files(toml)) }
}

/** The catalog's `weave` version must be the release being built, or apps would pin a different one. */
val catalogVersionCheck = tasks.register("weaveCatalogVersionCheck") {
    group = "verification"
    description = "Fails if libs.versions.toml's weave version differs from weave.version."
    val expected = (project.version as String).removeSuffix("-SNAPSHOT")
    val tomlFile = toml.asFile
    inputs.file(tomlFile)
    inputs.property("expected", expected)
    doLast {
        val actual = Regex("""(?m)^weave\s*=\s*"([^"]+)"""").find(tomlFile.readText())?.groupValues?.get(1)
        if (actual != expected) {
            throw GradleException(
                "gradle/libs.versions.toml has weave = \"$actual\", but weave.version is $expected.\n" +
                    "Fix: set weave = \"$expected\" in gradle/libs.versions.toml (they move together on every release).",
            )
        }
    }
}
tasks.named("check") { dependsOn(catalogVersionCheck) }
tasks.matching { it.name.startsWith("publish") }.configureEach { dependsOn(catalogVersionCheck) }
