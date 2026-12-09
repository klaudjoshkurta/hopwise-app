package com.klaudjoshkurta.hopwise.testing

import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.StopDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import com.klaudjoshkurta.hopwise.data.remote.dto.ClosestStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.LineDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteForStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.StopNameDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * OASA in memory. getClosestStops answers with one stop exactly at the asked point (so each lookup
 * is countable and lands in the cache), or throws [failWith] to simulate an outage.
 */
class FakeOasaApi : OasaApi {
    var failWith: Exception? = null
    val closestStopsCalls = mutableListOf<Pair<Double, Double>>()

    override suspend fun getClosestStops(latitude: Double, longitude: Double): List<ClosestStopDto> {
        closestStopsCalls += latitude to longitude
        failWith?.let { throw it }
        return listOf(
            ClosestStopDto(
                stopCode = "stop@$latitude,$longitude",
                name = "Στάση",
                nameEnglish = "Stop",
                latitude = latitude.toString(),
                longitude = longitude.toString(),
            ),
        )
    }

    override suspend fun getStopArrivals(stopCode: String): List<ArrivalDto> = unused()
    override suspend fun getRoutesForStop(stopCode: String): List<RouteForStopDto> = unused()
    override suspend fun getStopNameAndXY(stopCode: String): List<StopNameDto> = unused()
    override suspend fun getLines(): List<LineDto> = unused()
    override suspend fun getRoutes(lineCode: String): List<RouteDto> = unused()
    override suspend fun getRouteStops(routeCode: String): List<RouteStopDto> = unused()

    companion object {
        fun offline() = IOException("offline")
    }
}

/** The stops table in memory, with the same search and bounds semantics as the Room queries. */
class FakeStopDao : StopDao {
    private val stops = MutableStateFlow<Map<String, StopEntity>>(emptyMap())

    val all: Collection<StopEntity> get() = stops.value.values

    override fun observe(code: String): Flow<StopEntity?> = stops.map { it[code] }
    override suspend fun get(code: String): StopEntity? = stops.value[code]
    override suspend fun upsert(stops: List<StopEntity>) {
        this.stops.value = this.stops.value + stops.associateBy { it.code }
    }

    override fun search(normalizedQuery: String, limit: Int): Flow<List<StopEntity>> = stops.map { all ->
        all.values.filter { normalizedQuery in it.searchKey }.sortedBy { it.nameGreek }.take(limit)
    }

    override suspend fun inBounds(minLat: Double, maxLat: Double, minLng: Double, maxLng: Double): List<StopEntity> =
        stops.value.values.filter { stop ->
            val lat = stop.latitude ?: return@filter false
            val lng = stop.longitude ?: return@filter false
            lat in minLat..maxLat && lng in minLng..maxLng
        }
}

class FakeRouteDao : RouteDao {
    override fun observeForLine(lineCode: String): Flow<List<RouteEntity>> = unused()
    override suspend fun deleteForLine(lineCode: String) = unused()
    override suspend fun upsert(routes: List<RouteEntity>) = unused()
    override fun observeStopsForRoute(routeCode: String): Flow<List<StopEntity>> = unused()
    override suspend fun deleteRouteStops(routeCode: String) = unused()
    override suspend fun insertRouteStops(routeStops: List<RouteStopEntity>) = unused()
}

class FakeSyncStateDao : SyncStateDao {
    private val states = MutableStateFlow<Map<String, Long>>(emptyMap())
    override fun observeLastSuccess(key: String): Flow<Long?> = states.map { it[key] }
    override suspend fun getLastSuccess(key: String): Long? = states.value[key]
    override suspend fun upsert(state: SyncStateEntity) {
        states.value = states.value + (state.key to state.lastSuccessMillis)
    }
}

private fun unused(): Nothing = throw UnsupportedOperationException("Not used by these tests")
