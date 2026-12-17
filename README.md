# Hopwise

<!--[![CI](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml/badge.svg)](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml)-->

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
- **Background refresh** runs every 15 minutes while online if a favorite or widget exists.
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
│   ├── local/        Room entities, DAOs and DataStore settings
│   ├── mapper/       Snapshot and live response parsing
│   ├── remote/       OASA and supabase/ Retrofit clients
│   ├── repository/   Transit, favorites, settings and location
│   └── telemetry/    Consent-aware Firebase integration
├── domain/
│   ├── model/        Transit models, errors and settings
│   ├── repository/   Kotlin interfaces
│   └── usecase/      Sync, departures, search and other actions
├── ui/
│   ├── app/, navigation/, common/, theme/
│   ├── home/, search/, line/, lines/, stop/
│   └── about/, consent/, menu/, onboarding/, profile/, settings/
├── utils/            SearchNormalizer and formatting
├── widget/           Glance widget
├── work/             Favorite refresh and daily version check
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
- Each screen exposes one `StateFlow<XUiState>` and receives events via plain function calls (unidirectional data flow). Composable structure varies by screen. There are currently no `@Preview` functions.
- Errors are values (`DataResult` / `DataError`). Exceptions stop at `safeApiCall` in the data layer.

### Offline-first

After consent and onboarding, a first install downloads the network through the read-only Supabase Data API. The app shows loading and retry states until Room has a network. Later launches immediately use local data. Search, map pins, nearby distances, line directions and ordered route stops all work locally. The map background still uses online tiles.

The `transit` schema exposes three RPCs. The dedicated Retrofit client sends the publishable key as both `apikey` and bearer authorization, with both profile headers set to `transit`.

- `network_snapshot` receives `{}` initially and `p_have_version` on later launches. A literal JSON `null` leaves the database untouched. A changed snapshot replaces the network and validity dates in one Room transaction. Failure preserves the previous network.
- `current_version` runs daily while connected. WorkManager requests a snapshot only when the version differs.
- `next_departures` runs on opening a stop and every three minutes while visible. Only favorites have a disk cache. Removing a favorite deletes its schedule.

The Room v1 to v2 upgrade deliberately resets all Room tables, including favorites. DataStore retains profile, settings and privacy choices. The app cancels old favorite work and schedules it only while a favorite or widget exists.

## Local setup

Use JDK 17 and Android SDK 37. Add these entries to the existing ignored `local.properties` (see `local.properties.example`) or set environment variables of the same names.

```properties
SUPABASE_URL=https://coojroeakjepjgvuqvrk.supabase.co
SUPABASE_PUBLISHABLE_KEY=<replace with the project publishable key>
```

Use only a publishable key. Values go into BuildConfig and can be extracted from the app. Never supply privileged credentials. CI reads matching GitHub secrets. Missing values allow builds and tests to run, but a fresh install will report missing configuration. Rebuild after setting the values.

Run `./gradlew lint assembleDebug test bundleRelease` (Windows PowerShell uses `.\gradlew.bat`).

## Data source

The stop screen and Home sheet show **Live** OASA `getStopArrivals` predictions first with their age. They refresh about every 30 seconds with backoff on errors. HTTP 429 indicates rate limiting. The widget remains live-only.

**Scheduled** rows show Athens time calculated from UTC timestamps. They fill routes without live predictions, or all serving routes when the live call fails. Matching uses route codes first and a reported line code for unknown routes when available. The timetable is the OASA GTFS weekly template from [data.gov.gr](https://data.gov.gr/), dated November 9–30, 2026. It is already outside its original dates and lacks holiday exceptions. These times are estimates, and service may differ.


Live data comes from **OASA Telematics (unofficial)**: `https://telematics.oasa.gr/api/`. It's community-documented at [oasa-telematics-api.readthedocs.io](https://oasa-telematics-api.readthedocs.io/en/latest/). The data is provided as-is, with no API key, and the service may only answer requests from Greek IP addresses. **Hopwise is an independent app, not affiliated with or endorsed by OASA.**

Map tiles come from [OpenFreeMap](https://openfreemap.org) (Positron, and Dark in dark mode), © OpenMapTiles, © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 (type-safe routes) · Coroutines & Flow · Hilt · Retrofit + OkHttp + Kotlinx Serialization · Room · DataStore · WorkManager · Glance · Fused Location · MapLibre Compose · Coil · JUnit + kotlinx-coroutines-test · GitHub Actions

## Privacy

Hopwise has no accounts or ads, and uses your location only while the app is open, to find nearby stops (the nearby lookup runs locally). Opening a stop sends its code to OASA and Supabase. Anonymous usage statistics (Google Analytics for Firebase) and crash reports (Firebase Crashlytics) are opt-in: both are off until the user agrees on the first-launch consent screen, and can be changed in Settings → Privacy. See the [privacy policy](https://tryhopwise.app/en/privacy).

If you report stop information (for example whether a stop is covered) or a stop issue, Hopwise creates a random anonymous ID on your device and sends it with the report, together with the stop code and your choice. It is used only to count one vote per device and to limit repeated reports. It is not linked to your name, profile, location or advertising ID, is never shown to other users, and is not used for analytics. No free text is collected.

Firebase needs `app/google-services.json` from the Firebase console. Without it the Firebase Gradle plugins are skipped and the app builds and runs with Firebase absent.

## License

Copyright © 2026 Klaudjo Shkurta. All rights reserved.

The source is public so it can be read and evaluated, for example by recruiters and reviewers. It is **not** open source: you may not copy, modify, distribute or use it, commercially or personally, without written permission. See [LICENSE](LICENSE). To use Hopwise, install it from Google Play.
