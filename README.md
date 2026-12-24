# Hopwise

<!--[![CI](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml/badge.svg)](https://github.com/klaudjoshkurta/hopwise-app/actions/workflows/ci.yml)-->

Hopwise is an Android map app built with Kotlin and Jetpack Compose. It supports English and Greek, location, profiles, and a home-screen widget.

## Markers

Tap **+** to capture your current position. Enter a name, choose an icon and save the previewed point to local DataStore. The grid includes six existing drawables and fetches 30 individual Lucide SVGs from jsDelivr as needed. Coil caches images. Unavailable saved icons use a pin fallback. The license is in [assets](app/src/main/assets/lucide-license.txt).

## Architecture

One Gradle module (`:app`), organized into packages by layer: **MVVM** in the UI, plus a **domain layer of use cases**.

```
com.klaudjoshkurta.hopwise
├── data/
│   ├── local/        Room entities, DAOs and DataStore settings
│   ├── mapper/       Snapshot and live response parsing
│   ├── remote/       Supabase community client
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
├── work/             Widget update contract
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

### Local data

No transit feed is connected. Stops, lines, favorites and arrivals use empty states. Room version 3 resets the previous network cache and saved stops. Profile, settings and consent remain in DataStore.

## Local setup

Use JDK 17 and Android SDK 37. Add these entries to the existing ignored `local.properties` (see `local.properties.example`) or set environment variables of the same names.

```properties
SUPABASE_URL=https://coojroeakjepjgvuqvrk.supabase.co
SUPABASE_PUBLISHABLE_KEY=<replace with the project publishable key>
```

Use only a publishable key. Values go into BuildConfig and can be extracted from the app. Never supply privileged credentials. CI reads matching GitHub secrets. Missing values allow builds and tests to run, but community features require configuration. Rebuild after setting the values.

Run `./gradlew lint assembleDebug test bundleRelease` (Windows PowerShell uses `.\gradlew.bat`).

## Map

Map tiles come from [OpenFreeMap](https://openfreemap.org) (Positron, and Dark in dark mode), © OpenMapTiles, © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 (type-safe routes) · Coroutines & Flow · Hilt · Retrofit + OkHttp + Kotlinx Serialization · Room · DataStore · WorkManager · Glance · Fused Location · MapLibre Compose · Coil · JUnit + kotlinx-coroutines-test · GitHub Actions

## Privacy

Hopwise has no accounts or ads, and uses your location only while the app is open, to center the map and create local markers. Anonymous usage statistics (Google Analytics for Firebase) and crash reports (Firebase Crashlytics) are opt-in: both are off until the user agrees on the first-launch consent screen, and can be changed in Settings → Privacy. See the [privacy policy](https://tryhopwise.app/en/privacy).

If you report stop information (for example whether a stop is covered) or a stop issue, Hopwise creates a random anonymous ID on your device and sends it with the report, together with the stop code and your choice. It is used only to count one vote per device and to limit repeated reports. It is not linked to your name, profile, location or advertising ID, is never shown to other users, and is not used for analytics. No free text is collected.

Firebase needs `app/google-services.json` from the Firebase console. Without it the Firebase Gradle plugins are skipped and the app builds and runs with Firebase absent.

## License

Copyright © 2026 Klaudjo Shkurta. All rights reserved.

The source is public so it can be read and evaluated, for example by recruiters and reviewers. It is **not** open source: you may not copy, modify, distribute or use it, commercially or personally, without written permission. See [LICENSE](LICENSE). To use Hopwise, install it from Google Play.
