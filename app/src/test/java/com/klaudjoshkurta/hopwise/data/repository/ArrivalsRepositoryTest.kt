package com.klaudjoshkurta.hopwise.data.repository

import app.cash.turbine.test
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.testing.NOW
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ArrivalsRepositoryTest : RepositoryTestBase() {

    private fun repository() = OfflineFirstArrivalsRepository(
        api, db.arrivalDao(), db.syncStateDao(), time, UnconfinedTestDispatcher(),
    )

    @Test
    fun `network success writes arrivals to Room with line info`() = runTest {
        enqueueFixture("routes_for_stop_400075.json")
        enqueueFixture("stop_arrivals_400075.json")
        val repo = repository()

        assertEquals(DataResult.Success(Unit), repo.refreshArrivals("400075"))

        val cached = repo.observeArrivals("400075").first()
        assertEquals(NOW, cached.lastUpdatedMillis)
        assertEquals(listOf(3, 7, 12), cached.data.map { it.minutesUntilArrival })
        val first = cached.data.first()
        assertEquals("040", first.lineId)
        assertEquals("815", first.lineCode)
        assertEquals("PEIRAIAS - SYNTAGMA", first.routeNameEnglish)
        // Route 9999 isn't in webRoutesForStop: still shown, just without a line number.
        assertNull(cached.data.first { it.routeCode == "9999" }.lineId)

        val requests = List(2) { server.takeRequest() }
        assertEquals("POST", requests[1].method)
        assertEquals("getStopArrivals", requests[1].url.queryParameter("act"))
        assertEquals("400075", requests[1].url.queryParameter("p1"))
    }

    @Test
    fun `network failure keeps cached data and surfaces the error`() = runTest {
        enqueueFixture("routes_for_stop_400075.json")
        enqueueFixture("stop_arrivals_400075.json")
        val repo = repository()
        repo.refreshArrivals("400075")

        now += 60_000
        enqueueError(500)
        val result = repo.refreshArrivals("400075") // stop routes are fresh, so only arrivals are fetched

        assertEquals(DataResult.Failure(DataError.Http(500)), result)
        val cached = repo.observeArrivals("400075").first()
        assertEquals(3, cached.data.size)
        assertEquals("stale timestamp is kept", NOW, cached.lastUpdatedMillis)
    }

    @Test
    fun `403 and 429 are reported as rate limiting`() = runTest {
        enqueueFixture("routes_for_stop_400075.json")
        enqueueError(429)
        assertEquals(DataResult.Failure(DataError.RateLimited), repository().refreshArrivals("400075"))
    }

    @Test
    fun `empty and null bodies mean no upcoming buses, not an error`() = runTest {
        val repo = repository()
        enqueueFixture("routes_for_stop_400075.json")
        enqueueFixture("stop_arrivals_400075.json")
        repo.refreshArrivals("400075")

        enqueueFixture("stop_arrivals_empty.json")
        assertEquals(DataResult.Success(Unit), repo.refreshArrivals("400075"))
        assertTrue(repo.observeArrivals("400075").first().data.isEmpty())

        enqueueFixture("stop_arrivals_null.json")
        assertEquals(DataResult.Success(Unit), repo.refreshArrivals("400075"))
    }

    @Test
    fun `stop routes are refetched only when older than a day`() = runTest {
        val repo = repository()
        enqueueFixture("routes_for_stop_400075.json")
        enqueueBody("[]")
        repo.refreshArrivals("400075")
        assertEquals(2, server.requestCount)

        now += 60 * 60 * 1000L
        enqueueBody("[]")
        repo.refreshArrivals("400075")
        assertEquals(3, server.requestCount)

        now += 24 * 60 * 60 * 1000L
        enqueueFixture("routes_for_stop_400075.json")
        enqueueBody("[]")
        repo.refreshArrivals("400075")
        assertEquals(5, server.requestCount)
    }

    @Test
    fun `observers are notified when the cache changes`() = runTest {
        val repo = repository()
        repo.observeArrivals("400075").test {
            assertNull(awaitItem().lastUpdatedMillis)
            enqueueFixture("routes_for_stop_400075.json")
            enqueueFixture("stop_arrivals_400075.json")
            repo.refreshArrivals("400075")
            var item = awaitItem()
            while (item.data.size < 3 || item.lastUpdatedMillis == null) item = awaitItem()
            assertEquals(3, item.data.size)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
