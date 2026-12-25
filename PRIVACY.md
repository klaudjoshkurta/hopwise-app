# Hopwise privacy policy

The Hopwise privacy policy is published at **<https://tryhopwise.app/en/privacy>**
(Greek: <https://tryhopwise.app/gr/privacy>).

## Local places, todos, and profile

Your saved places (names, icons, colors, coordinates, and arrival reminder settings), location-based and general todos, profile name, avatar choice, and app settings are stored locally on your device in Android Preferences DataStore. Hopwise does not run user accounts or a cloud backend for your places or todos. If Android Auto Backup is enabled on your device, Android may back up this local preferences file to your personal Google Drive backup according to your system backup settings.

## Location, arrival reminders, and map

With your permission, Hopwise accesses your foreground location while the app is open to center the map, show nearby todos within 500 m, and save places at your current position. You can also place markers anywhere on the map by long-pressing or searching for an address without granting location access.

**Optional on-device arrival reminders:** If you explicitly turn on **Remind on arrival** for a saved place, Hopwise asks for notification permission and (after an in-app disclosure) background location permission. Background location is used solely on-device via Android geofencing to notify you when you arrive near a saved place that still has open todos, even when the app is closed. Your location is never sent to any Hopwise server, and geofences are automatically unregistered when all todos at that place are completed, the place is deleted, or you turn reminders off.

**Map tiles, place search, and assets:** Map tiles are fetched from OpenFreeMap, which receives your IP address and the geographic area currently visible on screen. When you search for a place or address, your search text and optional map-center coordinates are sent to Photon (`photon.komoot.io`) to return matching locations—your saved place names and todos are never sent. The icon picker fetches individual Lucide SVG icons from jsDelivr, and avatars are fetched from DiceBear; these requests include only the asset identifier and your IP address.

## Optional analytics and crash reports

Anonymous usage statistics (Google Analytics for Firebase) and crash reports (Firebase Crashlytics) are opt-in and disabled by default until you agree on the consent screen. Nothing is used for advertising, and you can change your choices anytime in **Settings → Privacy**.
