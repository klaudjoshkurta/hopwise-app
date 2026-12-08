package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopEntity
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer
import com.klaudjoshkurta.hopwise.testing.NOW
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class LinesRepositoryTest : RepositoryTestBase() {

    private fun repository() = OfflineFirstLinesRepository(
        api, db.lineDao(), db.routeDao(), db.syncStateDao(), time, UnconfinedTestDispatcher(),
    )

    @Test
    fun `lines are cached and refreshed at most daily`() = runTest {
        val repo = repository()
        enqueueFixture("lines.json")
        assertEquals(DataResult.Success(Unit), repo.refreshLines())
        assertEquals(3, repo.observeLines().first().data.size)

        now += 2 * 60 * 60 * 1000L
        assertEquals(DataResult.Success(Unit), repo.refreshLines())
        assertEquals("fresh cache: no request", 1, server.requestCount)

        enqueueFixture("lines.json")
        repo.refreshLines(force = true)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `offline refresh keeps cached lines`() = runTest {
        val repo = repository()
        enqueueFixture("lines.json")
        repo.refreshLines()
        server.close() // nothing listening any more → IOException
        now += 2 * 24 * 60 * 60 * 1000L
        assertEquals(DataResult.Failure(DataError.Network), repo.refreshLines())
        val cached = repo.observeLines().first()
        assertEquals(3, cached.data.size)
        assertEquals(NOW, cached.lastUpdatedMillis)
    }

    @Test
    fun `cached lines are searchable offline by Greek, Latin and lookalike ids`() = runTest {
        val repo = repository()
        enqueueFixture("lines.json")
        repo.refreshLines()
        fun search(q: String) = repo.searchLines(SearchNormalizer.normalize(q), 10)
        assertEquals(listOf("040"), search("syntagma").first().map { it.id })
        assertEquals(listOf("Α1"), search("a1").first().map { it.id })
        assertEquals(listOf("Α1"), search("Κηφισιά").first().map { it.id })
    }

    @Test
    fun `routes of a line are replaced on refresh`() = runTest {
        val repo = repository()
        enqueueFixture("lines.json")
        repo.refreshLines()
        enqueueFixture("line_routes_815.json")
        repo.refreshRoutes("815")
        val line = repo.observeLineWithRoutes("815").first()
        assertEquals("040", line.line?.id)
        assertEquals(listOf("2045", "2047"), line.routes.map { it.code })
        assertEquals(NOW, line.lastUpdatedMillis)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StopsRepositoryTest : RepositoryTestBase() {

    private fun repository() = OfflineFirstStopsRepository(
        api, db.stopDao(), db.routeDao(), db.syncStateDao(), time, UnconfinedTestDispatcher(),
    )

    private val syntagma = GeoPoint(37.9755, 23.7348)

    @Test
    fun `route stops are stored in order and their stops become searchable`() = runTest {
        val repo = repository()
        enqueueFixture("route_stops_2045.json")
        repo.refreshRouteStops("2045")
        val stops = repo.observeRouteStops("2045").first()
        assertEquals(listOf("10001", "10002", "400075"), stops.data.map { it.code })
        assertEquals(listOf("10002"), repo.searchStops(SearchNormalizer.normalize("faliro"), 10).first().map { it.code })
    }

    @Test
    fun `nearby stops come from the network and are sorted by distance`() = runTest {
        enqueueFixture("closest_stops.json")
        val result = repository().getNearbyStops(syntagma) as DataResult.Success
        assertFalse(result.data.isFromCache)
        assertEquals(listOf("400075", "60010"), result.data.stops.map { it.stop.code })
        assertTrue(result.data.stops[0].distanceMeters < result.data.stops[1].distanceMeters)
        val request = server.takeRequest()
        assertEquals("37.9755", request.url.queryParameter("p1"))
        assertEquals("23.7348", request.url.queryParameter("p2"))
    }

    @Test
    fun `offline nearby falls back to cached stops`() = runTest {
        val repo = repository()
        enqueueFixture("closest_stops.json")
        repo.getNearbyStops(syntagma)
        server.close()
        val result = repo.getNearbyStops(syntagma) as DataResult.Success
        assertTrue(result.data.isFromCache)
        assertEquals("400075", result.data.stops.first().stop.code)
    }

    @Test
    fun `cached stops near a point stay within the radius, nearest first`() = runTest {
        val repo = repository()
        enqueueFixture("closest_stops.json")
        repo.getNearbyStops(syntagma)
        // 400075 is at the point itself; 60010 is ~210 m east.
        assertEquals(listOf("400075"), repo.getCachedStopsNear(syntagma, radiusMeters = 100.0).map { it.code })
        assertEquals(listOf("400075", "60010"), repo.getCachedStopsNear(syntagma, radiusMeters = 500.0).map { it.code })
    }

    @Test
    fun `stop name is fetched only when missing`() = runTest {
        val repo = repository()
        enqueueFixture("stop_name_400075.json")
        repo.refreshStopIfMissing("400075")
        repo.refreshStopIfMissing("400075")
        assertEquals(1, server.requestCount)
        assertEquals("SYNTAGMA", repo.observeStop("400075").first()?.nameEnglish)
    }
}

@RunWith(RobolectricTestRunner::class)
class FavoritesRepositoryTest : RepositoryTestBase() {
    @Test
    fun `favorites are stored in Room and joined with stop names`() = runTest {
        val repo = RoomFavoritesRepository(db.favoriteDao(), time)
        assertTrue(repo.toggleFavorite("400075"))
        assertEquals("400075", repo.observeFavoriteStops().first().single().displayName)

        enqueueFixture("stop_name_400075.json")
        OfflineFirstStopsRepository(api, db.stopDao(), db.routeDao(), db.syncStateDao(), time, kotlinx.coroutines.Dispatchers.Unconfined)
            .refreshStopIfMissing("400075")
        assertEquals("SYNTAGMA", repo.observeFavoriteStops().first().single().displayName)

        assertFalse(repo.toggleFavorite("400075"))
        assertTrue(repo.observeFavoriteStops().first().isEmpty())
        db.favoriteDao().upsert(FavoriteStopEntity("1", 1))
        assertTrue(repo.observeIsFavorite("1").first())
    }
}
