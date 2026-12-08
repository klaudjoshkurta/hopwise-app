# Hopwise: Athens Transit Tracker

[![CI](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml/badge.svg)](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml)

**When's my bus?** Hopwise shows live bus and trolley arrivals at Athens stops. It opens on a map of Athens. You can star the stops you use every day and check their next arrivals from your home screen. It works offline with the last data it fetched, in English and Greek.

A native Android app built with Kotlin and Jetpack Compose. It's offline-first, follows a clean architecture, and is covered by tests.

<!-- Demo GIF: record and replace -->
<p align="center"><img src="docs/demo.gif" alt="Hopwise demo" width="300"/></p>

| Home | Stop detail | Line | Widget |
|---|---|---|---|
| ![Home](docs/screenshots/home.png) | ![Stop detail](docs/screenshots/stop_detail.png) | ![Line](docs/screenshots/line.png) | ![Widget](docs/screenshots/widget.png) |

## Features (v1)

- **Home:** an edge-to-edge map of Athens (MapLibre + OpenFreeMap tiles, light and dark styles). Search, Lines and Settings are round buttons stacked in the bottom-right corner.
- **Bus stops on the map:** OpenStreetMap bus stops (from the map tiles, so they sit where they really are) drawn with the Hopwise bus icon from zoom 14 up; a "zoom in" hint shows below that. Tap one: it is matched to its OASA stop, and a bottom sheet shows the name, code, next arrivals (refreshed live), a favorite star and a link to the full stop screen.
- **Search:** stops and lines in one field. Matches Greek, accent-less Greek and Latin spellings (`Σύνταγμα` = `συνταγμα` = `Syntagma` = `sintagma`) and works offline.
- **Stop detail:** live arrivals (line, direction, minutes), a favorite toggle and "updated X ago". It refreshes every 30 s while visible and backs off on errors.
- **Lines:** every bus and trolley line, then each line's directions and ordered stops.
- **Home-screen widget:** the first favorite stop and its next arrivals. Tap it to open the stop.
- **Background refresh:** WorkManager refreshes favorites every 15 minutes while online and updates the widget.
- **Offline everywhere:** cached data with an *Offline · updated X min ago* banner.
- **English and Greek**, switchable in Settings (or follow the system).
- Every screen has loading (skeleton), empty, error-with-retry and offline states. Supports large fonts and TalkBack.

## Roadmap (v2)

- Metro and tram scheduled departures from STASY GTFS
- Arrival notifications ("tell me when the 040 is 5 minutes away")
- Daily schedules per line
- Live vehicle map
- Widget stop picker (choose which favorite to show)

## Architecture

One Gradle module (`:app`), organized into packages by layer: **MVVM** in the UI, plus a **domain layer of use cases**.

```
com.klaudjoshkurta.hopwise
├── data/
│   ├── remote/       Retrofit OasaApi, lenient DTOs, EmptyBodyInterceptor, safeApiCall
│   ├── local/        Room database, entities, DAOs; DataStore settings
│   ├── repository/   Offline-first repository implementations
│   └── mapper/       DTO → entity → domain mappers (defensive parsing)
├── domain/           Pure Kotlin: no Android imports
│   ├── model/        Stop, Line, Route, Arrival, FavoriteStop, DataResult/DataError, …
│   ├── repository/   Repository interfaces
│   ├── search/       SearchNormalizer (Greek/Latin/accent-insensitive matching)
│   └── usecase/      One class per use case, `operator fun invoke`
├── ui/               One ViewModel + StateFlow<UiState> per screen
│   ├── home/         Map home screen
│   ├── map/          MapLibre map wrapper (OpenFreeMap styles)
│   ├── stops/        Search
│   ├── stopdetail/
│   ├── lines/        Lines list, line/route view
│   ├── settings/
│   ├── navigation/   Type-safe routes, app shell, deep link
│   └── common/       Formatting, RefreshStatus
├── designsystem/     Theme + wrapper components (screens use only these)
├── location/         Fused location + permission state
├── widget/           Glance widget
├── work/             WorkManager worker
└── di/               Hilt modules
```

### The dependency rule: `ui → domain ← data`

```
   ui ──────►  domain  ◄────── data
 (Compose,     (models,       (Retrofit,
 ViewModels)   use cases,      Room,
               interfaces)     DataStore)
```

- `domain` depends on nothing else. `data` implements its repository interfaces. `ui` and `data` never import each other, and `widget` and `work` also go through `domain`.
- ViewModels call **use cases only**, never repositories, DAOs or Retrofit.
- Each screen exposes one `StateFlow<XUiState>` and receives events via plain function calls (unidirectional data flow). Each screen comes in two layers: a stateful `XScreen` that gets the ViewModel, and a stateless `XContent` that gets the state and is previewed, screenshot-tested and UI-tested.
- Errors are values (`DataResult` / `DataError`). Exceptions stop at `safeApiCall` in the data layer.

### Offline-first

Room is the single source of truth:

1. The UI observes Room through repository `Flow`s, so cached data shows instantly.
2. A refresh fetches from OASA, writes to Room in a transaction, and records the time in a `sync_state` table.
3. Room's Flow re-emits, and the UI updates. If the refresh fails, the cache is untouched and the UI shows it with an offline banner and the last-updated time.

Static data (lines, routes, stops) refreshes at most daily. Arrivals refresh only for what's on screen, about every 30 s, with exponential backoff on errors and HTTP 403/429.

### Why a single module?

At this size (a handful of screens, one developer), multiple Gradle modules would add build configuration and wiring without much payoff. The package-by-layer structure and the dependency rule keep the boundaries clean, and tests guard them. I'd modularize (`:core:domain`, `:core:data`, `:feature:*`) when build times start to hurt, when several people work on separate features, or when a second app (e.g. Wear OS) needs to reuse the domain and data layers. Because the packages already follow those boundaries, the split would be mostly mechanical.

## Data source

Live data comes from **OASA Telematics (unofficial)**: `https://telematics.oasa.gr/api/`. It's community-documented at [oasa-telematics-api.readthedocs.io](https://oasa-telematics-api.readthedocs.io/en/latest/). The data is provided as-is, with no API key, and the service may only answer requests from Greek IP addresses. Hopwise isn't affiliated with OASA.

## Build, run, test

Requirements: Android Studio (recent stable), JDK 17 (Gradle downloads it via toolchains if missing), Android SDK 37.

```bash
./gradlew assembleDebug                          # build the app
./gradlew installDebug                           # install on a device/emulator
./gradlew lint testDebugUnitTest assembleDebug   # what CI runs
```

**Tests** (all on the JVM; none touch the real API):

| Kind | Where | Notes |
|---|---|---|
| Use cases | `domain/usecase/` | Real use cases on in-memory fake repositories |
| Search normalization | `domain/search/` | Greek, tonos, Latin transliterations |
| Mappers | `data/mapper/` | String/number codes, null English names, empty arrivals |
| Repositories | `data/repository/` | MockWebServer + recorded JSON fixtures (`src/test/resources/fixtures`) + in-memory Room |
| ViewModels | `ui/` | Loading → content/empty/error/offline with Turbine and a test dispatcher |
| Compose UI | `ui/StopDetailScreenTest`, `ui/HomeScreenTest` | Robolectric: arrivals render, favorite toggle, offline banner, map buttons, zoom hint, stop sheet |
| Worker | `work/` | `TestListenableWorkerBuilder` |
| Screenshots | `ui/screenshot/` | Roborazzi: light, dark and 2x font |

Screenshot tests need Robolectric's native graphics, so they're opt-in with `-Pscreenshots`:

```bash
./gradlew recordRoborazziDebug -Pscreenshots   # write reference images to app/src/test/screenshots
./gradlew verifyRoborazziDebug -Pscreenshots   # compare against them (CI does this)
```

See [DECISIONS.md](DECISIONS.md) for the defaults and trade-offs behind the code.

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation Compose (type-safe routes) · Coroutines & Flow · Hilt · Retrofit + OkHttp + Kotlinx Serialization · Room · DataStore · WorkManager · Glance · MapLibre (OpenFreeMap tiles) · Fused Location · JUnit · Turbine · MockWebServer · Robolectric · Roborazzi · GitHub Actions
