package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.remote.dto.ArrivalDto
import com.klaudjoshkurta.hopwise.di.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** OASA's JSON is inconsistent; these pin down how leniently it is read and mapped. */
class OasaParsingTest {

    private fun parse(json: String): List<ArrivalDto> = NetworkModule.oasaJson.decodeFromString(json)

    @Test
    fun mixedCodesAndMissingRoutes() {
        val arrivals = parse("""[{"route_code":"2045.0","veh_code":20256,"btime2":"3"},{"btime2":2}]""")
            .mapNotNull { it.toEntity("1", 0) }
        assertEquals("2045", arrivals.single().routeCode)
        assertEquals("20256", arrivals.single().vehicleCode)
        assertEquals(3, arrivals.single().minutes)
        assertNull(arrivals.single().reportedLine)
    }
}
