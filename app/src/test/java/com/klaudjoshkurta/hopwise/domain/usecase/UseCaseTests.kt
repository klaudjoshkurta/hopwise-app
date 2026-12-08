package com.klaudjoshkurta.hopwise.domain.usecase

import app.cash.turbine.test
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineIdComparator
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeLinesRepository
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.NOW
import com.klaudjoshkurta.hopwise.testing.arrival
import com.klaudjoshkurta.hopwise.testing.awaitItemMatching
import com.klaudjoshkurta.hopwise.testing.stop
import com.klaudjoshkurta.hopwise.domain.model.Cached
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class GetStopArrivalsUseCaseTest {
    @Test
    fun `sorts soonest first and drops negative minutes`() = runTest {
        val repo = FakeArrivalsRepository().apply { setCached("1", listOf(arrival(9), arrival(-1), arrival(2))) }
        val result = GetStopArrivalsUseCase(repo)("1").first()
        assertEquals(listOf(2, 9), result.data.map { it.minutesUntilArrival })
        assertEquals(NOW, result.lastUpdatedMillis)
    }

    @Test
    fun `nothing cached yet has no timestamp`() = runTest {
        val result = GetStopArrivalsUseCase(FakeArrivalsRepository())("1").first()
        assertTrue(result.data.isEmpty())
        assertNull(result.lastUpdatedMillis)
    }
}

class RefreshArrivalsUseCaseTest {
    @Test
    fun `returns the arrivals refresh result`() = runTest {
        val arrivals = FakeArrivalsRepository().apply { defaultRefreshResult = DataResult.Failure(DataError.Network) }
        val result = RefreshArrivalsUseCase(arrivals, FakeStopsRepository())("1")
        assertEquals(DataResult.Failure(DataError.Network), result)
        assertEquals(listOf("1"), arrivals.refreshedStops)
    }
}

class FavoriteUseCasesTest {
    @Test
    fun `favorites come with their next three arrivals`() = runTest {
        val favorites = FakeFavoritesRepository(listOf(stop("1"), stop("2")))
        val arrivals = FakeArrivalsRepository().apply {
            setCached("1", listOf(arrival(10), arrival(1), arrival(5), arrival(7)))
        }
        ObserveFavoriteStopsUseCase(favorites, arrivals)().test {
            val list = awaitItem()
            assertEquals(listOf("1", "2"), list.map { it.stop.code })
            assertEquals(listOf(1, 5, 7), list[0].nextArrivals.map { it.minutesUntilArrival })
            assertTrue(list[1].nextArrivals.isEmpty())
            assertNull(list[1].lastUpdatedMillis)

            arrivals.setCached("2", listOf(arrival(3)))
            assertEquals(listOf(3), awaitItemMatching { it[1].nextArrivals.isNotEmpty() }[1].nextArrivals.map { it.minutesUntilArrival })
        }
    }

    @Test
    fun `no favorites emits an empty list`() = runTest {
        val result = ObserveFavoriteStopsUseCase(FakeFavoritesRepository(), FakeArrivalsRepository())().first()
        assertTrue(result.isEmpty())
    }

    @Test
    fun `toggle adds then removes`() = runTest {
        val favorites = FakeFavoritesRepository()
        val toggle = ToggleFavoriteStopUseCase(favorites)
        assertTrue(toggle("1"))
        assertTrue(ObserveIsFavoriteUseCase(favorites)("1").first())
        assertFalse(toggle("1"))
        assertFalse(ObserveIsFavoriteUseCase(favorites)("1").first())
    }

    @Test
    fun `refreshing favorites stops at a rate limit and reports the first failure`() = runTest {
        val favorites = FakeFavoritesRepository(listOf(stop("1"), stop("2"), stop("3")))
        val arrivals = FakeArrivalsRepository().apply {
            nextRefreshResults = ArrayDeque(listOf(DataResult.Success(Unit), DataResult.Failure(DataError.RateLimited)))
        }
        val result = RefreshFavoriteArrivalsUseCase(favorites, RefreshArrivalsUseCase(arrivals, FakeStopsRepository()))()
        assertEquals(DataResult.Failure(DataError.RateLimited), result)
        assertEquals(listOf("1", "2"), arrivals.refreshedStops)
    }
}

class LineUseCasesTest {
    @Test
    fun `lines are sorted by line number`() = runTest {
        val repo = FakeLinesRepository().apply {
            lines.value = Cached(listOf("Α1", "040", "2", "10", "040Β", "Χ95").map { Line(it, it, it, null) }, NOW)
        }
        assertEquals(listOf("2", "10", "040", "040Β", "Α1", "Χ95"), GetLinesUseCase(repo)().first().data.map { it.id })
    }

    @Test
    fun `line id comparator orders numbers numerically`() {
        assertTrue(LineIdComparator.compare("9", "10") < 0)
        assertTrue(LineIdComparator.compare("040", "40Β") < 0)
        assertTrue(LineIdComparator.compare("Α1", "1") > 0)
    }
}

class SearchStopsAndLinesUseCaseTest {
    private val stops = FakeStopsRepository().apply {
        this.stops.value = mapOf(
            "400075" to stop("400075", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA"),
            "60010" to stop("60010", "ΒΟΥΛΗ", null),
        )
    }
    private val lines = FakeLinesRepository().apply {
        this.lines.value = Cached(
            listOf(
                Line("1", "140", "ΠΟΛΥΓΩΝΟ - ΓΛΥΦΑΔΑ", null),
                Line("2", "040", "ΠΕΙΡΑΙΑΣ - ΣΥΝΤΑΓΜΑ", "PIRAEUS - SYNTAGMA"),
                Line("3", "Α1", "ΚΗΦΙΣΙΑ", null),
            ),
            NOW,
        )
    }
    private val search = SearchStopsAndLinesUseCase(stops, lines)

    @Test
    fun `blank query returns no results`() = runTest {
        assertTrue(search("  ").first().isEmpty)
    }

    @Test
    fun `Latin query finds Greek stop and line`() = runTest {
        val results = search("syntagma").first()
        assertEquals(listOf("400075"), results.stops.map { it.code })
        assertEquals(listOf("040"), results.lines.map { it.id })
    }

    @Test
    fun `accent-insensitive Greek query`() = runTest {
        assertEquals(listOf("60010"), search("Βουλή").first().stops.map { it.code })
    }

    @Test
    fun `exact line number ranks first`() = runTest {
        assertEquals(listOf("040", "140"), search("40").first().lines.map { it.id })
    }

    @Test
    fun `Latin lookalike finds Greek line id`() = runTest {
        assertEquals(listOf("Α1"), search("A1").first().lines.map { it.id })
    }
}

class GetNearbyStopsUseCaseTest {
    @Test
    fun `location failure is returned without calling the stops repository`() = runTest {
        val stops = FakeStopsRepository()
        val result = GetNearbyStopsUseCase(FakeLocationRepository(DataResult.Failure(DataError.LocationPermissionMissing)), stops)()
        assertEquals(DataResult.Failure(DataError.LocationPermissionMissing), result)
        assertNull(stops.lastNearbyPoint)
    }

    @Test
    fun `passes the location to the stops repository`() = runTest {
        val point = GeoPoint(37.9, 23.7)
        val nearby = NearbyStops(listOf(NearbyStop(stop("1"), 120)), isFromCache = false)
        val stops = FakeStopsRepository().apply { nearbyResult = DataResult.Success(nearby) }
        val result = GetNearbyStopsUseCase(FakeLocationRepository(DataResult.Success(point)), stops)()
        assertEquals(DataResult.Success(nearby), result)
        assertEquals(point, stops.lastNearbyPoint)
    }
}

class RefreshBackoffTest {
    @Test
    fun `success uses the normal interval and resets failures`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 5.minutes)
        val failure = DataResult.Failure(DataError.Network)
        assertEquals(60.seconds, backoff.nextDelay(failure))
        assertEquals(120.seconds, backoff.nextDelay(failure))
        assertEquals(240.seconds, backoff.nextDelay(failure))
        assertEquals(5.minutes, backoff.nextDelay(failure))
        assertEquals(30.seconds, backoff.nextDelay(DataResult.Success(Unit)))
        assertEquals(60.seconds, backoff.nextDelay(failure))
    }

    @Test
    fun `rate limiting backs off harder`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 5.minutes)
        assertEquals(120.seconds, backoff.nextDelay(DataResult.Failure(DataError.RateLimited)))
    }

    @Test
    fun `distance between two Athens points is plausible`() {
        val syntagma = GeoPoint(37.9755, 23.7348)
        val omonoia = GeoPoint(37.9841, 23.7280)
        val distance = syntagma.distanceTo(omonoia)
        assertTrue("was $distance", distance in 1_000.0..1_300.0)
    }
}


class ResolveMapStopUseCaseTest {
    private val stops = FakeStopsRepository()
    private val resolve = ResolveMapStopUseCase(stops)

    // OSM position of a stop at Syntagma; ~0.0001° ≈ 11 m north–south, ≈ 9 m east–west here.
    private val osmSyntagma = MapBusStop(GeoPoint(37.9755, 23.7348), name = "Σύνταγμα", nameLatin = "Syntagma")

    private fun near(code: String, name: String, dLat: Double, english: String? = null) =
        stop(code, greek = name, english = english, location = GeoPoint(37.9755 + dLat, 23.7348))

    @Test
    fun `a cached stop with the same name nearby wins over a closer stop with another name`() = runTest {
        stops.stops.value = listOf(
            near("1", "ΒΟΥΛΗ", dLat = 0.0001),
            // Different case ending, ~45 m away: still the same stop name.
            near("2", "ΠΛ. ΣΥΝΤΑΓΜΑΤΟΣ", dLat = 0.0004),
        ).associateBy { it.code }

        assertEquals("2", (resolve(osmSyntagma) as DataResult.Success).data?.code)
        assertEquals(0, stops.nearbyRequestCount)
    }

    @Test
    fun `without a name match the nearest stop within 30 m is used`() = runTest {
        stops.stops.value = listOf(near("1", "ΒΟΥΛΗ", dLat = 0.0002), near("2", "ΑΜΑΛΙΑΣ", dLat = 0.0001)).associateBy { it.code }
        val unnamed = osmSyntagma.copy(name = null, nameLatin = null)
        assertEquals("2", (resolve(unnamed) as DataResult.Success).data?.code)
    }

    @Test
    fun `nothing cached nearby asks OASA for the closest stops`() = runTest {
        stops.nearbyResult = DataResult.Success(
            NearbyStops(listOf(NearbyStop(near("400075", "ΣΥΝΤΑΓΜΑ", dLat = 0.0), 0)), isFromCache = false),
        )
        assertEquals("400075", (resolve(osmSyntagma) as DataResult.Success).data?.code)
        assertEquals(GeoPoint(37.9755, 23.7348), stops.lastNearbyPoint)
    }

    @Test
    fun `no OASA stop close enough is a successful empty result, and errors are passed on`() = runTest {
        stops.nearbyResult = DataResult.Success(
            NearbyStops(listOf(NearbyStop(near("9", "ΑΛΛΗ", dLat = 0.002), 220)), isFromCache = false),
        )
        assertEquals(DataResult.Success(null), resolve(osmSyntagma))

        stops.nearbyResult = DataResult.Failure(DataError.Network)
        assertEquals(DataResult.Failure(DataError.Network), resolve(osmSyntagma))
    }
}
