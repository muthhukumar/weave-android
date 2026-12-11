/** Copies tokens/motion.json into the app's assets so the Motion screen lists the live registry. */
abstract class CopyMotionRegistry : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE)
    abstract val registry: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        registry.get().asFile.copyTo(outputDir.get().file("motion.json").asFile, overwrite = true)
    }
}

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.muthukumar.weave.app")
}

android {
    namespace = "com.muthukumar.weave.catalog"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.muthukumar.weave.catalog"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    buildTypes {
        // Review motion and scrolling on this build: a debuggable Compose app is several times slower
        // and stutters on its own. Debug-signed because the catalog is never published.
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    } // the Motion screen reads assets/motion.json
}

val copyMotionRegistry = tasks.register<CopyMotionRegistry>("copyMotionRegistry") {
    registry.set(rootProject.layout.projectDirectory.file("tokens/motion.json"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(copyMotionRegistry, CopyMotionRegistry::outputDir)
    }
}

dependencies {
    lintChecks(project(":lint")) // the catalog is checked like any app that uses Weave
    implementation(project(":components"))
    implementation(project(":components-extended"))
    implementation(project(":components-data"))
    implementation(project(":themes:northstar"))
    implementation(project(":themes:tide"))
    implementation(project(":themes:quill"))
    // weave:catalog-themes (newTheme adds themes above this line)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric's Android 36 sandbox needs Java 21 for the smoke test; the build itself stays on 17.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}
