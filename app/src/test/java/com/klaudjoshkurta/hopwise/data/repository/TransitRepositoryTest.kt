package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.entity.ScheduledEntity
import com.klaudjoshkurta.hopwise.data.mapper.NetworkSnapshot
import com.klaudjoshkurta.hopwise.data.mapper.mapSnapshot
import com.klaudjoshkurta.hopwise.data.remote.supabase.SupabaseTransitApi
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.*
import com.klaudjoshkurta.hopwise.domain.model.*
import com.klaudjoshkurta.hopwise.domain.repository.TransitState
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.Instant

class TransitRepositoryTest {
    private fun fixture(version: Int) = Json.parseToJsonElement("""
        {
          "version":{"version_id":$version,"valid_from":"2026-11-09","valid_to":"2026-11-30","notes":"weekly"},
          "routes":[[750,"024","ΑΓ. ΑΝΑΡΓΥΡΟΙ","bus","153CE0","FFFFFF",true],
                    [1000,"1",null,"trolley",null,null,false]],
          "stops":[[10341,"ΣΥΝΤΑΓΜΑ","συνταγμα",37.9745075,23.734044],
                   [-2,"ΓΡΑΜΜΑΤΙΚΟ",null,38.2,23.9],[],null,["bad"]],
          "patterns":[[1,4741,750,0,"ΑΓ. ΑΝΑΡΓΥΡΟΙ",[10341,-2]],[2]],
          "shapes":[[4741,"encoded"]]
        }
    """)

    private val requests = mutableListOf<Int?>()
    private var remote = 1
    private var offline = false
    private val api = object : SupabaseTransitApi {
        override suspend fun currentVersion(body: JsonObject) = DatasetVersionDto(remote, null, null)
        override suspend fun networkSnapshot(body: SnapshotRequest): JsonElement {
            requests.add(body.haveVersion)
            yield()
            if (offline) throw IOException()
            return if (body.haveVersion == remote) JsonNull else fixture(remote)
        }
        override suspend fun nextDepartures(body: NextDeparturesRequest): List<ScheduledDepartureDto> {
            if (offline) throw IOException()
            assertEquals(-2, body.stopCode)
            return listOf(ScheduledDepartureDto(4741, 750, "024", "ΣΥΝΤΑΓΜΑ",
                "2026-12-16T05:45:00+00:00", false))
        }
    }
    private var saved: NetworkSnapshot? = null
    private var writes = 0
    private var failWrite = false
    private val store = object : NetworkStore {
        override suspend fun version() = saved?.meta?.version
        override suspend fun replace(snapshot: NetworkSnapshot) {
            if (failWrite) error("Disk full")
            saved = snapshot
            writes++
        }
    }
    private val sync = SupabaseTransitSyncRepository(api, store)

    @Test fun positionalRowsAndConditionalResponse() {
        val network = requireNotNull(mapSnapshot(fixture(1)))
        assertEquals("024", network.lines.first().lineId)
        assertEquals("trolley", network.lines.last().kind)
        assertFalse(network.lines.last().hasTrips)
        assertEquals(listOf("10341", "-2"), network.stops.map { it.code })
        assertEquals("συνταγμα", network.stops.first().nameSearch)
        assertEquals("1", network.routes.single().patternId)
        assertEquals("4741", network.shapes.single().shapeId)
        assertEquals(listOf(1, 2), network.positions.map { it.stopOrder })
        assertEquals("-2", network.positions.last().stopCode)
        assertNull(mapSnapshot(Json.parseToJsonElement("null")))
        assertEquals("{}", Json.encodeToString(SnapshotRequest()))
        assertThrows(IllegalArgumentException::class.java) {
            mapSnapshot(JsonObject(fixture(1).jsonObject - "shapes"))
        }
    }

    @Test fun launchRelaunchAndReplacement() = runTest {
        sync.sync(true)
        assertEquals(mapSnapshot(fixture(1)), saved)
        SupabaseTransitSyncRepository(api, store).sync(true)
        assertEquals(1, writes)
        sync.checkVersion()
        assertEquals(2, requests.size)
        remote = 2
        sync.checkVersion()
        assertEquals(2, writes)
        assertEquals(mapSnapshot(fixture(2)), saved)
        assertEquals(listOf(null, 1, 1), requests)
        assertEquals(TransitState.Ready(2), sync.state.value)
    }

    @Test fun failuresKeepLastGoodNetwork() = runTest {
        offline = true
        sync.sync(true)
        assertEquals(TransitState.Failed(DataError.Network, false), sync.state.value)
        offline = false
        sync.sync(true)
        remote++
        failWrite = true
        sync.sync(true)
        assertTrue((sync.state.value as TransitState.Failed).hasLocalData)
        offline = true
        sync.sync(true)
        assertEquals(TransitState.Failed(DataError.Network, true), sync.state.value)
        assertEquals(1, saved?.meta?.version)
    }

    @Test fun concurrentLaunchesShareOneRequest() = runTest {
        List(4) { async { sync.sync(true) } }.awaitAll()
        assertEquals(1, requests.size)
        assertEquals(1, writes)
    }

    @Test fun onlyFavoritesPersistAndRecoverOffline() = runTest {
        var favorite = false
        var persisted = emptyList<ScheduledEntity>()
        val schedules = SupabaseScheduledDeparturesRepository(api, object : ScheduleStore {
            override suspend fun isFavorite(code: String) = favorite
            override suspend fun replace(code: String, rows: List<ScheduledEntity>) { persisted = rows }
            override suspend fun cached(code: String) = persisted
            override suspend fun serving(code: String) = listOf("4741")
            override suspend fun validFrom() = "2026-11-09"
        })
        val result = schedules.getScheduledDepartures("-2") as DataResult.Success
        assertTrue(persisted.isEmpty())
        favorite = true
        assertEquals(result, schedules.getScheduledDepartures("-2"))
        assertEquals(Instant.parse("2026-12-16T05:45:00Z").toEpochMilli(), persisted.single().scheduledAtMillis)
        offline = true
        assertEquals(result, schedules.getScheduledDepartures("-2"))
        favorite = false
        assertEquals(DataResult.Failure(DataError.Network), schedules.getScheduledDepartures("-2"))
    }
}
