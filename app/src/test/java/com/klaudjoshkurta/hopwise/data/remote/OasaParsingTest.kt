package com.klaudjoshkurta.hopwise.data.remote

import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.remote.dto.ClosestStopDto
import com.klaudjoshkurta.hopwise.di.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** OASA's JSON is inconsistent; these pin down how leniently it is read and mapped. */
class OasaParsingTest {

    private fun parse(json: String): List<ClosestStopDto> = NetworkModule.oasaJson.decodeFromString(json)

    @Test
    fun `codes and coordinates arrive as strings or numbers`() {
        val stops = parse(
            """
            [
              {"StopCode":"400075","StopDescr":"ΣΥΝΤΑΓΜΑ","StopDescrEng":"SYNTAGMA","StopLat":"37.9755","StopLng":"23.7348"},
              {"StopCode":400076,"StopDescr":"ΟΜΟΝΟΙΑ","StopLat":37.9841,"StopLng":23.7280,"extra":"ignored"}
            ]
            """,
        ).mapNotNull { it.toEntity() }

        assertEquals(listOf("400075", "400076"), stops.map { it.code })
        assertEquals(37.9841, stops[1].latitude!!, 0.0)
        assertNull(stops[1].nameEnglish)
    }

    @Test
    fun `codes like 2045_0 are cleaned and zero or null coordinates are dropped`() {
        val stop = parse("""[{"StopCode":"2045.0","StopDescr":"Α","StopLat":"0","StopLng":null}]""")
            .single().toEntity()!!

        assertEquals("2045", stop.code)
        assertNull(stop.latitude)
        assertNull(stop.longitude)
    }

    @Test
    fun `a stop without a code is skipped and a missing greek name falls back`() {
        val stops = parse(
            """[{"StopDescr":"no code"},{"StopCode":"1","StopDescr":"null","StopDescrEng":"Omonia"}]""",
        ).mapNotNull { it.toEntity() }

        assertEquals(1, stops.size)
        assertEquals("Omonia", stops.single().nameGreek)
    }
}
