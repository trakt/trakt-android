---
trigger: glob
globs: '**'
description: 'Tech stack, module layout, dependency graph, tooling. Apply to all files.'
applyTo: '**'
---

# Project Guidelines

## Tech Stack

Trakt Android codebase. Phone + Android TV, Compose-first, Kotlin 2.x, Gradle KTS with version catalogue, OpenAPI-generated client.

- **Versions**: `gradle/libs.versions.toml` is the source of truth for Kotlin, AGP, SDK levels, the Compose BOM and every library. This file names major lines only, so read the catalogue for an exact version.
- **Language**: Kotlin 2. `kotlin.code.style=official` set in `gradle.properties`.
- **JVM target**: 11 (`jvmToolchain(11)`).
- **UI**: Jetpack Compose for **everything**. Material 3 + adaptive window size classes. No XML layouts, no Fragments, no `AppCompatActivity` views.
- **Async**: Coroutines + Flow. No RxJava, no `LiveData` in new code.
- **DI**: Koin 4 (module DSL). No Hilt, no Dagger — codebase intentionally standardised on Koin.
- **Networking**: Ktor 3 client with OkHttp engine. API surface generated from `openapi/openapi.json` via `openapi-generator` Gradle plugin. Generated sources land in `build/generate-resources/`.
- **Persistence**: DataStore (Preferences) + entity caches. No SharedPreferences in new code, no Realm, no SQLDelight.
- **Images**: Coil 3 (`io.coil-kt.coil3`) with Ktor 3 engine adapter and SVG decoder.
- **Serialization**: kotlinx.serialization for protobuf and typed navigation routes; Moshi for OpenAPI-generated DTOs.
- **Firebase**: Crashlytics, Analytics, Remote Config (feature flags).
- **Analytics**: Firebase Analytics and HAL (`hal.trakt.tv/e`, first-party, no user or device id) run in parallel. HAL events queue in memory and a WorkManager worker delivers them. See `analytics.md`.
- **Media**: Media3 (ExoPlayer) for video; `youtube-player` (thirdspark) for embedded trailers.
- **Logging**: Timber.

## Project Structure

```
trakt-android/
├── app/                 # com.android.application — phone entry point
│   └── src/main/java/tv/trakt/trakt/
│       ├── core/<feature>/  # feature folders: home, calendar, search, …
│       ├── ui/              # theme, components, snackbar, extensions
│       └── helpers/
├── tv/                  # com.android.library — Android TV variant
│   └── src/main/java/tv/trakt/trakt/app/
│       ├── core/<feature>/  # TV-specific feature flows
│       └── ui/theme/
├── common/              # com.android.library — domain, networking, DI
│   └── src/main/java/tv/trakt/trakt/common/
│       ├── auth/            # token storage, session
│       ├── core/<feature>/  # shared feature logic (sync, translations, tutorials)
│       ├── data/            # remote/ and local/ sources, hand-written dto/ and request/ types
│       ├── model/           # domain models
│       ├── networking/      # Ktor client factory, interceptors
│       ├── analytics/       # Analytics interface, backends, experiments (see analytics.md)
│       ├── firebase/        # Remote Config, in-app review
│       ├── helpers/
│       └── ui/              # cross-platform Compose primitives
├── resources/           # com.android.library — strings, drawables, i18n
├── buildSrc/            # ValidateStringPlaceholdersTask + future plugins
├── lint/                # standalone Gradle build: detekt rules + Konsist tests
├── external/            # third-party drop-in source
├── openapi/             # openapi.json spec + generator config
├── gradle/libs.versions.toml
└── fastlane/
```

## Module Dependency Direction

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

- **`app` depends on**: `common`, `tv`, `resources`.
- **`tv` depends on**: `common`, `resources`.
- **`common` depends on**: `resources`.
- **`resources` depends on**: nothing.

Hard rule: **never reverse graph.** `common` cannot import from `app` or `tv`. `resources` cannot import from anything.

## Architecture Patterns

### Compose-first
Every screen = `@Composable` suffixed `Screen`. State hoisted out of view; `ViewModel` owns it, exposes `StateFlow`.

### MVVM + UDF
ViewModels expose `StateFlow<UiState>`. Composables call `viewModel.state.collectAsStateWithLifecycle()`, pass user events back as lambdas. Side effects in `LaunchedEffect`.

### Feature folders
Group by feature (`core/home`, `core/calendar`, `core/search`, `core/profile`, `core/billing`). Each feature carries `Screen.kt`, `State.kt`, `ViewModel.kt`, `di/<Feature>Module.kt` Koin module.

### Custom theme tokens

All visual tokens in `common/.../ui/theme/`: `TraktTheme.colors`, `TraktTheme.typography`,
`TraktTheme.spacing`, `TraktTheme.size`. Exposed via `CompositionLocal`. Semantic/theme-aware
colours go through `TraktTheme.colors`; raw `Color(…)` allowed only for brand, decorative, preview,
or computed values (see `theming.md`). No magic-number paddings in feature code.

### OpenAPI-driven data layer
API DTOs generated from `openapi/openapi.json`. **Not** hand-edited. Domain models in `common/.../model/` translate generated DTOs via `companion object { fun fromDto(...) }`. No separate mapper files.

## Commit Standards

Conventional Commits with android-scoped enum. See `commits.md` for full allowed scope list.

```
feat(app): add notes drawer to summary
fix(tv): TV get-upcoming case fix
refactor(common): derive isLatestAired from remaining episode count
chore(i18n): translations updates from CrowdIn
```

## Styling & Theming

- All visual values via `TraktTheme.*` tokens.
- Material 3 base with `TraktTheme` overlays for colours and typography.
- Light/dark palette chosen in `MainActivity`.
- Images via Coil 3 + Trakt placeholders; do not introduce Glide / Fresco.

## Logging

- **Timber for all logging**, never `android.util.Log` (lint: `ForbiddenImport`).
- **Lazy formatting**: `Timber.d("user=%s", user.id)`. No string templates or concatenation in the message (lint: `TimberStringTemplate`).
- **Tag implicitly** via calling class. `Timber.tag("X")` only inside helpers that lose class context (lint: `ForbiddenCall`).
- **Never log secrets, tokens, OAuth codes, refresh tokens, or request/response bodies** that may include any. Trakt IDs (movie IDs, show IDs, slugs, list IDs) safe to log. User emails / display names **not** — PII.
- `Timber.plant()` only in debug builds; release builds plant Crashlytics tree forwarding `WARN`+ to Firebase Crashlytics. Wired in `TraktApplication.setupTimber()`.

## Tooling

- **Build**: `./gradlew :app:assembleDebug`, `./gradlew :tv:assembleDebug`.
- **Format**: `ktlint -F` from the repo root (standalone CLI, honours `.editorconfig`). No ktlint Gradle plugin is wired: `./gradlew ktlintFormat` / `ktlintCheck` do not exist.
- **Lint**: `ktlint` from the repo root. CI runs a pinned binary in the `verify-lint` job of `.github/workflows/lint.yml`, on every pull request and on `main`; `.githooks/pre-push` mirrors it locally.
- **Project lint checks**: `./gradlew -p lint check` runs detekt and the Konsist architecture tests. CI runs it in `.github/workflows/lint.yml`. See "Verification" below and "Project lint checks" in `packages.md`. Every rule, its settings and the baseline live in `lint/`: to add, change or switch off a check, read "Changing a check" in `packages.md` and edit there.
- **OpenAPI regeneration**: `./gradlew openApiGenerate` rebuilds client from `openapi/openapi.json` — committed generated sources stay in step.
- **i18n sync**: Crowdin → `resources/src/main/res/values-*/strings.xml` via `.github/workflows/i18n_sync.yml`.
- **Releases**: Fastlane (`fastlane/`) — 6 lanes covering Firebase distribution + Play Store internal/production tracks.
- **GitHub / remote git**: always go through `gh`. Use `gh` for PRs, issues, releases and API calls. For remote git operations (`fetch`, `pull`, `push`, tags) authenticate via `gh` credentials over HTTPS instead of SSH: `git -c credential.helper='!gh auth git-credential' push https://github.com/trakt/trakt-android.git <ref>`.

## Verification

Run all three after changing Kotlin or Gradle files, before calling work done, committing or
opening a PR. Report each result.

1. `ktlint` from the repo root. Fix with `ktlint -F`.
2. `./gradlew -p lint check`: the project lint checks. Runs in seconds.
3. `./gradlew :app:compileInternalDebugKotlin`: compiles `app`, `tv` and `common`.

When a project lint check fails:

- **Fix the code.** The message names the rule and usually the replacement. Rules marked
  `(lint: RuleName)` in these files are enforced. `lint/detekt.yml` lists the detekt rules and
  `lint/architecture/` holds the Konsist tests.
- **Never hide a finding in the baseline.** Do not run `detektBaseline` or edit
  `lint/detekt-baseline.xml` to make a failure pass. The baseline only shrinks.
- **`@Suppress("RuleName")`** goes on the declaration, only for a real exception, with a one-line
  comment that gives the reason.
- **A baselined line reports again once it is edited or moved.** Fix that finding in the same
  change.
