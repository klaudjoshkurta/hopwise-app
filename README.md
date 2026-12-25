# Hopwise

Hopwise is a location-based places and todos Android app built with Kotlin and Jetpack Compose. Pin places on an interactive map with custom die-cut sticker icons, attach scribble-checklist todos to any place, see nearby todos within 500 m, and keep general todos without a location—all stored privately on your device in English and Greek.

## Features

- **Custom sticker places**: Tap **+** to pin your current position or **long-press** anywhere on the map to create a place. Pick a name, pastel sticker color, and outlined Lucide icon, and edit or delete places anytime from the marker sheet.
- **Location-based todos**: Tap any marker on the map to view its details, walking directions, and scribble-checklist todos. Open task counts appear directly as badges on map markers.
- **Nearby & Places tabs**: Switch between **Nearby** (todos grouped by place within a 500 m radius) and **Places** (every saved marker sorted by distance).
- **General todos**: Access tasks without a location from **Menu → Todos**, using the same dedicated New Todo flow and scribble-checklist interaction.
- **Offline-first & private**: Places, todos, profile, and settings live locally in Preferences DataStore (with Android Auto Backup for user data). Six outlined Lucide icons are bundled offline and 30 more are fetched on demand via Coil from jsDelivr ([Lucide license](app/src/main/assets/lucide-license.txt)).

## Architecture

One Gradle module (`:app`), organized by layer (**MVVM** + **domain use cases**):

```
com.klaudjoshkurta.hopwise
├── data/
│   ├── local/        Preferences DataStore settings source
│   ├── repository/   LocalMarkerRepository, DataStore repositories, FusedLocationRepository
│   └── telemetry/    Consent-aware Firebase Analytics & Crashlytics
├── domain/
│   ├── model/        SavedMarker, MarkerTodo, GeoPoint, UserProfile, ThemeMode, AppLanguage, PrivacyConsent, DataResult
│   ├── repository/   Repository interfaces
│   └── usecase/      Marker, todo, location, profile, settings, and privacy use cases
├── ui/
│   ├── app/, navigation/, common/, theme/
│   ├── home/         Map, Nearby (500 m) & Places sheet, Marker details & scribble checklist
│   ├── marker/       Two-step add/edit place flow & die-cut sticker renderer
│   ├── todo/         Dedicated New Todo screen & general Todos screen
│   └── about/, consent/, menu/, onboarding/, profile/, settings/
├── utils/            Avatars, walking directions, distance formatting
└── di/               Hilt modules (BindingsModule, DatabaseModule)
```

### Dependency rule: `ui → domain ← data`

- `domain` has no Android framework dependencies. `data` implements its repository interfaces, and `ui` talks only to `domain` use cases and models.
- Navigation uses type-safe Navigation 3 `@Serializable` `NavKey` routes (`HomeRoute`, `AddMarkerRoute`, `AddTodoRoute`, `GeneralTodosRoute`, `MenuRoute`, `ProfileRoute`, `SettingsRoute`, `AboutRoute`, `OnboardingRoute`).

## Local setup

Use JDK 17 and Android SDK 37.

Run `./gradlew testDebugUnitTest assembleDebug` (Windows PowerShell uses `.\gradlew.bat`).

Firebase needs `app/google-services.json` from the Firebase console; without it, the Firebase Gradle plugins are skipped automatically and the app builds and runs without Firebase.

## Map & credits

- **Map tiles**: [OpenFreeMap](https://openfreemap.org) (Positron & Dark), © OpenMapTiles, © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.
- **Icons**: [Lucide](https://lucide.dev) (ISC License).
- **Avatars**: Lorelei by Lisa Wischofsky via DiceBear (CC0 1.0).
- **Font**: Google Sans (SIL Open Font License 1.1).

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Navigation 3 · Coroutines & Flow · Hilt · Kotlinx Serialization · Preferences DataStore · Fused Location · MapLibre Compose · Coil 3 (SVG) · Firebase Analytics & Crashlytics (opt-in) · JUnit + kotlinx-coroutines-test

## Privacy

Hopwise has no accounts or ads, and uses your location only while the app is open. Anonymous usage statistics and crash reports are opt-in and off by default. See [PRIVACY.md](PRIVACY.md) or <https://tryhopwise.app/en/privacy>.

## License

Copyright © 2026 Klaudjo Shkurta. All rights reserved.

The source is public so it can be read and evaluated. It is **not** open source: you may not copy, modify, distribute or use it, commercially or personally, without written permission. See [LICENSE](LICENSE).
