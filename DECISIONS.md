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
- **Stop search covers cached stops only.** OASA has no "all stops" endpoint. Stops are cached as you see them (tapped map stops, line routes, stop detail). Lines are all cached from `webGetLines`.
- **Nearby distance** is computed with haversine from the stop coordinates; OASA's `distance` is in degrees. Offline, nearby falls back to cached stops within ~1 km.
- **Buses and trolleys** are all that OASA Telematics serves, so no extra filtering is applied.

## Search normalization

`SearchNormalizer` lowercases, strips accents, and transliterates Greek to Latin (`ου→ou`, `χ→ch`, `θ→th`, `ψ→ps`, …). It then folds common spelling variants (`y/i`, `w/o`, `kh→ch`, `ph→f`, `ks→x`, `ou→u`, doubled letters). Names and queries both go through it, so matching is a `LIKE '%query%'` on a stored `searchKey`. Digraph folds that would break prefix matching while typing (e.g. `nt→d`, `mp→b`) are deliberately left out. Line numbers also get a "lookalike" key so `A1` finds `Α1`.

## UI

- **No bottom navigation.** Home is a full-screen map and the root of the back stack. Search, Lines and Settings are pushed on top of it from three map buttons (bottom-right, where the thumb reaches) and have a back arrow, as do stop and line detail. The map's camera is kept in saved state, so coming back from another screen doesn't reset it.
- **Map: MapLibre Android SDK + OpenFreeMap.** OpenFreeMap serves OpenStreetMap vector tiles with no API key or usage limits; `liberty` is used in light theme and `dark` in dark theme. MapLibre's `MapView` is a classic View, so it sits in `AndroidView` and gets its lifecycle calls forwarded from the screen's lifecycle. Under Robolectric the native map can't render, so `HomeContent` takes the map as a slot and tests pass a placeholder.
- **Stop positions come from OpenStreetMap, arrivals from OASA.** Markers should sit where the stop physically is, and OSM stops are placed by mappers at the actual pole or shelter. OpenFreeMap tiles already contain OSM bus stops (OpenMapTiles `poi` layer, `class = bus`, from zoom 14), so markers are a MapLibre symbol layer on that data with our icon: no extra requests to draw them, and they work offline once tiles are cached. Liberty's own POI layers are filtered to drop `class = bus`, so its blue bus icons don't double up; the dark style draws no POIs.
- **Matching a tapped OSM stop to OASA.** OSM tiles carry names but no OASA stop code. `ResolveMapStopUseCase` picks the nearest OASA stop within 80 m whose name shares a word stem with the OSM name (after accent/transliteration folding; stems, because Greek endings change by case: Σύνταγμα vs ΣΥΝΤΑΓΜΑΤΟΣ), otherwise the nearest within 30 m. Cached stops are tried first; otherwise one `getClosestStops` request at the OSM point. No match shows "OASA has no live arrivals for this stop". Stops that exist in OASA but not in OSM have no marker (they are still reachable through Search and Lines).
- **Tapping** uses MapLibre hit-testing on the OSM layer (48dp touch area, nearest marker wins). The tapped stop is drawn again 1.4× larger from a one-point GeoJSON source. The icon is the provided `transit_bus_192.png` (`res/drawable-nodpi/map_bus_stop.png`), scaled to the screen density before it's handed to MapLibre.
- **Stop sheet** is a Material 3 modal bottom sheet showing the same live state as stop detail (both use `stopStateFlow`), limited to the next 4 arrivals. Its refresh loop only runs while the sheet is open and the app is in the foreground.
- **The map opens at zoom 15 on Syntagma** so stops are visible straight away.
- **Map attribution is switched off for now** (MapLibre's attribution button and logo are disabled). **It must be added back before release:** OpenStreetMap data (ODbL) and OpenFreeMap require visible credit, e.g. "© OpenStreetMap contributors · OpenFreeMap" on the map or in an info sheet.
- **Names follow the app language:** Greek UI shows Greek names; English UI shows English names, falling back to Greek when missing.
- **Language** is stored in DataStore and applied through `AppCompatDelegate.setApplicationLocales`. This is why `MainActivity` is an `AppCompatActivity` and the theme is `Theme.AppCompat.DayNight.NoActionBar`. If the user also changes the per-app language in Android 13+ system settings, the in-app setting wins on the next launch.
- **Favorites and nearby stops are not on Home any more.** The map replaced the list Home, so favorites are visible only through the widget (and the star on stop detail), and nearby stops have no UI. The use cases, repositories and location code are kept for when they come back onto the map. Stop detail refreshes every 30 s while visible, to stay gentle with the API.
- **Location permission** helpers (`location/LocationPermissionState.kt`) are kept but not used by any screen right now, so the app never asks for location at the moment.
- **Widget** shows the first favorite (in the order favorites were added) with up to 3 arrivals. "Updated X ago" is computed when the widget renders, so it moves forward each time the background worker redraws it (every ~15 min while online).
