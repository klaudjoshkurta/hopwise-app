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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

class OfflineFirstStopsRepository @Inject constructor(
    private val api: OasaApi,
    private val stopDao: StopDao,
    private val routeDao: RouteDao,
    private val syncStateDao: SyncStateDao,
    private val time: TimeProvider,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : StopsRepository {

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

    override suspend fun stopsInBounds(bounds: MapBounds): DataResult<List<Stop>> = withContext(ioDispatcher) {
        // getClosestStops returns only the nearest 20, about 300 m. Sample the viewport so the
        // pins cover what is on screen, then keep anything already cached inside it.
        val gate = Semaphore(MAX_CONCURRENT_STOP_LOOKUPS)
        val fetched = coroutineScope {
            samplePoints(bounds).map { point ->
                async {
                    gate.withPermit {
                        safeApiCall { api.getClosestStops(point.latitude, point.longitude) }
                    }
                }
            }.awaitAll()
        }
        val entities = fetched
            .mapNotNull { (it as? DataResult.Success)?.data }
            .flatten()
            .mapNotNull { it.toEntity() }
            .distinctBy { it.code }
        if (entities.isNotEmpty()) stopDao.upsert(entities)

        val stops = stopsInside(bounds)
        when {
            stops.isNotEmpty() -> DataResult.Success(stops)
            fetched.all { it is DataResult.Failure } ->
                fetched.first { it is DataResult.Failure } as DataResult.Failure
            else -> DataResult.Success(emptyList())
        }
    }

    private suspend fun stopsInside(bounds: MapBounds): List<Stop> =
        stopDao.inBounds(bounds.south, bounds.north, bounds.west, bounds.east)
            .map { it.toDomain() }
            .filter { it.location != null }

    /**
     * Centers of a grid over [bounds]. At most [MAX_STOP_SAMPLES] points, spread so a zoomed-out
     * view still gets a stop lookup in each part of the screen.
     */
    private fun samplePoints(bounds: MapBounds): List<GeoPoint> {
        val midLat = (bounds.south + bounds.north) / 2
        val heightMeters = (bounds.north - bounds.south).coerceAtLeast(1.0) * METERS_PER_DEGREE
        val widthMeters = (bounds.east - bounds.west).coerceAtLeast(1.0) *
            METERS_PER_DEGREE * cos(Math.toRadians(midLat))
        val aspect = widthMeters / heightMeters
        var rows = 1
        var cols = 1
        var bestFit = Double.MAX_VALUE
        for (row in 1..MAX_STOP_SAMPLES) {
            for (col in 1..MAX_STOP_SAMPLES) {
                if (row * col > MAX_STOP_SAMPLES) continue
                val fit = abs(col.toDouble() / row - aspect)
                if (fit < bestFit) {
                    bestFit = fit
                    rows = row
                    cols = col
                }
            }
        }
        val latStep = (bounds.north - bounds.south) / rows
        val lngStep = (bounds.east - bounds.west) / cols
        return buildList {
            for (row in 0 until rows) {
                for (col in 0 until cols) {
                    add(
                        GeoPoint(
                            latitude = bounds.south + latStep * (row + 0.5),
                            longitude = bounds.west + lngStep * (col + 0.5),
                        ),
                    )
                }
            }
        }
    }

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
        const val MAX_STOP_SAMPLES = 9
        const val MAX_CONCURRENT_STOP_LOOKUPS = 4
    }
}
