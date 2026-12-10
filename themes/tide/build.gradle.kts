plugins {
    id("weave.theme")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.tide" }

dependencies {
    api(project(":foundation"))
}
