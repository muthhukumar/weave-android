// Not published. Quill is here to keep the components honest: it differs from Northstar in everything a theme can
// change (serif type, tonal steps, its own button shape), so a component that only suits Northstar fails a test.
plugins {
    id("weave.theme")
}

android { namespace = "com.muthukumar.weave.theme.quill" }

dependencies {
    api(project(":foundation"))
}
