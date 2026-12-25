# Hopwise

Hopwise is a location-based places and todos Android app built with Kotlin and Jetpack Compose. Pin places on an interactive map with custom die-cut sticker icons, attach scribble-checklist todos to any place, search addresses without an API key, opt into on-device arrival reminders, and keep general todos without a location—all stored privately on your device in English and Greek.

## Features

- **Custom sticker places**: **Long-press** anywhere on the map, pick a starter place, or search an address via Photon to pin a place. Pick a name, pastel sticker color, and outlined Lucide icon; edit places anytime—including dragging the pin directly on the map to adjust its position—or delete them from the marker sheet.
- **Task-first New Todo**: Tap **+** in the Places sheet to open the dedicated New Todo screen, attach the task to an existing saved place, **Here**, a searched address, or **General**, and add optional notes.
- **Location-based todos & Places sheet**: Tap any marker on the map or pick a place from the **Places** sheet (sorted nearest first) to view its details, walking directions, arrival reminder toggle, and scribble-checklist todos. Open task counts appear directly as badges on map markers.
- **General todos**: Access tasks without a location from **Menu → Todos**, and assign any general todo to an existing or newly pinned place anytime.
- **Optional on-device arrival reminders**: Enable **Remind on arrival** on any place to receive a local geofence notification when you arrive with open tasks. Geofences sync incrementally on-device and automatically unregister when all todos are completed or the toggle is turned off.
- **Offline-first & private**: Places, todos, profile, and settings live locally in Preferences DataStore (with Android Auto Backup for user data). Six outlined Lucide icons are bundled offline and 30 more are fetched on demand via Coil from jsDelivr ([Lucide license](app/src/main/assets/lucide-license.txt)).

## Architecture

One Gradle module (`:app`), organized by layer (**MVVM** + **domain use cases**):

```
com.klaudjoshkurta.hopwise
├── data/
│   ├── geofence/     GeofenceManager, BroadcastReceiver, BootReceiver, ArrivalNotificationHelper
│   ├── local/        Preferences DataStore settings source
│   ├── remote/       PhotonPlaceSearchRepository
│   ├── repository/   LocalMarkerRepository, DataStore repositories, FusedLocationRepository
│   └── telemetry/    Consent-aware Firebase Analytics & Crashlytics
├── domain/
│   ├── geofence/     Pure geofence eligibility & incremental diffing
│   ├── model/        SavedMarker, MarkerTodo, GeoPoint, PlaceSearchResult, UserProfile, ThemeMode, AppLanguage, PrivacyConsent, DataResult
│   ├── repository/   Repository interfaces
│   └── usecase/      Marker, todo, location, place search, profile, settings, and privacy use cases
├── ui/
│   ├── app/, navigation/, common/, theme/ (Material 3 design system)
│   ├── home/         Map, Places sheet, Marker details, arrival reminder permission flow, scribble checklist
│   ├── marker/       Two-step add/edit place flow, draggable pin, Photon search & die-cut sticker renderer
│   ├── todo/         Dedicated New Todo, General Todos, and Assign Todo Location screens
│   └── about/, consent/, menu/, onboarding/, profile/, settings/
├── utils/            Avatars, walking directions, distance formatting
└── di/               Hilt modules (BindingsModule, DataStoreModule)
```

### Dependency rule: `ui → domain ← data`

- `domain` has no Android framework dependencies. `data` implements its repository interfaces, and `ui` talks only to `domain` use cases and models.
- Every stateful screen is backed by its own dedicated ViewModel exposing an immutable `StateFlow<UiState>`.
- Navigation uses type-safe Navigation 3 `@Serializable` `NavKey` routes (`HomeRoute`, `AddMarkerRoute`, `AddTodoRoute`, `GeneralTodosRoute`, `AssignTodoLocationRoute`, `MenuRoute`, `ProfileRoute`, `SettingsRoute`, `AboutRoute`, `OnboardingRoute`).

## Local setup

Use JDK 17 and Android SDK 37.

Run `./gradlew testDebugUnitTest assembleDebug` (Windows PowerShell uses `.\gradlew.bat`).

Firebase needs `app/google-services.json` from the Firebase console; without it, the Firebase Gradle plugins are skipped automatically and the app builds and runs without Firebase.

## Map & credits

- **Map tiles**: [OpenFreeMap](https://openfreemap.org) (Positron & Dark), © OpenMapTiles, © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.
- **Place search**: [Photon](https://photon.komoot.io/) by komoot (OpenStreetMap data).
- **Icons**: [Lucide](https://lucide.dev) (ISC License).
- **Avatars**: Lorelei by Lisa Wischofsky via DiceBear (CC0 1.0).
- **Font**: Google Sans (SIL Open Font License 1.1).

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 · Coroutines & Flow · Hilt · Kotlinx Serialization · Preferences DataStore · Fused Location & Geofencing · MapLibre Compose · Coil 3 (SVG) · Firebase Analytics & Crashlytics (opt-in) · JUnit + kotlinx-coroutines-test

## Privacy

Hopwise has no accounts or ads. Location is used while the app is open, and optional background location is used solely on-device if you explicitly turn on **Remind on arrival** for a place. Anonymous usage statistics and crash reports are opt-in and off by default. See [PRIVACY.md](PRIVACY.md) or <https://tryhopwise.app/en/privacy>.

## License

Copyright © 2026 Klaudjo Shkurta. All rights reserved.

The source is public so it can be read and evaluated. It is **not** open source: you may not copy, modify, distribute or use it, commercially or personally, without written permission. See [LICENSE](LICENSE).
