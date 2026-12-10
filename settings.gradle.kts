pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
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
include(":lint")
include(":testing")
include(":themes:northstar")
include(":themes:tide")
include(":themes:parcel")
include(":catalog")
