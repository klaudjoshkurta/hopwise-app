package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.mapper.stopEntity
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.testing.FakeOasaApi
import com.klaudjoshkurta.hopwise.testing.FakeRouteDao
import com.klaudjoshkurta.hopwise.testing.FakeStopDao
import com.klaudjoshkurta.hopwise.testing.FakeSyncStateDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineFirstStopsRepositoryTest {

    private val api = FakeOasaApi()
    private val stopDao = FakeStopDao()
    private var now = 1_000_000L
    private val repository = OfflineFirstStopsRepository(
        api = api,
        stopDao = stopDao,
        routeDao = FakeRouteDao(),
        syncStateDao = FakeSyncStateDao(),
        time = { now },
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    /** About 1.1 km by 1.8 km around Syntagma: more grid cells than one map move looks up. */
    private val syntagma = MapBounds(south = 37.970, west = 23.725, north = 37.980, east = 23.745)

    @Test
    fun `one map move makes at most six lookups and caches what they find`() = runTest {
        val result = repository.stopsInBounds(syntagma)

        assertEquals(6, api.closestStopsCalls.size)
        assertNull(result.error)
        assertTrue(result.stops.isNotEmpty())
        assertTrue(result.stops.all { it.code in stopDao.all.map { e -> e.code } })
    }

    @Test
    fun `cells already looked up are not asked for again`() = runTest {
        val cellCount = StopLookupGrid.cellsFor(syntagma).size
        repeat(10) { repository.stopsInBounds(syntagma) }
        assertEquals(cellCount, api.closestStopsCalls.size)
        assertEquals(cellCount, api.closestStopsCalls.toSet().size)

        repository.stopsInBounds(syntagma)
        assertEquals(cellCount, api.closestStopsCalls.size)
    }

    @Test
    fun `zoomed far out nothing is looked up and cached stops still show`() = runTest {
        stopDao.upsert(listOf(stopEntity("1", "Σύνταγμα", "Syntagma", 37.975, 23.735)))
        val greaterAthens = MapBounds(south = 37.90, west = 23.60, north = 38.05, east = 23.85)

        val result = repository.stopsInBounds(greaterAthens)

        assertEquals(0, api.closestStopsCalls.size)
        assertNull(result.error)
        assertEquals(listOf("1"), result.stops.map { it.code })
    }

    @Test
    fun `a failure is reported, pauses lookups, and keeps cached stops`() = runTest {
        stopDao.upsert(listOf(stopEntity("1", "Σύνταγμα", "Syntagma", 37.975, 23.735)))
        api.failWith = FakeOasaApi.offline()

        val first = repository.stopsInBounds(syntagma)
        assertEquals(DataError.Network, first.error)
        assertEquals(listOf("1"), first.stops.map { it.code })
        // The first failure pauses the rest of the round.
        assertEquals(1, api.closestStopsCalls.size)

        // Still paused: no new request, same error.
        val second = repository.stopsInBounds(syntagma)
        assertEquals(DataError.Network, second.error)
        assertEquals(1, api.closestStopsCalls.size)

        // Once the pause is over, lookups resume.
        now += 5_000L
        api.failWith = null
        val third = repository.stopsInBounds(syntagma)
        assertNull(third.error)
        assertEquals(1 + 6, api.closestStopsCalls.size)
    }

    @Test
    fun `force retries straight away during a pause`() = runTest {
        api.failWith = FakeOasaApi.offline()
        repository.stopsInBounds(syntagma)
        api.failWith = null

        val retried = repository.stopsInBounds(syntagma, force = true)

        assertNull(retried.error)
        assertEquals(1 + 6, api.closestStopsCalls.size)
    }

    @Test
    fun `nearby stops fall back to cached ones when offline`() = runTest {
        stopDao.upsert(
            listOf(
                stopEntity("near", "Κοντά", "Near", 37.9755, 23.7348),
                stopEntity("far", "Μακριά", "Far", 38.10, 23.90),
            ),
        )
        api.failWith = FakeOasaApi.offline()

        val result = repository.getNearbyStops(GeoPoint(37.9755, 23.7350))

        result as DataResult.Success
        assertTrue(result.data.isFromCache)
        assertEquals(listOf("near"), result.data.stops.map { it.stop.code })
    }

    @Test
    fun `nearby stops come from the network and are cached`() = runTest {
        val result = repository.getNearbyStops(GeoPoint(37.9755, 23.7350))

        result as DataResult.Success
        assertEquals(false, result.data.isFromCache)
        assertEquals(1, stopDao.all.size)
    }
}
