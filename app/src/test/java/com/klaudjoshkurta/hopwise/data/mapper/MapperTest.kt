package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalWithRoute
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopWithDetails
import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import com.klaudjoshkurta.hopwise.data.remote.dto.ClosestStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.LineDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteForStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.RouteStopDto
import com.klaudjoshkurta.hopwise.data.remote.dto.StopNameDto
import com.klaudjoshkurta.hopwise.di.NetworkModule
import com.klaudjoshkurta.hopwise.domain.search.SearchNormalizer
import com.klaudjoshkurta.hopwise.testing.fixture
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapperTest {

    private val json = NetworkModule.oasaJson
    private inline fun <reified T> decode(name: String): T = json.decodeFromString(fixture(name))

    @Test
    fun `arrivals accept string and number codes and skip invalid rows`() {
        val entities = decode<List<ArrivalDto>>("stop_arrivals_400075.json").mapNotNull { it.toEntity("400075", 42L) }
        assertEquals(listOf("2045", "2046", "9999"), entities.map { it.routeCode })
        assertEquals(listOf(3, 12, 7), entities.map { it.minutes })
        assertEquals("30177", entities[1].vehicleCode)
        assertTrue(entities.all { it.stopCode == "400075" && it.fetchedAtMillis == 42L })
    }

    @Test
    fun `lenient parsing handles decimals, blanks and literal nulls`() {
        assertEquals(3, "3.0".toIntLenient())
        assertEquals(3, " 3 ".toIntLenient())
        assertNull("null".toIntLenient())
        assertNull("".cleaned())
        assertEquals("2045", "2045.0".toCode())
        assertNull("0".toCoordinate())
        assertEquals(37.5, "37,5".toCoordinate())
    }

    @Test
    fun `routes for stop keep null English description`() {
        val entities = decode<List<RouteForStopDto>>("routes_for_stop_400075.json").mapNotNull { it.toEntity("400075") }
        assertEquals("040", entities[0].lineId)
        assertEquals("PEIRAIAS - SYNTAGMA", entities[0].nameEnglish)
        assertEquals("1151", entities[1].lineCode)
        assertNull(entities[1].nameEnglish)
        assertEquals("ΚΗΦΙΣΙΑ - ΧΑΛΑΝΔΡΙ", entities[1].nameGreek)
    }

    @Test
    fun `stop name maps coordinates and builds a search key`() {
        val entity = decode<List<StopNameDto>>("stop_name_400075.json").first().toEntity("400075")!!
        assertEquals("ΣΥΝΤΑΓΜΑ", entity.nameGreek)
        assertEquals(37.9755, entity.latitude!!, 0.0)
        assertTrue(entity.searchKey.contains(SearchNormalizer.normalize("Σύνταγμα")))
    }

    @Test
    fun `closest stops accept numeric fields and drop rows without a code`() {
        val entities = decode<List<ClosestStopDto>>("closest_stops.json").mapNotNull { it.toEntity() }
        assertEquals(listOf("400075", "60010"), entities.map { it.code })
        assertNull(entities[1].nameEnglish)
        assertEquals(23.7372, entities[1].longitude!!, 0.0)
    }

    @Test
    fun `lines without an id are skipped and null English falls back to Greek in the domain`() {
        val entities = decode<List<LineDto>>("lines.json").mapNotNull { it.toEntity() }
        assertEquals(listOf("040", "Α1", "2"), entities.map { it.lineId })
        val a1 = entities[1].toDomain()
        assertEquals("ΚΗΦΙΣΙΑ - ΧΑΛΑΝΔΡΙ", a1.localizedName(preferGreek = false))
        assertTrue(entities[1].searchKey.contains("a1"))
    }

    @Test
    fun `route stops are ordered by RouteStopOrder`() {
        val dtos = decode<List<RouteStopDto>>("route_stops_2045.json")
        val order = dtos.toRouteStopEntities("2045").sortedBy { it.stopOrder }.map { it.stopCode }
        assertEquals(listOf("10001", "10002", "400075"), order)
        assertNull(dtos[2].toStopEntity()!!.nameEnglish)
    }

    @Test
    fun `local entities map to domain with Greek fallbacks`() {
        val arrival = ArrivalWithRoute("2045", "1", 4, null, null, null, null).toDomain()
        assertNull(arrival.lineId)
        assertNull(arrival.localizedRouteName(preferGreek = false))

        val favorite = FavoriteStopWithDetails("400075", null, null, null, null).toDomain()
        assertEquals("400075", favorite.displayName)
        assertNull(favorite.location)
    }

    @Test
    fun `empty arrivals JSON array decodes to empty list`() {
        assertTrue(json.decodeFromString<List<ArrivalDto>>("[]").isEmpty())
    }
}
