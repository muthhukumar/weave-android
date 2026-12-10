# Weave — Progress

Updated 2026-12-10.

## Done
- SPEC.md and PLAN.md approved (incl. motion scope, added 2026-12-10).
- Phase 0: repo, Gradle 9.9.3, toolchain catalog, build-logic (`weave.android.library`,
  `weave.publish`), modules foundation/components/lint/testing/themes(northstar,tide,parcel)/catalog,
  lint jar packaged into components via lintPublish, `weaveCheck` passing locally, CI workflow written.

## Not done in Phase 0
- GitHub repo: muthhukumar/weave-android (private). `weave` is an unrelated RN project — never push there.

## Next
- Phase 1: token schema, codegen + validator, foundation types incl. motion vocabulary and
  tokens/motion.json, the three themes.

## Notes
- Built-in Kotlin (AGP 9): library modules do not apply org.jetbrains.kotlin.android.
- `lintPublish(project(":lint")) { isTransitive = false }` — otherwise kotlin-stdlib is published as a
  second jar and the build fails.
