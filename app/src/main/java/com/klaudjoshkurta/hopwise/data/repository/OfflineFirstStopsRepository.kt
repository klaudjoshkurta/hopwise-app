package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.StopDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.mapper.toRouteStopEntities
import com.klaudjoshkurta.hopwise.data.mapper.toStopEntity
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.di.Dispatcher
import com.klaudjoshkurta.hopwise.di.HopwiseDispatchers.IO
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlin.math.roundToInt

@Singleton
class OfflineFirstStopsRepository @Inject constructor(
    private val api: OasaApi,
    private val stopDao: StopDao,
    private val routeDao: RouteDao,
    private val syncStateDao: SyncStateDao,
    private val time: TimeProvider,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : StopsRepository {

    private val throttle = StopLookupThrottle(time)

    override fun observeStop(stopCode: String): Flow<Stop?> =
        stopDao.observe(stopCode).map { it?.toDomain() }

    override suspend fun refreshStopIfMissing(stopCode: String): DataResult<Unit> = withContext(ioDispatcher) {
        if (stopDao.get(stopCode)?.latitude != null) return@withContext UNIT_SUCCESS
        when (val result = safeApiCall { api.getStopNameAndXY(stopCode) }) {
            is DataResult.Failure -> result
            is DataResult.Success -> {
                result.data.firstNotNullOfOrNull { it.toEntity(stopCode) }?.let { stopDao.upsert(listOf(it)) }
                UNIT_SUCCESS
            }
        }
    }

    override suspend fun getNearbyStops(point: GeoPoint): DataResult<NearbyStops> = withContext(ioDispatcher) {
        when (val result = safeApiCall { api.getClosestStops(point.latitude, point.longitude) }) {
            is DataResult.Success -> {
                val entities = result.data.mapNotNull { it.toEntity() }
                stopDao.upsert(entities)
                DataResult.Success(NearbyStops(entities.map { it.toDomain() }.withDistanceFrom(point), isFromCache = false))
            }
            is DataResult.Failure -> {
                // Offline fallback: nearest stops we've cached before, within a small box around the user.
                val cached = cachedStopsAround(point)
                if (cached.isEmpty() || result.error != DataError.Network) result
                else DataResult.Success(NearbyStops(cached, isFromCache = true))
            }
        }
    }

    override suspend fun stopsInBounds(bounds: MapBounds, force: Boolean): StopsInBounds = withContext(ioDispatcher) {
        if (force) throttle.resume()
        val error = when {
            // Zoomed far out the map shows clusters: draw them from the cache, don't look anything up.
            bounds.heightMeters() > MAX_LOOKUP_HEIGHT_METERS -> null
            throttle.isPaused() -> throttle.lastError
            else -> lookUpMissingCells(bounds)
        }
        StopsInBounds(stopsInside(bounds), error)
    }

    /**
     * getClosestStops returns only the nearest 20 stops (about 300 m), so the visible area is
     * covered by grid cells, each looked up once. Cells looked up recently are skipped; the rest
     * are capped at [MAX_CELLS_PER_LOOKUP], nearest the centre first. Returns the first error.
     */
    private suspend fun lookUpMissingCells(bounds: MapBounds): DataError? {
        val cells = throttle.cellsToFetch(StopLookupGrid.cellsFor(bounds)).take(MAX_CELLS_PER_LOOKUP)
        if (cells.isEmpty()) return null
        val gate = Semaphore(MAX_CONCURRENT_STOP_LOOKUPS)
        val errors = coroutineScope {
            cells.map { cell ->
                async {
                    gate.withPermit {
                        // An earlier cell failed while this one waited: don't pile on.
                        if (throttle.isPaused()) return@withPermit throttle.lastError
                        val center = cell.center
                        when (val result = safeApiCall { api.getClosestStops(center.latitude, center.longitude) }) {
                            is DataResult.Success -> {
                                val entities = result.data.mapNotNull { it.toEntity() }.distinctBy { it.code }
                                if (entities.isNotEmpty()) stopDao.upsert(entities)
                                throttle.onSuccess(cell)
                                null
                            }
                            is DataResult.Failure -> {
                                throttle.onFailure(result.error)
                                result.error
                            }
                        }
                    }
                }
            }.awaitAll()
        }
        return errors.firstNotNullOfOrNull { it }
    }

    private suspend fun stopsInside(bounds: MapBounds): List<Stop> =
        stopDao.inBounds(bounds.south, bounds.north, bounds.west, bounds.east)
            .map { it.toDomain() }
            .filter { it.location != null }

    private fun MapBounds.heightMeters(): Double = (north - south) * METERS_PER_DEGREE

    private suspend fun cachedStopsAround(point: GeoPoint): List<NearbyStop> {
        val latDelta = NEARBY_RADIUS_METERS / METERS_PER_DEGREE
        val lngDelta = latDelta / cos(Math.toRadians(point.latitude))
        return stopDao.inBounds(
            point.latitude - latDelta, point.latitude + latDelta,
            point.longitude - lngDelta, point.longitude + lngDelta,
        ).map { it.toDomain() }.withDistanceFrom(point)
    }

    private fun List<Stop>.withDistanceFrom(point: GeoPoint): List<NearbyStop> =
        map { stop -> NearbyStop(stop, stop.location?.distanceTo(point)?.roundToInt() ?: Int.MAX_VALUE) }
            .sortedBy { it.distanceMeters }
            .take(MAX_NEARBY)

    override fun searchStops(normalizedQuery: String, limit: Int): Flow<List<Stop>> =
        stopDao.search(normalizedQuery, limit).map { list -> list.map { it.toDomain() } }

    override fun observeRouteStops(routeCode: String): Flow<Cached<List<Stop>>> =
        combine(
            routeDao.observeStopsForRoute(routeCode),
            syncStateDao.observeLastSuccess(SyncKeys.routeStops(routeCode)),
        ) { stops, lastUpdated -> Cached(stops.map { it.toDomain() }, lastUpdated) }

    override suspend fun refreshRouteStops(routeCode: String, force: Boolean): DataResult<Unit> =
        withContext(ioDispatcher) {
            val key = SyncKeys.routeStops(routeCode)
            if (!force && syncStateDao.isFresh(key, STATIC_DATA_MAX_AGE, time)) return@withContext UNIT_SUCCESS
            when (val result = safeApiCall { api.getRouteStops(routeCode) }) {
                is DataResult.Failure -> result
                is DataResult.Success -> {
                    stopDao.upsert(result.data.mapNotNull { it.toStopEntity() }.distinctBy { it.code })
                    routeDao.replaceRouteStops(routeCode, result.data.toRouteStopEntities(routeCode))
                    syncStateDao.markSuccess(key, time)
                    UNIT_SUCCESS
                }
            }
        }

    private companion object {
        const val NEARBY_RADIUS_METERS = 1_000.0
        const val METERS_PER_DEGREE = 111_320.0
        const val MAX_NEARBY = 20
        /** At most this many getClosestStops calls per map move, and this many at once. */
        const val MAX_CELLS_PER_LOOKUP = 6
        const val MAX_CONCURRENT_STOP_LOOKUPS = 2

        /** About zoom 13 on a phone: past this the map shows clusters from the cache only. */
        const val MAX_LOOKUP_HEIGHT_METERS = 6_000.0
    }
}
