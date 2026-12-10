---
trigger: glob
globs: '**/*.kt'
description: 'MVVM + UDF, Compose-only UI, ViewModel + StateFlow, Compose Navigation typed routes, repositories. Background sync, adaptive layouts.'
applyTo: '**/*.kt'
paths:
  - '**/*.kt'
---

# Architecture

> **TL;DR**: MVVM + Unidirectional Data Flow. Compose-only UI. ViewModels
> expose `StateFlow<UiState>`. Repositories expose `Flow<…>` for reads
> and `suspend` for writes. DI via Koin. Navigation via Compose
> Navigation 2.9+ with `@Serializable` typed routes. Inspired by Now in
> Android (Google) and Tivi (Chris Banes); selectively borrows.

## Invariants

Hold across every layer. Lifted from Now in Android's `ArchitectureLearningJourney.md`:

- **Higher layers react to lower layers.** UI reacts to domain reacts to data. Never reverse.
- **Events flow down, data flows up.** User intents propagate down as function calls / event sinks; state propagates up as `Flow`s and `StateFlow`s.
- **Local storage is single source of truth.** Repositories write remote responses to local storage **before** emitting to callers; callers always observe local stream. Remote-only emission paths break offline-first.
- **Repositories own domain models.** Mappers translate at network boundary; no DTO leaks past repository, no domain model leaks across feature boundaries — features depend on `:common` models, not each other.

## Layers

```
┌──────────────────────────────────────────┐
│ UI                                       │  Compose Screens + ViewModels
│   - @Composable Screens                  │  StateFlow<UiState>
│   - ViewModels                           │
├──────────────────────────────────────────┤
│ Domain (optional, thin)                  │  UseCases that combine Flows
│   - UseCase classes                      │
├──────────────────────────────────────────┤
│ Data                                     │  Repositories, local stores
│   - Repository                           │  Flow<T> reads, suspend writes
│   - Local (<Feature>LocalSource)         │
│   - Remote (<Feature>RemoteSource)       │
└──────────────────────────────────────────┘
```

- ViewModels and workers reach remote sources through a `UseCase`, for consistency. A `UseCase` that only forwards a single call is fine: keep it, do not inline or delete it.
- Repositories own **offline-first** behaviour: read local first, refresh remote in background, emit updates through same Flow.

## Composables

Composables are pure functions of parameters. State flows in through parameter list; events flow out through lambdas.

```kotlin
@Composable
fun MovieSummaryScreen(
    id: Long,
    viewModel: MovieSummaryViewModel = koinViewModel { parametersOf(id) },
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MovieSummaryContent(
        state = state,
        onRetry = viewModel::reload,
        onBack = onBack,
    )
}

@Composable
private fun MovieSummaryContent(
    state: MovieSummaryUiState,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    when (state) {
        MovieSummaryUiState.Loading       -> LoadingPlaceholder()
        is MovieSummaryUiState.Loaded     -> MovieSummaryBody(state.movie, onBack)
        is MovieSummaryUiState.Error      -> ErrorState(error = state.error, onRetry = onRetry)
    }
}
```

- **Split `<Feature>Screen` (stateful) from `<Feature>Content` (stateless).** `Content` takes state
  and event lambdas only — easy to preview.
- **No `@Preview` on stateful screen.** Preview `Content` variant.
- **Keep previews in step with the composable.** When modifying a composable, update its existing
  `@Preview` (or add one if missing) so it exercises the new parameters, states and visual variants
  introduced by the change. A new enum case, chip variant or conditional branch gets preview
  coverage. Skip only for stateful screens and composables that cannot render without runtime
  collaborators.
- **Preview annotations and theme wrappers**: see `theming.md` "Previews (phone)". Default to
  `@PreviewTraktLightDark` + `TraktThemePreview { }`.
- **`when` over sealed `UiState` is exhaustive.** Add case to sealed type instead of `else ->` branch.

## ViewModels

ViewModels expose a single `state` — declared last, untyped, built by the indexed-cast
`combine(…)` + `stateIn(viewModelScope, WhileSubscribed(5_000), initialState)` pattern. One-shot
events flow through `SharedFlow(replay = 0)`.

**Full ViewModel rules live in `viewmodel.md`** — declaration shape, state ownership, boundaries,
events, concurrency, DI, size limits. Read it before writing or editing a ViewModel.

## Domain Layer (Optional)

Use-cases live in `core/<feature>/domain/`. A use-case typically does one of:

- Combine 2+ repositories.
- Encapsulate non-trivial business logic (rate-limit-aware refreshes, complex ranking).
- Share logic between multiple ViewModels.
- Forward a single remote source call, so ViewModels and workers go through the same layer everywhere.

Keep pass-through use-cases: do not inline them into the caller or delete them. Remove a use-case
only when nothing references it.

## Data Layer

- **Repository** is public boundary. Located in `core/<feature>/data/` or `common/.../core/<feature>/`.
- **Reads return `Flow<T>`.** Local + remote sources flow through repository unified by `data` layer; ViewModel sees only unified stream.
- **Writes are `suspend fun` returning `Result<…>`** (or domain-specific sealed result type).
- **Mapping** lives on the domain model as `companion object { fun fromDto(...) }`. No separate mapper files. Pure, no I/O. See `networking.md`.
- **Remote sources** are shared public classes in one flat package, `common/.../data/remote/<Feature>RemoteSource.kt`, no interface, all bound in `remoteSourcesModule` (`data/remote/di/RemoteSourcesModule.kt`). Phone and TV inject the same class. See "Remote sources" in `networking.md` (lint: Konsist `DataLayerTest`).
- **Local sources** follow the same shape: one public `<Feature>LocalSource` class, no interface, in `common/.../data/local/`, all bound in `localSourcesModule` (`data/local/di/LocalSourcesModule.kt`). See "Local sources" in `persistence.md` (lint: Konsist `DataLayerTest`).

## Cross-screen refresh signals

When a user action changes data that other screens show, publish it on `DataChanges`
(`common/.../core/sync/changes/`). Do not add per-feature `*Updates` interfaces or `Source` enums.

```kotlin
import tv.trakt.trakt.common.core.sync.changes.DataChange.Kind

private val origin = ChangeOrigin.unique()

// producer: say what changed, after the write (and any local cache refresh) finished
dataChanges.notify(Kind.History, Kind.Watchlist, origin = origin)

// consumer: subscribe to kinds, skip own changes
dataChanges.observe(Kind.History, Kind.CheckIn, exclude = origin)
    .debounce(200.milliseconds)
    .onEach { loadData(ignoreErrors = true) }
    .launchIn(viewModelScope)
```

- Pick kinds by **what changed**, never by which screen should react.
- Notify only from user actions or workers, never from a load path that observers trigger (loops).
  One exception: `LoadUserProgressUseCase` notifies `Progress` after a remote load. Code that
  reacts to `Progress` must reload from local storage or pass `notifyUpdate = false`.
- `exclude = origin` only when the screen already updated itself; otherwise let it reload.
- `targetId` carries an entity id (comment id, list id); filter on it when a screen shows one entity.
- Workers receive the origin through input data (`origin.key`). Shared fixed origins live on
  `ChangeOrigin`'s companion (`RatePrompt`, `TodayStories`).
- Loads triggered by a change must cancel and restart the in-flight load, not skip it.

## Navigation

Single-activity, single `NavHost` in `app/`, mirror in `tv/`. Typed routes via `@Serializable` data classes (Compose Navigation 2.9+):

```kotlin
@Serializable
data object HomeRoute

@Serializable
data class MovieSummaryRoute(val id: Long)

NavHost(navController, startDestination = HomeRoute) {
    composable<HomeRoute> { HomeScreen(...) }
    composable<MovieSummaryRoute> { backStackEntry ->
        val route: MovieSummaryRoute = backStackEntry.toRoute()
        MovieSummaryScreen(id = route.id)
    }
}
```

- **No string routes.** Typed routes only for new screens (lint: Konsist `PlatformBoundariesTest`).
- **Annotate every enum used as a route argument with `@Keep`**, directly on the enum class,
  nested enums included (lint: Konsist `ConventionsTest`). Navigation resolves enum args by class
  name, so R8 strips an unkept enum and only release builds crash on `NavHost` setup. Do not rely
  on package-wide `-keep` rules: they break when the enum moves package.
- **No global navigator singleton.** Pass `navController` callbacks down as lambdas (`onMovieClick: (Long) -> Unit`) so feature composables stay framework-agnostic.
- **Feature-local `NavGraphBuilder` extensions** expose feature destinations:

```kotlin
fun NavGraphBuilder.movieFeature(onBack: () -> Unit) {
    composable<MovieSummaryRoute> { … }
    composable<MovieCastRoute> { … }
}
```

## Dependency Injection (Koin)

- Constructor injection at every layer.
- One Koin module per feature, named `<Feature>Module.kt`, located in `core/<feature>/di/`.
- Wire all feature modules in `TraktApplication.setupKoin()`.

```kotlin
internal val movieModule = module {
    singleOf(::MovieRepositoryImpl) bind MovieRepository::class
    factoryOf(::GetMovieSummaryUseCase)
    // parametrised ViewModel: no Of variant, keep the lambda form
    viewModel { (id: Long) -> MovieSummaryViewModel(id = id, repository = get()) }
}
```

Scopes:

- **`single { }`** — repositories, clients, caches, stateful collaborators.
- **`factory { }`** — use-cases, mappers, stateless + cheap.
- **`viewModel { }`** — every ViewModel.

DSL form: constructor-reference DSL (`singleOf`, `factoryOf`, `viewModelOf`, `workerOf`) by default,
lambda form only when `Of` cannot express the definition. Remote and local sources have no
interface, so no `bind`. See "Dependency Injection" in `code-principles.md`.

## Background sync

Periodic refreshes (calendar, up-next, watchlist deltas, scrobble flush) run as `CoroutineWorker` instances inside `sync/` package today, or dedicated `:sync` module once pattern grows.

```kotlin
class CalendarSyncWorker(
    appContext: Context,
    params: WorkerParameters,
    private val calendar: CalendarRepository,
    private val watchlist: WatchlistRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = coroutineScope {
        val refreshes = listOf(
            async { calendar.refresh() },
            async { watchlist.refresh() },
        )
        runCatching { refreshes.awaitAll() }
            .fold(onSuccess = { Result.success() }, onFailure = { Result.retry() })
    }
}
```

Rules:

- Workers receive repositories via Koin (`workerOf<>(...)`).
- Refresh tasks fan out via `async` + `awaitAll`. Single failures don't cancel siblings unless intended.
- Return `Result.retry()` on failure so WorkManager applies exponential backoff. No custom retry loop inside worker.
- Use `OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST` when expediting user-triggered syncs.
- Provide `ForegroundInfo` only when user actively waiting (manual pull-to-refresh chained through WorkManager).
- Sync entry points (which Workers to enqueue when) live in `common/.../sync/` or `app/.../sync/`. Composables / ViewModels don't enqueue work directly — call `SyncTrigger` collaborator.

## Offline tracking actions (phone)

History, watchlist, favorites and rating writes made without a connection are saved and replayed
on reconnect (`app/.../core/offline/`).

- A new tracking write wraps its remote call in `OfflineActionsExecutor.execute(action) { ... }`,
  adds an `OfflineAction` variant and its branch in `ReplayOfflineActionUseCase`.
- A queued write throws `OfflineQueuedException`. The caller leaves its state untouched and does
  not render it as an error (`toActionErrorMessage` returns null for it). The "saved offline"
  snackbar is shown once, app-wide, through `GlobalErrorsManager`.
- `OfflineSyncWorker` replays in order. A network error keeps the queue, and so does HTTP 429 or
  5xx, up to a retry limit counted per action. Any other server rejection drops the action and
  `OfflineSyncNotifier` reports it.
- A replayed action counts as done once its write succeeds, even when a later refresh fails.
- A write sent online drops the queued action it replaces (same kind and title).
- Check-in is never queued.

## Adaptive layouts

Phone + tablet + Android TV — three form factors share most code. Lean on Material 3 Adaptive (`androidx.compose.material3.adaptive`) and `WindowSizeClass`:

```kotlin
@Composable
fun MovieSummaryContent(
    state: MovieSummaryUiState,
    windowSizeClass: WindowSizeClass,
    /* ... */
) {
    val useTwoPane = windowSizeClass.widthSizeClass >= WindowWidthSizeClass.Medium
    if (useTwoPane) TwoPaneLayout(state) else SinglePaneLayout(state)
}
```

Rules:

- **Pass `WindowSizeClass` as parameter** to feature `Content` composables that need it. Compute once at app root via `calculateWindowSizeClass(activity)`.
- **Never** branch on `Resources.configuration.smallestScreenWidthDp` inside composable or `if (isTablet)` from helpers.
- TV-specific composables live in `:tv` module; phone variants in `:app`. Share state types and ViewModels via `:common`.
- Use `TraktTheme.spacing` / `TraktTheme.size` tokens — vary by window class internally.

## Single-Activity, Phone vs TV

- `MainActivity` (`app/`) hosts phone NavHost.
- `TvActivity` (`tv/`) hosts TV NavHost.
- Routing at startup: `MainActivity` detects `isTelevision()` and forwards to `TvSplashActivity`.
- **TV reuses same ViewModels** where underlying state identical; only Compose tree differs.

## Compose-as-Function

- Composables take **parameters in, render output, expose events as lambdas.** No object identity, no mutable side state outside `remember`.
- `Modifier` always second parameter with default (`modifier: Modifier = Modifier`).
- Slot APIs use `@Composable` lambda parameters (`content: @Composable () -> Unit`).

## Composition Locals

Existing pattern: `LocalBottomBarVisibility`, `LocalSnackbarState`, `LocalCheckInVisibility`, `LocalRatePromptVisibility`. Use sparingly for **ambient app-level UI state** that doesn't fit feature ViewModel.

Guidelines:

- Define `staticCompositionLocalOf` for values that don't change during recomposition.
- Provide via `CompositionLocalProvider` at app root.
- Don't reach for `CompositionLocal` to avoid prop drilling within feature — pass parameters down instead.

## Concurrency

- Single coroutine context per ViewModel (`viewModelScope`).
- Use `Dispatchers.Default` for CPU-bound work, `Dispatchers.IO` only when interop demands it (Ktor handles own dispatchers).
- **No `runBlocking`.**
- **No `GlobalScope`.** Anywhere.
