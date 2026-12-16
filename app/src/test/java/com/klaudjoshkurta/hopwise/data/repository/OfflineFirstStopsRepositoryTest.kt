package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.domain.model.*
import com.klaudjoshkurta.hopwise.domain.repository.*
import com.klaudjoshkurta.hopwise.testing.*
import com.klaudjoshkurta.hopwise.utils.SearchNormalizer
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineFirstStopsRepositoryTest {
    @Test fun localPinsNearbyAndSearch() = runTest {
        val dao = FakeStopDao()
        val sync = object : TransitSyncRepository {
            override val state = MutableStateFlow<TransitState>(TransitState.Ready(1))
            override suspend fun checkVersion() = error("No version check needed")
            override suspend fun sync(force: Boolean) = error("No network needed")
        }
        val repo = OfflineFirstStopsRepository(sync, dao, FakeRouteDao(), FakeSyncStateDao(),
            kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        dao.upsert(listOf(StopEntity("-2", "ΣΥΝΤΑΓΜΑ", null, 38.0, 23.0,
            SearchNormalizer.searchKey("ΣΥΝΤΑΓΜΑ", "-2"), "συνταγμα alias")))
        for (query in listOf("Σύνταγμα", "συνταγμα", "Syntagma", "sintagma", "alias")) {
            assertEquals("-2", repo.searchStops(query, 10).first().single().code)
        }
        assertEquals("-2", repo.stopsInBounds(MapBounds(37.9,22.9,38.1,23.1), false).stops.single().code)
        assertEquals(0, (repo.getNearbyStops(GeoPoint(38.0,23.0)) as DataResult.Success).data.stops.single().distanceMeters)
        assertEquals("!%!_!!", escapeLike("%_!"))
    }
}
