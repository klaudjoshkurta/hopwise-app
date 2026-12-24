package com.klaudjoshkurta.hopwise.testing

import com.klaudjoshkurta.hopwise.domain.model.AlertAction
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopAmenity
import com.klaudjoshkurta.hopwise.domain.model.StopCommunityInfo
import com.klaudjoshkurta.hopwise.domain.model.StopIssue
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.model.Timetable
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.RecentStopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.ScheduledDeparturesRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopCommunityRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.utils.SearchNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** Stops in memory. Search matches the way the database does: a substring of the search key. */
class FakeStopsRepository(stops: List<Stop> = emptyList()) : StopsRepository {
    val stops = MutableStateFlow(stops)

    /** What [stopsInBounds] answers, and every call made to it as (bounds, force). */
    var stopsInBoundsResult = StopsInBounds(emptyList())
    val stopsInBoundsCalls = mutableListOf<Pair<MapBounds, Boolean>>()

    override fun observeStop(stopCode: String): Flow<Stop?> = stops.map { all -> all.find { it.code == stopCode } }
    override suspend fun refreshStopIfMissing(stopCode: String): DataResult<Unit> = DataResult.Success(Unit)
    var nearbyResult: DataResult<NearbyStops> = DataResult.Failure(DataError.LocationUnavailable)
    override suspend fun getNearbyStops(point: GeoPoint) = nearbyResult

    override suspend fun stopsInBounds(bounds: MapBounds, force: Boolean): StopsInBounds {
        stopsInBoundsCalls += bounds to force
        return stopsInBoundsResult
    }

    override fun searchStops(query: String, limit: Int): Flow<List<Stop>> = stops.map { all ->
        all.filter { SearchNormalizer.normalize(query) in SearchNormalizer.searchKey(it.nameGreek, it.nameEnglish, it.code) }.take(limit)
    }

    override fun observeRouteStops(routeCode: String): Flow<Cached<List<Stop>>> = emptyFlow()
    override suspend fun refreshRouteStops(routeCode: String, force: Boolean): DataResult<Unit> = DataResult.Success(Unit)
}

class FakeLinesRepository(lines: List<Line> = emptyList()) : LinesRepository {
    val lines = MutableStateFlow(lines)
    var refreshResult: DataResult<Unit> = DataResult.Success(Unit)

    override fun observeLines(): Flow<Cached<List<Line>>> = lines.map { Cached(it, null) }
    override suspend fun refreshLines(force: Boolean): DataResult<Unit> = refreshResult
    override fun searchLines(normalizedQuery: String, limit: Int): Flow<List<Line>> = lines.map { all ->
        all.filter {
            normalizedQuery in SearchNormalizer.searchKey(it.nameGreek, it.nameEnglish) ||
                SearchNormalizer.normalizeLineId(it.id).contains(normalizedQuery)
        }.take(limit)
    }

    override fun observeLineWithRoutes(lineCode: String): Flow<LineWithRoutes> = emptyFlow()
    override suspend fun refreshRoutes(lineCode: String, force: Boolean): DataResult<Unit> = DataResult.Success(Unit)
}

class FakeRecentStopsRepository : RecentStopsRepository {
    override val recentStopCodes = MutableStateFlow<List<String>>(emptyList())
    override suspend fun addRecentStop(stopCode: String, limit: Int) {
        recentStopCodes.value = (listOf(stopCode) + recentStopCodes.value.minus(stopCode)).take(limit)
    }
    override suspend fun clearRecentStops() {
        recentStopCodes.value = emptyList()
    }
}

class FakeFavoritesRepository : FavoritesRepository {
    val favorites = MutableStateFlow<List<Stop>>(emptyList())
    override fun observeFavoriteStops(): Flow<List<Stop>> = favorites
    override fun observeIsFavorite(stopCode: String): Flow<Boolean> = favorites.map { all -> all.any { it.code == stopCode } }
    override suspend fun toggleFavorite(stopCode: String): Boolean = false
}

class FakeArrivalsRepository : ArrivalsRepository {
    val arrivalsByStop = MutableStateFlow<Map<String, Cached<List<Arrival>>>>(emptyMap())
    var refreshResult: DataResult<Unit> = DataResult.Success(Unit)

    override fun observeArrivals(stopCode: String): Flow<Cached<List<Arrival>>> =
        arrivalsByStop.map { it[stopCode] ?: Cached(emptyList(), null) }

    override suspend fun refreshArrivals(stopCode: String): DataResult<Unit> = refreshResult
}

class FakeScheduledDeparturesRepository : ScheduledDeparturesRepository {
    var result: DataResult<Timetable> = DataResult.Success(Timetable(emptyList(), emptySet(), null))
    override suspend fun getScheduledDepartures(stopCode: String, limit: Int): DataResult<Timetable> = result
}

class FakeStopCommunityRepository : StopCommunityRepository {
    val infoByStop = MutableStateFlow<Map<String, StopCommunityInfo>>(emptyMap())
    var refreshCalls = 0
    var onRefresh: suspend (String) -> DataResult<Unit> = { DataResult.Success(Unit) }
    var onVote: suspend (String, StopAmenity, Boolean) -> DataResult<StopCommunityInfo> = { _, _, _ ->
        DataResult.Failure(DataError.Unknown("Not stubbed"))
    }
    var onSubmitIssue: suspend (String, StopIssue) -> DataResult<StopCommunityInfo> = { _, _ ->
        DataResult.Failure(DataError.Unknown("Not stubbed"))
    }
    var onReact: suspend (String, String, AlertAction) -> DataResult<StopCommunityInfo> = { _, _, _ ->
        DataResult.Failure(DataError.Unknown("Not stubbed"))
    }

    fun setInfo(info: StopCommunityInfo) {
        infoByStop.update { it + (info.stopCode to info) }
    }

    override fun observeStopCommunityInfo(stopCode: String): Flow<StopCommunityInfo?> =
        infoByStop.map { it[stopCode] }.distinctUntilChanged()

    override suspend fun refreshStopCommunityInfo(stopCode: String): DataResult<Unit> {
        refreshCalls++
        return onRefresh(stopCode)
    }

    override suspend fun voteAmenity(
        stopCode: String,
        amenity: StopAmenity,
        value: Boolean,
    ): DataResult<StopCommunityInfo> = onVote(stopCode, amenity, value).also { result ->
        if (result is DataResult.Success) setInfo(result.data)
    }

    override suspend fun submitLiveReport(
        stopCode: String,
        issue: StopIssue,
    ): DataResult<StopCommunityInfo> = onSubmitIssue(stopCode, issue).also { result ->
        if (result is DataResult.Success) setInfo(result.data)
    }

    override suspend fun reactToLiveReport(
        stopCode: String,
        reportId: String,
        action: AlertAction,
    ): DataResult<StopCommunityInfo> = onReact(stopCode, reportId, action).also { result ->
        if (result is DataResult.Success) setInfo(result.data)
    }
}

class FakeLocationRepository : LocationRepository {
    var locationResult: DataResult<GeoPoint> = DataResult.Failure(DataError.LocationPermissionMissing)
    override suspend fun currentLocation() = locationResult
    override fun locationUpdates(): Flow<GeoPoint> = emptyFlow()
}

/** Records what would have been sent, honouring consent like the real implementation. */
class FakeTelemetry : Telemetry {
    var consent: PrivacyConsent? = null
    val events = mutableListOf<TelemetryEvent>()
    val screens = mutableListOf<TelemetryScreen>()
    private val usageStatistics get() = consent?.takeIf { it.isCurrent }?.usageStatistics == true

    override fun applyConsent(consent: PrivacyConsent?) {
        this.consent = consent
    }
    override fun logEvent(event: TelemetryEvent) {
        if (usageStatistics) events += event
    }
    override fun logScreenView(screen: TelemetryScreen) {
        if (usageStatistics) screens += screen
    }
    override suspend fun appInstanceId(): String? = if (usageStatistics) "test-instance-id" else null
}

class FakeConsentRepository : ConsentRepository {
    override val consent = MutableStateFlow<PrivacyConsent?>(null)
    override suspend fun saveConsent(consent: PrivacyConsent) {
        this.consent.value = consent
    }
}

class FakeProfileRepository : ProfileRepository {
    override val profile = MutableStateFlow<UserProfile?>(null)
    override suspend fun saveProfile(profile: UserProfile) {
        this.profile.value = profile
    }
}
