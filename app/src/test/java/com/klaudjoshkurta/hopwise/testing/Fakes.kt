package com.klaudjoshkurta.hopwise.testing

import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.StopDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** The stops table in memory, with the same search and bounds semantics as the Room queries. */
class FakeStopDao : StopDao {
    private val stops = MutableStateFlow<Map<String, StopEntity>>(emptyMap())

    val all: Collection<StopEntity> get() = stops.value.values

    override fun observe(code: String): Flow<StopEntity?> = stops.map { it[code] }
    override suspend fun get(code: String): StopEntity? = stops.value[code]
    override suspend fun upsert(stops: List<StopEntity>) {
        this.stops.value = this.stops.value + stops.associateBy { it.code }
    }

    override fun search(normalizedQuery: String, folded: String, limit: Int): Flow<List<StopEntity>> = stops.map { all ->
        all.values.filter { normalizedQuery in it.searchKey || folded in it.nameSearch }.sortedBy { it.nameGreek }.take(limit)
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
    override suspend fun upsert(routes: List<RouteEntity>) = unused()
    override fun observeStopsForRoute(routeCode: String): Flow<List<StopEntity>> = unused()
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
