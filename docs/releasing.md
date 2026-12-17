# Releasing Weave

For whoever maintains Weave; an app doesn't need this page.

1. Review motion on the catalog's Motion screen in light and dark modes, on a release build (`installRelease`).
2. Set `weave.version` in `gradle.properties` and `weave` in `gradle/libs.versions.toml` to the release
   (`weaveCatalogVersionCheck` fails if they differ), then `./gradlew weaveCheck`.
3. Run `docs/program/tools/theme_app.sh`: it builds a small app outside Weave with a theme of its own.
4. Tag `v<version>` and push the tag. CI runs `weaveCheck`, publishes the libraries and `weave-catalog`,
   then the app plugin.

The catalog app is released separately, with a tag `catalog-v<version>` (see `AGENTS.md`).
