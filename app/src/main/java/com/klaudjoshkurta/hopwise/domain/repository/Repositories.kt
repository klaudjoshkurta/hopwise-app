package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val language: Flow<AppLanguage>

    suspend fun setLanguage(language: AppLanguage)

    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}

/** The user's privacy choices (usage statistics and crash reports), stored on the device. */
interface ConsentRepository {
    /** Null until the consent screen has been answered once. */
    val consent: Flow<PrivacyConsent?>

    suspend fun saveConsent(consent: PrivacyConsent)
}

/**
 * Usage statistics and crash reporting, behind an interface so the domain never touches Firebase.
 * Implementations must send nothing unless [applyConsent] was given a current consent that allows it.
 */
interface Telemetry {
    /** Turns collection on or off to match [consent]; null (or an outdated consent) means all off. */
    fun applyConsent(consent: PrivacyConsent?)

    fun logEvent(event: TelemetryEvent)

    fun logScreenView(screen: TelemetryScreen)

    /** The anonymous Analytics app instance ID, or null when usage statistics are off or unavailable. */
    suspend fun appInstanceId(): String?
}

/** The local-only user profile. */
interface ProfileRepository {
    val profile: Flow<UserProfile?>

    suspend fun saveProfile(profile: UserProfile)
}

/** The device's location, behind an interface so the domain never touches Android location APIs. */
interface LocationRepository {
    suspend fun currentLocation(): DataResult<GeoPoint>

    /** Live location while collected. Emits nothing if location permission is missing. */
    fun locationUpdates(): Flow<GeoPoint>
}

/** Wall-clock time, injectable so tests can control "now". */
fun interface TimeProvider {
    fun nowMillis(): Long
}
