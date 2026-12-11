plugins {
    id("weave.theme")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.quill" }

dependencies {
    api(project(":foundation"))
}
