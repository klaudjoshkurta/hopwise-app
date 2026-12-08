# Decisions

Defaults picked where the brief was ambiguous, plus a few forced by tooling. Newest concerns first within each section.

## Tooling

- **Kotlin 2.5 + Hilt.** Hilt 2.61's processor bundles a `kotlin-metadata-jvm` that can't read Kotlin 2.5 metadata (`hiltJavaCompileDebug` fails). `kotlin-metadata-jvm:2.5.0` is added to the `ksp` and `annotationProcessor` classpaths. Remove it once Hilt ships a newer one.
- **Robolectric modes.** Normal test runs use Robolectric's *legacy* (pure Java) graphics and SQLite. The native runtime is a DLL extracted to `%TEMP%`, and Windows Smart App Control blocks it on the dev machine. Screenshot tests need native graphics, so they only run with `-Pscreenshots` (CI does this on Linux).
- **Screenshot baselines** live in `app/src/test/screenshots/`. They can't be recorded on a machine where the native runtime is blocked. To create or refresh them, run the CI workflow manually with *record_screenshots* checked, download the `recorded-screenshots` artifact, and commit the PNGs. Comparisons allow a 1% pixel difference to absorb anti-aliasing differences between machines.
- **Compose UI tests run on Robolectric** (in `src/test`), not as instrumented tests, so they run in `testDebugUnitTest` and in CI without an emulator.
- **No icon library.** `material-icons-extended` is frozen at 1.7.x, so the few icons needed are vector drawables (Material Symbols paths) in `res/drawable`, exposed through `designsystem.icon.HopwiseIcons`.
- **Lint:** the "newer version available" checks are disabled so CI results don't depend on the day of the run.
- **`gradlew` executable bit:** it's stored as `100644` in git, so CI runs `chmod +x gradlew`. Running `git update-index --chmod=+x gradlew` once would make that step unnecessary.

## Architecture

- **One file per feature area for use cases.** Each use case is still its own class with `operator fun invoke` (e.g. `ArrivalUseCases.kt` holds `GetStopArrivalsUseCase`, `RefreshArrivalsUseCase`, `ObserveStopUseCase`). Repository interfaces share `Repositories.kt`. Splitting them into one file each is a mechanical change if preferred.
- **Observe/refresh split.** The brief's `Get…UseCase`s observe Room. Every network fetch is a separate `Refresh…UseCase` that returns `DataResult<Unit>`. Extra use cases beyond the required list: `RefreshLinesUseCase`, `RefreshLineRoutesUseCase`, `RefreshRouteStopsUseCase`, `RefreshFavoriteArrivalsUseCase`, `ObserveStopUseCase`, `ObserveIsFavoriteUseCase`, `ObserveLanguageUseCase`, `SetLanguageUseCase`.
- **Fakes, not mocks.** Tests build the *real* use cases on top of in-memory fake repositories (`testing/Fakes.kt`), so ViewModel tests exercise the real use-case logic too.
- **Assisted injection for screen arguments.** `StopDetailViewModel` and `LineDetailViewModel` get their stop/line code through `@AssistedInject` instead of `SavedStateHandle`, which keeps them constructible in plain JVM tests.
- **`javax.inject.Inject` in `domain`.** It's a plain JVM annotation, not an Android dependency, so `domain` stays Android-free.
- **The polling loop lives in the ViewModel's `stateIn(WhileSubscribed(5s))` flow.** It runs only while the screen collects (`collectAsStateWithLifecycle`), so it pauses in the background without manual start/stop. `RefreshBackoff` (pure domain code) handles the 30 s interval, exponential backoff and the longer wait after 403/429.
- **"Empty" for stop detail** is `Content` with no arrivals (`isEmpty`), so the header and favorite toggle stay visible. List screens have explicit `Empty` states.
- **Offline** means the latest refresh failed with `DataError.Network` while cached data exists. Other failures show an error message instead.

## Data / API

- **POST everywhere**, with `act` and `p1/p2` as query parameters (`POST /api/?act=…`).
- **Lenient parsing** uses a custom `LenientStringSerializer`: every DTO field is a nullable string that accepts JSON strings, numbers and booleans. Mappers parse defensively and drop rows they can't use (e.g. an arrival with no route code).
- **Empty / `null` bodies** become `[]` in `EmptyBodyInterceptor`, so "no buses coming" is an empty list, not an error.
- **Line numbers for arrivals** come from `webRoutesForStop`, cached per stop and refreshed at most daily. An arrival whose route isn't in that list still shows, with a "—" badge.
- **Caching:** lines, a line's routes, a route's stops, and a stop's routes refresh at most once a day (`sync_state` table). Arrivals refresh on demand. A stop's name and coordinates are fetched once.
- **Stop search covers cached stops only.** OASA has no "all stops" endpoint. Stops are cached as you see them (nearby, line routes, stop detail). Lines are all cached from `webGetLines`.
- **Nearby distance** is computed with haversine from the stop coordinates; OASA's `distance` is in degrees. Offline, nearby falls back to cached stops within ~1 km.
- **Buses and trolleys** are all that OASA Telematics serves, so no extra filtering is applied.

## Search normalization

`SearchNormalizer` lowercases, strips accents, and transliterates Greek to Latin (`ου→ou`, `χ→ch`, `θ→th`, `ψ→ps`, …). It then folds common spelling variants (`y/i`, `w/o`, `kh→ch`, `ph→f`, `ks→x`, `ou→u`, doubled letters). Names and queries both go through it, so matching is a `LIKE '%query%'` on a stored `searchKey`. Digraph folds that would break prefix matching while typing (e.g. `nt→d`, `mp→b`) are deliberately left out. Line numbers also get a "lookalike" key so `A1` finds `Α1`.

## UI

- **Bottom navigation:** Home, Search, Lines, Settings. Stop detail and line detail push on top.
- **Names follow the app language:** Greek UI shows Greek names; English UI shows English names, falling back to Greek when missing.
- **Language** is stored in DataStore and applied through `AppCompatDelegate.setApplicationLocales`. This is why `MainActivity` is an `AppCompatActivity` and the theme is `Theme.AppCompat.DayNight.NoActionBar`. If the user also changes the per-app language in Android 13+ system settings, the in-app setting wins on the next launch.
- **Home refreshes favorites every 60 s** while visible (stop detail: 30 s), to stay gentle with the API.
- **Location permission** is requested only from the "Use my location" button. If it's already granted, nearby stops load when Home opens. "Permanently denied" is inferred as denied with no rationale to show after we've asked; that state shows an "Open app settings" button.
- **Widget** shows the first favorite (in the order favorites were added) with up to 3 arrivals. "Updated X ago" is computed when the widget renders, so it moves forward each time the background worker redraws it (every ~15 min while online).
