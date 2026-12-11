plugins {
    `kotlin-dsl`
}

kotlin { jvmToolchain(17) }

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
    compileOnly(libs.roborazzi.gradle.plugin)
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
        register("weavePublish") {
            id = "weave.publish"
            implementationClass = "WeavePublishPlugin"
        }
    }
}
