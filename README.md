# Hopwise

[![CI](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml/badge.svg)](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml)

**When's my bus?** Hopwise shows live bus and trolley arrivals at Athens stops. You can star the stops you use every day, find the ones around you, and check the next arrivals from your home screen. It works offline with the last data it fetched, in English and Greek.

A native Android app built with Kotlin and Jetpack Compose. It's offline-first and follows a clean architecture.

<!-- Demo GIF: record and replace -->
<!--<p align="center"><img src="docs/demo.gif" alt="Hopwise demo" width="300"/></p>-->

## Features (v1)

- **Home:** favorite stops with their next arrivals, plus a *Nearby stops* section.
- **Search:** stops and lines in one field. Matches Greek, accent-less Greek and Latin spellings (`Σύνταγμα` = `συνταγμα` = `Syntagma` = `sintagma`) and works offline.
- **Stop detail:** live arrivals (line, direction, minutes), a favorite toggle and "updated X ago". It refreshes every 30 s while visible and backs off on errors.
- **Lines:** every bus and trolley line, then each line's directions and ordered stops.
- **Nearby stops:** asks for precise location (you can choose approximate in the system dialog, but it can be off by a couple of kilometres), only while the app is open, and only when you tap *Use my location*. Explains what happens if you deny, and links to settings if you deny permanently.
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
│   ├── stops/        Home, Search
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
- Each screen exposes one `StateFlow<XUiState>` and receives events via plain function calls (unidirectional data flow). Each screen comes in two layers: a stateful `XScreen` that gets the ViewModel, and a stateless `XContent` that gets the state and is previewed.
- Errors are values (`DataResult` / `DataError`). Exceptions stop at `safeApiCall` in the data layer.

### Offline-first

Room is the single source of truth:

1. The UI observes Room through repository `Flow`s, so cached data shows instantly.
2. A refresh fetches from OASA, writes to Room in a transaction, and records the time in a `sync_state` table.
3. Room's Flow re-emits, and the UI updates. If the refresh fails, the cache is untouched and the UI shows it with an offline banner and the last-updated time.

Static data (lines, routes, stops) refreshes at most daily. Arrivals refresh only for what's on screen, about every 30 s, with exponential backoff on errors and HTTP 403/429. When a refresh keeps failing for a reason other than being offline, the screen says so (and offers *Try again* where it makes sense) instead of failing silently.

### Why a single module?

At this size (a handful of screens, one developer), multiple Gradle modules would add build configuration and wiring without much payoff. The package-by-layer structure and the dependency rule keep the boundaries clean. I'd modularize (`:core:domain`, `:core:data`, `:feature:*`) when build times start to hurt, when several people work on separate features, or when a second app (e.g. Wear OS) needs to reuse the domain and data layers. Because the packages already follow those boundaries, the split would be mostly mechanical.

## Data source

Live data comes from **OASA Telematics (unofficial)**: `https://telematics.oasa.gr/api/`. It's community-documented at [oasa-telematics-api.readthedocs.io](https://oasa-telematics-api.readthedocs.io/en/latest/). The data is provided as-is, with no API key, and the service may only answer requests from Greek IP addresses. **Hopwise is an independent app, not affiliated with or endorsed by OASA.**

Map tiles come from [OpenFreeMap](https://openfreemap.org) (Positron, and Dark in dark mode), © OpenMapTiles, © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.

The map pins come from `getClosestStops`, which returns only the nearest 20 stops. So the visible area is split into a fixed grid of about 400 m cells. Each cell is looked up at most once every 30 minutes, at most 6 per map move, and lookups pause with exponential backoff after a failure.

## Build and run

Requirements: Android Studio (recent stable), JDK 17 (Gradle downloads it via toolchains if missing), Android SDK 37.

```bash
./gradlew assembleDebug          # build the app
./gradlew installDebug           # install on a device/emulator
./gradlew test                   # unit tests
./gradlew bundleRelease          # minified release bundle
```

CI runs lint, `assembleDebug`, `test` and `bundleRelease` on every push.

### Release signing

The release build is signed only when these keys are set, either in `local.properties` (git-ignored) or as environment variables:

```properties
HOPWISE_KEYSTORE_FILE=path/to/release.jks
HOPWISE_KEYSTORE_PASSWORD=…
HOPWISE_KEY_ALIAS=…
HOPWISE_KEY_PASSWORD=…
```

A relative `HOPWISE_KEYSTORE_FILE` is resolved from the project root. On GitHub Actions, add the repository secrets `HOPWISE_KEYSTORE_BASE64` (the keystore, base64-encoded), `HOPWISE_KEYSTORE_PASSWORD`, `HOPWISE_KEY_ALIAS` and `HOPWISE_KEY_PASSWORD`. Never commit the keystore or its passwords: `*.jks` and `*.keystore` are git-ignored. Without them, `bundleRelease` still builds, unsigned.

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 (type-safe routes) · Coroutines & Flow · Hilt · Retrofit + OkHttp + Kotlinx Serialization · Room · DataStore · WorkManager · Glance · Fused Location · MapLibre Compose · Coil · JUnit + kotlinx-coroutines-test · GitHub Actions

## Privacy

Hopwise has no accounts or ads, and uses your location only while the app is open, to find nearby stops (it is sent to the OASA telematics API for that lookup and is not stored by Hopwise). Anonymous usage statistics (Google Analytics for Firebase) and crash reports (Firebase Crashlytics) are opt-in: both are off until the user agrees on the first-launch consent screen, and can be changed in Settings → Privacy. See the [privacy policy](https://tryhopwise.app/en/privacy).

Firebase needs `app/google-services.json` from the Firebase console. Without it the Firebase Gradle plugins are skipped and the app builds and runs with Firebase absent.

## License

Copyright © 2026 Klaudjo Shkurta. All rights reserved.

The source is public so it can be read and evaluated, for example by recruiters and reviewers. It is **not** open source: you may not copy, modify, distribute or use it, commercially or personally, without written permission. See [LICENSE](LICENSE). To use Hopwise, install it from Google Play.
