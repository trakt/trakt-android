---
trigger: glob
globs: '**/*.kt'
description: 'Naming, file layout, type safety, async / coroutines, navigation, error handling, search-first reuse for new Kotlin code.'
applyTo: '**/*.kt'
---

# Implementation Guidelines

- Never use em-dashes. Use "-".

## Code Comments

- **Default to no comment.** Code must explain itself through names, types and structure. Add a
  comment only when it carries a non-obvious "why": a workaround, a platform or API quirk, a
  constraint that is not visible in the code.
- **Never comment "what" the code does.** If a comment restates the next line, delete it and
  improve the name instead.
- **Never mention other platforms or parity.** No "same as on web", "matches iOS", "mirrors
  trakt-web", "parity with ..." and similar. Android behaviour stands on its own; these notes are
  noise and go stale.
- No change-history or process notes: "previously ...", "changed from ...", "as requested",
  "per review", "new", "fixed". Git history and PRs already carry that.
- No commented-out code, no section dividers, no KDoc on private or self-explanatory members.
- When comments are justified: English, one or two lines, clear and grammatically correct. No
  slang, idioms or jokes.

## Before Writing Code

- **Search existing patterns first.** Codebase has feature folders, Koin modules, `TraktTheme` tokens — find working example before inventing.
- Check if new helper already exists in `common/.../helpers/`, `common/.../ui/`, or another feature.
- Prefer real files as examples over abstract descriptions.

## Track New Features

- **Every new user-facing feature ships with HAL usage tracking.** Add the event in the same PR as the feature, not as a follow-up.
- Track meaningful interactions (open, complete, key choices), not every tap.
- Follow `analytics.md`.

## When Establishing New Patterns

- Pattern diverges from conventions → note it so rules can update.
- Helper used in 2+ places → home in `common/.../helpers/` (logic) or `common/.../ui/` (Compose).
- Refactor shared logic → leave one-line note in PR body pointing at new home.

## Naming Conventions

- **PascalCase** — types, top-level Composables, file names matching primary type, **enum entries
  ** (`enum class Status { Active, Pending, Archived }` — not `ACTIVE`).
- **camelCase** — properties, functions, local variables, lambda parameters.
- **SCREAMING_SNAKE_CASE** — top-level / companion constants only (`const val MAX_RETRIES = 3`). Not
  for enum entries.
- **Acronyms** — follow Kotlin style guide: treat as words. `Url` / `Id` / `Json` for type names; `url`, `id`, `json` for properties. Not enforced by ktlint (`function-naming` is disabled in `.editorconfig`), so check it by hand.

### File Naming

| Kind                                     | Example file                            |
| ---------------------------------------- | --------------------------------------- |
| Top-level Composable screen              | `MovieSummaryScreen.kt`                 |
| Other Composable view                    | `MovieSummaryContent.kt` / `MovieCard.kt` |
| State data / sealed class for a screen   | `MovieSummaryState.kt`                  |
| ViewModel                                | `MovieSummaryViewModel.kt`              |
| Koin module                              | `MovieSummaryModule.kt` (in `di/`)      |
| Use-case                                 | `GetMovieSummaryUseCase.kt`             |
| Repository                               | `MovieRepository.kt`                    |
| DTO → domain mapping                     | `Movie.fromDto` companion in `Movie.kt` |
| Domain model                             | `Movie.kt`                              |

### Package Naming

- Lower-case, no underscores: `tv.trakt.trakt.core.search`, `tv.trakt.trakt.common.networking`. Match file path.

### Folder Layout per Feature

```
core/<feature>/
├── <Feature>Screen.kt
├── <Feature>State.kt
├── <Feature>ViewModel.kt
├── components/        # composables specific to this feature
├── data/              # local sources tied to feature models (shared ones live in common/.../data/)
├── domain/            # use cases, domain models (if needed)
└── di/<Feature>Module.kt
```

## Type Safety

- No `Any` types in new code unless interop demands. Use generics or sealed hierarchies.
- Prefer non-nullable. Use `T?` only when absence is semantically meaningful.
- Optional chaining: `?.`, `?:`, `let`, `also`, `apply`, `run`.
- No `lateinit var` when sensible default exists; use `var x: T = default` or pull state into constructor param.
- `Result<T>` (`kotlin.Result` or domain-specific sealed type) at cross-module boundaries when failure is part of contract.

## Async / Coroutines

- `suspend` for one-shot async work.
- `Flow` for cold streams; `StateFlow` for hot observable state with current value; `SharedFlow` for one-shot events with replay.
- Launch work inside `viewModelScope` (ViewModels) or `lifecycleScope` (composition holders) — never `GlobalScope`.
- Side effects in composables: `LaunchedEffect(key)` / `DisposableEffect(key)` — never start coroutine from `body { }` directly.
- Cancellation: respect it. Use `withTimeout`, `ensureActive`. Don't `try { … } catch (e: Exception) { … }` over whole body and swallow `CancellationException`.

## State Hoisting

- ViewModel owns state. Composables read via `collectAsStateWithLifecycle()`.
- `remember { mutableStateOf(...) }` OK for **transient UI** not surviving ViewModel rebuild (sheet visibility, scroll positions, focus). Config-change survivors belong in ViewModel.
- `rememberSaveable` for transient state surviving config change but not destruction (text field input, expanded card state).
- ViewModel-side rules (single untyped `state` declared last, indexed-cast `combine` + `stateIn`, no
  `mutableStateOf`, one-shot events): `viewmodel.md`.

## Navigation

- Compose Navigation 2.9+ with typed routes via `@Serializable` route classes.
- One `NavHost` in `app/` and one in `tv/`. Feature graphs exposed via `NavGraphBuilder.<feature>Graph(...)` extension functions in feature module.
- Pass typed args through serializable route, not global state.

```kotlin
@Serializable
data class MovieSummaryRoute(val id: Long)

navController.navigate(MovieSummaryRoute(id = 42))

composable<MovieSummaryRoute> { backStackEntry ->
    val args = backStackEntry.toRoute<MovieSummaryRoute>()
    MovieSummaryScreen(id = args.id)
}
```

## Error Handling

- Predictable failures bubble as `Result<T>` / typed sealed errors.
- UI surfaces errors via `UiState.Error(message)` with copy from localised `error_*` string.
- Unrecoverable invariants: `error(...)`, `check(...)`, `require(...)` with clear message. Never `throw RuntimeException("…")` for user-input validation.

## Search-First Reuse

Before authoring:

- New DTO mapping — add `companion object { fun fromDto }` to the domain model; search `fun fromDto` for an existing one first.
- New colour or spacing token — check `TraktTheme.colors` and `TraktTheme.spacing` first.
- New HTTP call — check if OpenAPI client exposes endpoint, or if `KtorClientFactory` wraps it.
- Current time, date conversion or date formatter — use `common/.../helpers/extensions/DateExtensions.kt`
  (see "Dates and time").

## Dates and time

Use the helpers in `common/.../helpers/extensions/DateExtensions.kt` whenever one fits. Add a
missing one there instead of calling `java.time` directly from feature code.

| Need                          | Use                                   | Not                          |
| ----------------------------- | ------------------------------------- | ---------------------------- |
| Current instant               | `nowUtcInstant()`                     | `Instant.now()`              |
| Current UTC date-time         | `nowUtc()`                            | `ZonedDateTime.now(UTC)`     |
| Current local date-time / day | `nowLocal()` / `nowLocalDay()`        | `ZonedDateTime.now()` / `LocalDate.now()` |
| UTC to device time zone       | `toLocal()`, `toLocalDay()`, `toLocalTime()` | `atZone(ZoneId.systemDefault())` |
| Parse API timestamps          | `String.toInstant()`, `String.toZonedDateTime()` | `Instant.parse(...)` |
| Display formats               | `mediumDateFormat()`, `longDateFormat()`, `timeFormat()` and the other `*Format()` helpers | `DateTimeFormatter.ofPattern(...)` |
| Relative labels               | `relativeDateString()`, `relativeDateTimeString()`, `relativePastDateString()` | hand-built "today" / "in 3 days" |
| Unknown Trakt dates           | `isTraktUnknown()`                    | comparing to a sentinel date |

Pass the current time into code that needs it (`now: Instant`) rather than reading the clock in
several places, so one operation uses one timestamp.
