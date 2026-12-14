pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    // Lets Gradle download the JDK 21 that Robolectric needs for tests (Android SDK 36 sandbox),
    // without changing the machine's default Java.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "weave"

include(":foundation")
include(":components")
include(":components-extended")
include(":components-data")
include(":templates")
include(":lint")
include(":testing")
include(":themes:northstar")
include(":themes:tide")
include(":themes:quill")
// weave:themes (newTheme adds themes above this line)
include(":catalog")
include(":architecture")
include(":version-catalog")
