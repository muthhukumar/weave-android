import java.util.Properties

plugins {
    `kotlin-dsl`
    `maven-publish`
}

// Published as com.muthukumar.weave:weave-gradle-plugin so apps can apply com.muthukumar.weave.app.
// An included build does not read the root gradle.properties, so read the Weave coordinates from it.
val weaveProperties = Properties().apply { file("../gradle.properties").inputStream().use { load(it) } }
group = weaveProperties.getProperty("weave.group")
version = providers.gradleProperty("weave.version").getOrElse(weaveProperties.getProperty("weave.version"))

kotlin { jvmToolchain(17) }

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.roborazzi.gradle.plugin)
    compileOnly(libs.kotlin.abi.tools.api)
    testImplementation(libs.junit)
}

gradlePlugin {
    plugins {
        register("weaveAndroidLibrary") {
            id = "weave.android.library"
            implementationClass = "WeaveAndroidLibraryPlugin"
        }
        register("weaveTheme") {
            id = "weave.theme"
            implementationClass = "WeaveThemePlugin"
        }
        register("weaveApp") {
            id = "com.muthukumar.weave.app"
            implementationClass = "WeaveAppPlugin"
        }
        register("weaveRoot") {
            id = "weave.root"
            implementationClass = "WeaveRootPlugin"
        }
        register("weavePublish") {
            id = "weave.publish"
            implementationClass = "WeavePublishPlugin"
        }
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        if (name == "pluginMaven") artifactId = "weave-gradle-plugin"
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/muthhukumar/weave-android")
            credentials {
                username = System.getenv("GITHUB_ACTOR") ?: providers.gradleProperty("gpr.user").orNull
                password = System.getenv("GITHUB_TOKEN") ?: providers.gradleProperty("gpr.key").orNull
            }
        }
    }
}
