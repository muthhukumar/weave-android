import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    id("com.muthukumar.weave.app")
}

// The catalog's own key, from the git-ignored keystore.properties. Without it (another checkout, a worktree) a
// release build is debug-signed: good for a look on the emulator, but Parcel can't update the phone with it.
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }

android {
    namespace = "com.muthukumar.weave.catalog"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.muthukumar.weave.catalog"
        minSdk = 26
        targetSdk = 37
        // catalog-apk.yml passes both; a local build is always older than one from there.
        versionCode = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("VERSION_NAME")?.takeIf { it.isNotBlank() } ?: property("weave.version") as String
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    if (keystoreFile.exists()) {
        signingConfigs.create("release") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        // Review motion and scrolling on this build: a debuggable Compose app is several times slower
        // and stutters on its own.
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName(if (keystoreFile.exists()) "release" else "debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    lintChecks(project(":lint")) // the catalog is checked like any app that uses Weave
    implementation(project(":components"))
    implementation(project(":components-extended"))
    implementation(project(":components-data"))
    implementation(project(":templates"))
    implementation(project(":themes:northstar"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric's Android 36 sandbox needs Java 21 for the smoke test; the build itself stays on 17.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    // DocSamplesTest reads the guide pages, generated docs and component sources from the repo root, and its own
    // source text. Declare them so a docs or component change runs the catalog tests.
    val repo = rootProject.layout.projectDirectory
    inputs.files(
        rootProject.fileTree(repo.dir("docs")) { include("**/*.md", "**/*.json") },
        rootProject.fileTree(repo.dir("foundation/src/main/kotlin")) { include("**/*.kt") },
        rootProject.fileTree(repo.dir("components/src/main/kotlin")) { include("**/*.kt") },
        rootProject.fileTree(repo.dir("components-extended/src/main/kotlin")) { include("**/*.kt") },
        rootProject.fileTree(repo.dir("components-data/src/main/kotlin")) { include("**/*.kt") },
        rootProject.fileTree(repo.dir("templates/src/main/kotlin")) { include("**/*.kt") },
        repo.file("catalog/src/test/kotlin/com/muthukumar/weave/catalog/docs/DocSamplesTest.kt"),
    ).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("weaveCatalogTestInputs")
}
