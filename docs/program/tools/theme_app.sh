#!/bin/bash
# Proves that an app outside Weave can have a theme of its own: publishes Weave to a temporary folder, makes a small
# app, gives it a theme with `newTheme` (and Quill from the v0.2.0 tag, by the steps of docs/migration-0.2.md), and builds it.
# Run it before a release: docs/program/tools/theme_app.sh   (prefix with buildq when agents share the Mac)
set -euo pipefail
weave="$(builtin cd "$(dirname "$0")/../../.." && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
repo="$work/repo"; app="$work/app"
version="$(sed -n 's/^weave.version=//p' "$weave/gradle.properties")"
sdk="${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' "$weave/local.properties" 2>/dev/null || true)}"

builtin cd "$weave"
./gradlew publishToMavenLocal -Dmaven.repo.local="$repo" --console=plain -q
./gradlew -p build-logic publishToMavenLocal -Dmaven.repo.local="$repo" --console=plain -q
published="$(/bin/ls "$repo/com/muthukumar/weave" | grep '^weave-theme-' | tr '\n' ' ')"
[ "$published" = "weave-theme-northstar " ] || { echo "Weave must publish Northstar only, but publishes: $published"; exit 1; }

mkdir -p "$app/app/src/main/kotlin/demo"
cat > "$app/settings.gradle.kts" <<S
pluginManagement { repositories { maven("file://$repo"); google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories { maven("file://$repo"); google(); mavenCentral() }
    versionCatalogs { create("libs") { from("com.muthukumar.weave:weave-catalog:$version") } }
}
rootProject.name = "Demo"
include(":app")
S
cat > "$app/build.gradle.kts" <<'S'
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
S
cat > "$app/app/build.gradle.kts" <<'S'
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.weave.app)
}
android {
    namespace = "demo"
    compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = libs.versions.compileSdkMinor.get().toInt() } }
    defaultConfig { applicationId = "demo.app"; minSdk = libs.versions.minSdk.get().toInt() }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
dependencies {
    implementation(libs.weave.components)
    implementation(project(":themes:atlas"))
    implementation(project(":themes:quill"))
}
S
echo '<manifest><application /></manifest>' > "$app/app/src/main/AndroidManifest.xml"
cat > "$app/app/src/main/kotlin/demo/Demo.kt" <<'S'
package demo

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.theme.atlas.AtlasMode
import com.muthukumar.weave.theme.atlas.AtlasTheme
import com.muthukumar.weave.theme.quill.QuillMode
import com.muthukumar.weave.theme.quill.QuillTheme

@Composable
fun Demo() {
    AtlasTheme(mode = AtlasMode.System) { WeaveText("Atlas") }
    QuillTheme(mode = QuillMode.Light) { WeaveText("Quill") }
}
S
printf 'android.useAndroidX=true\norg.gradle.jvmargs=-Xmx2g\n' > "$app/gradle.properties"
echo "sdk.dir=$sdk" > "$app/local.properties"

./gradlew newTheme --name=atlas --app="$app" --console=plain -q
./gradlew newTheme --name=quill --app="$app" --console=plain -q
# Quill left Weave after 0.2.0; copy it from the last tag that carries it, as docs/migration-0.2.md says.
git archive v0.2.0 tokens/quill.tokens.json themes/quill/src/main/ | tar -x -C "$app"
# `check` too: Weave's own rules (a dump of the public API) must not land on an app's theme.
./gradlew -p "$app" :app:assembleDebug :themes:atlas:check :themes:quill:check --console=plain -q
echo "An app outside Weave built with a theme of its own."
