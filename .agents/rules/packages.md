---
trigger: glob
globs: '{**/build.gradle.kts,**/settings.gradle.kts,gradle/libs.versions.toml,buildSrc/**,build-logic/**}'
description: 'Module dependency direction, version catalogue, external deps justification, per-feature module opt-in, convention plugins, lint baseline.'
applyTo: '{**/build.gradle.kts,**/settings.gradle.kts,gradle/libs.versions.toml,buildSrc/**,build-logic/**}'
paths:
  - '**/build.gradle.kts'
  - '**/settings.gradle.kts'
  - 'gradle/libs.versions.toml'
  - 'buildSrc/**/*'
  - 'build-logic/**/*'
---

# Gradle Modules & Dependencies

## Module map

| Module       | Plugin                      | Role                                          |
| ------------ | --------------------------- | --------------------------------------------- |
| `:app`       | `com.android.application`   | Phone app entry point + most feature screens  |
| `:tv`        | `com.android.library`       | Android TV variant entry + TV screens         |
| `:common`    | `com.android.library`       | Domain models, networking, DI, theme tokens   |
| `:resources` | `com.android.library`       | Strings, drawables, locale variants           |
| `:buildSrc`  | `kotlin-dsl`                | Gradle plugins (e.g., `ValidateStringPlaceholdersTask`) |
| `lint/`      | `kotlin.jvm`, own build     | detekt rules and Konsist tests for project rules |

## Dependency direction (hard rule)

```
            app
           /   \
          ▼     ▼
         tv    common
          \   /   |
           ▼ ▼    ▼
        common  resources
           |
           ▼
        resources
```

- `app` depends on `common`, `tv`, `resources`.
- `tv` depends on `common`, `resources`.
- `common` depends on `resources`.
- `resources` depends on nothing.

**Never reverse the graph.** `common` = boundary — no `Activity`, `Application`, or `Composable` consumers; only domain, networking, DI, reusable UI tokens.

## Version catalogue

Single source of truth: `gradle/libs.versions.toml`. Rules:

- **Add new deps to catalogue first.** No literal coordinates in `build.gradle.kts` (`implementation("com.example:foo:1.0")`).
- Reference via alias: `implementation(libs.compose.material3)`, `implementation(libs.coil.compose)`.
- Group related deps in bundles (`libs.bundles.androidx.media3`).
- Plugin aliases via catalogue too: `alias(libs.plugins.kotlin.serialization)`.

## Adding new external dependency

PR description must include:

1. **Why** — need it serves that existing dep or stdlib doesn't cover.
2. **Maintenance posture** — last release, contributor count, license.
3. **Footprint** — APK size impact (run `:app:reportDependencyGraphChange` or eyeball AAR size), transitive deps, R8 friendliness.
4. **Exit plan** — how to remove if unmaintained.

Defaults to **rejected** until justified. AndroidX, Jetpack, Compose ecosystem libs and
well-established projects (Coil, Ktor, OkHttp, Coroutines) clear bar trivially; for those, one
PR-body line with coordinates and reason is enough (see "PR bodies" in `commits.md`).

## Compose / Kotlin / Compiler alignment

- Compose BOM = single version source for Compose deps. Don't pin individual `androidx.compose.*` versions.
- Kotlin and Compose Compiler must stay in sync via `org.jetbrains.kotlin.plugin.compose` plugin (already in catalogue). Don't override.
- `kotlinx-serialization`, `kotlinx-datetime`, `kotlinx-coroutines` — pin via catalogue, use coroutine BOMs where they exist.

## Per-feature modules (future)

Codebase intentionally flat today (5 modules). Per-feature Gradle modules (e.g., `:feature:home`, `:feature:notes`) **may** be introduced once feature is genuinely self-contained, mirroring patterns from Now in Android (`:feature:foo`) or Tivi (`:ui:foo` + `:data:foo`).

Skeleton (if/when):

```
:feature:notes
├── build.gradle.kts                 # com.android.library + kotlin.compose
└── src/main/java/tv/trakt/trakt/feature/notes/
    ├── NotesScreen.kt
    ├── NotesViewModel.kt
    ├── NotesState.kt
    ├── data/                        # repository, remote source, cache
    └── di/NotesModule.kt
```

Rules if/when adopted:

- Feature modules depend on `:common` and `:resources` only.
- **Feature → feature forbidden.** Cross-feature deps go through `:common` or shared `:core:<name>` module.
- `internal` by default. Expose umbrella screen composable + Koin module + navigation graph extension as `public`.

Not mandatory yet. First feature to graduate establishes template.

## Convention plugins

`buildSrc/` hosts `ValidateStringPlaceholdersTask`. As build logic grows, migrate to Gradle composite build under `build-logic/convention/` with these plugin aliases:

- `trakt.android.application` — applies `com.android.application` + shared `compileSdk`, `defaultConfig`, `compileOptions`, `signingConfigs` boilerplate.
- `trakt.android.library` — `com.android.library` equivalent.
- `trakt.android.library.compose` — extends `trakt.android.library` with `org.jetbrains.kotlin.plugin.compose`, `composeOptions`, stability-config wiring.
- `trakt.android.feature` — extends `trakt.android.library.compose` with typical feature module deps (`:common`, `:resources`, Koin, Navigation Compose).
- `trakt.android.lint` — Android Lint config (`xmlReport`, `sarifReport`, `checkDependencies = true`, baseline file path).
- `trakt.jvm.library` — pure JVM module (`org.jetbrains.kotlin.jvm`).

After migration, each module's `build.gradle.kts` = ~10 lines of convention plugins + `dependencies { … }` block — no copy-pasted SDK/Compose/Kotlin config blocks. See [android/nowinandroid `build-logic/convention/`](https://github.com/android/nowinandroid/tree/main/build-logic/convention) for canonical layout.

Element X Android's [`plugins/`](https://github.com/element-hq/element-x-android/tree/develop/plugins) shows alternative: small plugins delegating to `extension/` folder of helpers (`androidConfig`, `composeConfig`, `setupKover`). Either fine; pick one, stay consistent.

## Project rule checks (`lint/`)

`lint/` is a standalone Gradle build with its own `settings.gradle.kts`. It stays out of the app
build so it runs in seconds, without secrets or Android configuration. It shares
`gradle/libs.versions.toml`.

```bash
./gradlew -p lint check            # detekt + rule tests + architecture tests
./gradlew -p lint detekt           # detekt only
./gradlew -p lint detektBaseline   # rewrite the baseline, see below
```

| Path                       | Role                                                                 |
| -------------------------- | -------------------------------------------------------------------- |
| `lint/detekt.yml`          | detekt config. Only rules that enforce `.agents/rules/` are active.  |
| `lint/rules/`              | Custom detekt rules (the `trakt` rule set) and their tests.          |
| `lint/architecture/`       | Konsist tests: file locations, naming, bindings, module boundaries.  |
| `lint/detekt-baseline.xml` | Findings that existed when a rule was added.                         |

- detekt runs through its CLI in light mode: syntax only, no type resolution. Rules that need
  types are not available.
- **The baseline never grows from a PR.** Fix a new finding, or suppress it on the declaration
  with `@Suppress("RuleName")` when the rule allows an exception. Run `detektBaseline` only to
  shrink the baseline after fixing findings, or when a new rule lands.
- Konsist tests have no baseline. They cover rules with zero violations.
- A new rule in `.agents/rules/` that a machine can check ships with its check: a detekt rule when
  existing code needs a baseline, a Konsist test otherwise.
- Rule files mark an enforced rule with `(lint: RuleName)`. Keep the rule to one line there: the
  lint message carries the detail. `lint/detekt.yml` lists every active rule.
- Android Studio does not index `lint/` from the root project. Open the folder as its own project
  to edit rules.
- CI: `.github/workflows/lint.yml` runs `./gradlew -p lint check` and the build file check on every
  pull request and on `main`. `pull_request_conventions.yml` checks the pull request title, body
  and branch name, and the session `KEY_VERSION` bump. The scripts live in `.github/scripts/`.

## Lint

Android Lint is not set up yet: no `lint-baseline.xml`, no `lint.xml`, no lint step in CI. ktlint
(see "Formatting pipeline") and the `lint/` build are the automated checks today.

Target per-module setup, once Android Lint is adopted:

- Every Android module owns `lint-baseline.xml` (committed). Baseline lets existing warnings not block new work. **Baseline never grows from PR** - new violations on changed lines must be fixed, not baselined.
- `lint.xml` overlay exists only when module needs rules differing from project defaults.
- `trakt.android.lint` convention plugin sets:
  - `xmlReport = true`
  - `sarifReport = true`
  - `checkDependencies = true`
- CI uploads SARIF output to GitHub Code Scanning - violations appear inline on PR diffs.

## Formatting pipeline

Today: the standalone `ktlint` CLI, run from the repo root (`ktlint` to check, `ktlint -F` to fix).
CI runs the pinned 1.7.1 binary in the `verify-lint` job of `.github/workflows/master.yml`, and
`.githooks/pre-push` mirrors it locally. No ktlint Gradle plugin is wired: `./gradlew ktlintFormat` /
`ktlintCheck` do not exist.

Aspirational: move to **Spotless** — formatting, ktlint, license headers, import ordering in one
pass (both NIA and Tivi do this). Until migrated, honour `.editorconfig` rules and run ktlint before
pushing.

## OpenAPI generator

Lives at root `build.gradle.kts`. Three rules:

- **Spec = source of truth** — edit `openapi/openapi.json`, not generated Kotlin.
- **Re-run after editing spec**: `./gradlew openApiGenerate`.
- **Commit generated diff.** Don't expect downstream contributors to regenerate locally.

## Plugin / version pins of note

- `kotlin.code.style=official` set in `gradle.properties`.
- `android.useAndroidX=true`, `android.nonTransitiveRClass=true`.
- `org.gradle.jvmargs=-Xmx6g -XX:MaxMetaspaceSize=1g -XX:+UseParallelGC -Dfile.encoding=UTF-8`, `kotlin.daemon.jvmargs=-Xmx3g`.
- KSP over KAPT — new annotation-processed code use KSP.

## Quick checklist

- [ ] New dep added to `gradle/libs.versions.toml` first
- [ ] Module dependency direction respected
- [ ] No literal coordinates in `build.gradle.kts`
- [ ] PR body justifies new external deps
- [ ] OpenAPI spec edit re-runs generator and commits diff
- [ ] No `Activity` / `Context` references in `:common`
