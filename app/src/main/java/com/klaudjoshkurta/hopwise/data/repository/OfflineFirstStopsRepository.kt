package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.StopDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.di.Dispatcher
import com.klaudjoshkurta.hopwise.di.HopwiseDispatchers.IO
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.TransitSyncRepository
import com.klaudjoshkurta.hopwise.utils.SearchNormalizer
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class OfflineFirstStopsRepository @Inject constructor(
    private val sync: TransitSyncRepository,
    private val stopDao: StopDao,
    private val routeDao: RouteDao,
    private val syncStateDao: SyncStateDao,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : StopsRepository {

    override fun observeStop(stopCode: String): Flow<Stop?> =
        stopDao.observe(stopCode).map { it?.toDomain() }

    override suspend fun refreshStopIfMissing(stopCode: String): DataResult<Unit> = sync.sync()

    override suspend fun getNearbyStops(point: GeoPoint): DataResult<NearbyStops> = withContext(ioDispatcher) {
        DataResult.Success(NearbyStops(cachedStopsAround(point), isFromCache = false))
    }

    override suspend fun stopsInBounds(bounds: MapBounds, force: Boolean): StopsInBounds =
        withContext(ioDispatcher) { StopsInBounds(stopsInside(bounds)) }

    private suspend fun stopsInside(bounds: MapBounds): List<Stop> =
        stopDao.inBounds(bounds.south, bounds.north, bounds.west, bounds.east)
            .map { it.toDomain() }
            .filter { it.location != null }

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
            .filter { it.distanceMeters <= NEARBY_RADIUS_METERS }
            .sortedBy { it.distanceMeters }
            .take(MAX_NEARBY)

    override fun searchStops(query: String, limit: Int): Flow<List<Stop>> =
        stopDao.search(
            escapeLike(SearchNormalizer.normalize(query).ifEmpty { query }),
            escapeLike(SearchNormalizer.stripAccents(query).trim().replace(Regex("\\s+"), " ")),
            limit,
        ).map { list -> list.map { it.toDomain() } }

    override fun observeRouteStops(routeCode: String): Flow<Cached<List<Stop>>> =
        combine(
            routeDao.observeStopsForRoute(routeCode),
            syncStateDao.observeLastSuccess(SyncKeys.LINES),
        ) { stops, lastUpdated -> Cached(stops.map { it.toDomain() }, lastUpdated) }

    override suspend fun refreshRouteStops(routeCode: String, force: Boolean): DataResult<Unit> =
        sync.sync(force)

    private companion object {
        const val NEARBY_RADIUS_METERS = 1_000.0
        const val METERS_PER_DEGREE = 111_320.0
        const val MAX_NEARBY = 20
    }
}

internal fun escapeLike(text: String) = text.replace("!", "!!").replace("%", "!%").replace("_", "!_")
