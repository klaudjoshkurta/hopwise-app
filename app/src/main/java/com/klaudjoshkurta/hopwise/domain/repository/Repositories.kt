package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

/*
 * Repository contracts. The data layer implements them; the rest of the app only sees these.
 *
 * Convention: `observe…` returns a cache-backed Flow that never fails, and `refresh…` fetches from
 * the network into the cache and reports the outcome as a DataResult.
 */

interface ArrivalsRepository {
    /** Cached arrivals for the stop, re-emitted whenever the cache changes. */
    fun observeArrivals(stopCode: String): Flow<Cached<List<Arrival>>>

    /** Fetches live arrivals (and, at most daily, the routes serving the stop) into the cache. */
    suspend fun refreshArrivals(stopCode: String): DataResult<Unit>
}

interface StopsRepository {
    fun observeStop(stopCode: String): Flow<Stop?>

    /** Fetches the stop's name and position if they aren't cached yet. */
    suspend fun refreshStopIfMissing(stopCode: String): DataResult<Unit>

    /** Stops near [point]: from the network when possible, otherwise from cached stops. */
    suspend fun getNearbyStops(point: GeoPoint): DataResult<NearbyStops>

    /**
     * Stops inside [bounds]. OASA only returns the nearest handful for one coordinate, so the
     * implementation looks up a few points in the rectangle (skipping ones looked up recently, and
     * pausing after failures) and returns everything cached inside it. [force] skips the pause.
     */
    suspend fun stopsInBounds(bounds: MapBounds, force: Boolean = false): StopsInBounds

    /** Cached stops whose names match the already-normalized [normalizedQuery]. */
    fun searchStops(query: String, limit: Int): Flow<List<Stop>>

    /** Ordered stops of a route (direction), from the cache. */
    fun observeRouteStops(routeCode: String): Flow<Cached<List<Stop>>>

    /** Fetches a route's stops; skipped if refreshed in the last day unless [force]. */
    suspend fun refreshRouteStops(routeCode: String, force: Boolean = false): DataResult<Unit>
}

interface LinesRepository {
    fun observeLines(): Flow<Cached<List<Line>>>

    /** Fetches all lines; skipped if refreshed in the last day unless [force]. */
    suspend fun refreshLines(force: Boolean = false): DataResult<Unit>

    fun searchLines(normalizedQuery: String, limit: Int): Flow<List<Line>>

    fun observeLineWithRoutes(lineCode: String): Flow<LineWithRoutes>

    /** Fetches a line's directions; skipped if refreshed in the last day unless [force]. */
    suspend fun refreshRoutes(lineCode: String, force: Boolean = false): DataResult<Unit>
}

interface FavoritesRepository {
    /** Favorite stops in the order they were added. */
    fun observeFavoriteStops(): Flow<List<Stop>>

    fun observeIsFavorite(stopCode: String): Flow<Boolean>

    /** Adds or removes the stop; returns true if it is now a favorite. */
    suspend fun toggleFavorite(stopCode: String): Boolean
}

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

/** Stops the user opened from search, newest first. Stored on the device only. */
interface RecentStopsRepository {
    val recentStopCodes: Flow<List<String>>

    /** Puts the stop first, dropping the oldest once there are more than [limit]. */
    suspend fun addRecentStop(stopCode: String, limit: Int)

    suspend fun clearRecentStops()
}

sealed interface TransitState {
    data object NotSynced : TransitState
    data object Syncing : TransitState
    data class Ready(val version: Int) : TransitState
    data class Failed(val error: com.klaudjoshkurta.hopwise.domain.model.DataError, val hasLocalData: Boolean) : TransitState
}

interface TransitSyncRepository {
    val state: kotlinx.coroutines.flow.StateFlow<TransitState>
    suspend fun sync(force: Boolean = false): DataResult<Unit>
}
