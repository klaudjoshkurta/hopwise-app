package com.klaudjoshkurta.hopwise.testing

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/*
 * In-memory fakes of the domain repositories. Tests build *real* use cases on top of these,
 * which exercises more real code than mocking each use case would.
 */

val NOW = 1_800_000_000_000L

fun stop(code: String, greek: String = "ΣΤΑΣΗ $code", english: String? = "STOP $code", location: GeoPoint? = null) =
    Stop(code, greek, english, location)

fun arrival(minutes: Int, lineId: String? = "040", routeCode: String = "2045", vehicle: String = "v$minutes") =
    Arrival(routeCode, vehicle, minutes, lineCode = "815", lineId = lineId, routeNameGreek = "ΠΕΙΡΑΙΑΣ", routeNameEnglish = "PIRAEUS")

class FakeArrivalsRepository : ArrivalsRepository {
    val arrivals = MutableStateFlow<Map<String, Cached<List<Arrival>>>>(emptyMap())
    var nextRefreshResults = ArrayDeque<DataResult<Unit>>()
    var defaultRefreshResult: DataResult<Unit> = DataResult.Success(Unit)
    val refreshedStops = mutableListOf<String>()

    /** When set, a successful refresh writes these arrivals into the "cache", like the real repo. */
    var onSuccessArrivals: Map<String, List<Arrival>> = emptyMap()

    override fun observeArrivals(stopCode: String): Flow<Cached<List<Arrival>>> =
        arrivals.map { it[stopCode] ?: Cached(emptyList(), null) }

    override suspend fun refreshArrivals(stopCode: String): DataResult<Unit> {
        refreshedStops += stopCode
        val result = nextRefreshResults.removeFirstOrNull() ?: defaultRefreshResult
        if (result is DataResult.Success) {
            val data = onSuccessArrivals[stopCode] ?: arrivals.value[stopCode]?.data ?: emptyList()
            arrivals.value = arrivals.value + (stopCode to Cached(data, NOW))
        }
        return result
    }

    fun setCached(stopCode: String, list: List<Arrival>, lastUpdated: Long? = NOW) {
        arrivals.value = arrivals.value + (stopCode to Cached(list, lastUpdated))
    }
}

class FakeStopsRepository : StopsRepository {
    val stops = MutableStateFlow<Map<String, Stop>>(emptyMap())
    val routeStops = MutableStateFlow<Map<String, Cached<List<Stop>>>>(emptyMap())
    var nearbyResult: DataResult<NearbyStops> = DataResult.Success(NearbyStops(emptyList(), false))
    var routeStopsRefreshResult: DataResult<Unit> = DataResult.Success(Unit)
    var lastNearbyPoint: GeoPoint? = null

    override fun observeStop(stopCode: String): Flow<Stop?> = stops.map { it[stopCode] }
    override suspend fun refreshStopIfMissing(stopCode: String): DataResult<Unit> = DataResult.Success(Unit)
    override suspend fun getNearbyStops(point: GeoPoint): DataResult<NearbyStops> {
        lastNearbyPoint = point
        nearbyRequestCount++
        return nearbyResult
    }

    override fun searchStops(normalizedQuery: String, limit: Int): Flow<List<Stop>> = stops.map { all ->
        all.values.filter { SearchNormalizer.searchKey(it.nameGreek, it.nameEnglish, it.code).contains(normalizedQuery) }.take(limit)
    }

    override fun observeRouteStops(routeCode: String): Flow<Cached<List<Stop>>> =
        routeStops.map { it[routeCode] ?: Cached(emptyList(), null) }

    override suspend fun refreshRouteStops(routeCode: String, force: Boolean): DataResult<Unit> = routeStopsRefreshResult

    var nearbyRequestCount = 0

    override suspend fun getCachedStopsNear(point: GeoPoint, radiusMeters: Double): List<Stop> =
        stops.value.values.filter { stop -> stop.location?.let { it.distanceTo(point) <= radiusMeters } == true }
            .sortedBy { it.location!!.distanceTo(point) }
}

class FakeLinesRepository : LinesRepository {
    val lines = MutableStateFlow(Cached<List<Line>>(emptyList(), null))
    val routes = MutableStateFlow<Map<String, List<Route>>>(emptyMap())
    var refreshResult: DataResult<Unit> = DataResult.Success(Unit)
    var routesRefreshResult: DataResult<Unit> = DataResult.Success(Unit)
    var linesAfterRefresh: List<Line>? = null
    var refreshCount = 0

    override fun observeLines(): Flow<Cached<List<Line>>> = lines
    override suspend fun refreshLines(force: Boolean): DataResult<Unit> {
        refreshCount++
        if (refreshResult is DataResult.Success) linesAfterRefresh?.let { lines.value = Cached(it, NOW) }
        return refreshResult
    }

    override fun searchLines(normalizedQuery: String, limit: Int): Flow<List<Line>> = lines.map { cached ->
        cached.data.filter {
            SearchNormalizer.searchKey(it.id, SearchNormalizer.normalizeLineId(it.id), it.nameGreek, it.nameEnglish)
                .contains(normalizedQuery)
        }.take(limit)
    }

    override fun observeLineWithRoutes(lineCode: String): Flow<LineWithRoutes> =
        routes.map { all -> LineWithRoutes(lines.value.data.find { it.code == lineCode }, all[lineCode].orEmpty(), NOW) }

    override suspend fun refreshRoutes(lineCode: String, force: Boolean): DataResult<Unit> = routesRefreshResult
}

class FakeFavoritesRepository(initial: List<Stop> = emptyList()) : FavoritesRepository {
    val favorites = MutableStateFlow(initial)
    override fun observeFavoriteStops(): Flow<List<Stop>> = favorites
    override fun observeIsFavorite(stopCode: String): Flow<Boolean> = favorites.map { list -> list.any { it.code == stopCode } }
    override suspend fun toggleFavorite(stopCode: String): Boolean {
        val current = favorites.value
        return if (current.any { it.code == stopCode }) {
            favorites.value = current.filterNot { it.code == stopCode }
            false
        } else {
            favorites.value = current + stop(stopCode)
            true
        }
    }
}

class FakeLocationRepository(var result: DataResult<GeoPoint> = DataResult.Success(GeoPoint(37.9755, 23.7348))) : LocationRepository {
    override suspend fun currentLocation(): DataResult<GeoPoint> = result
}

class FakeSettingsRepository : SettingsRepository {
    override val language = MutableStateFlow(AppLanguage.SYSTEM)
    override suspend fun setLanguage(language: AppLanguage) {
        this.language.value = language
    }
}
