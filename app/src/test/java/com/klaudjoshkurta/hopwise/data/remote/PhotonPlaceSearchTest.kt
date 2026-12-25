package com.klaudjoshkurta.hopwise.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotonPlaceSearchTest {

    @Test
    fun `parses Photon GeoJSON features into PlaceSearchResult with lon-lat swapped`() {
        val json = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "geometry": { "type": "Point", "coordinates": [23.7348, 37.9755] },
                  "properties": {
                    "name": "Syntagma Square",
                    "street": "Leoforos Vasilissis Amalias",
                    "city": "Athens",
                    "country": "Greece"
                  }
                },
                {
                  "type": "Feature",
                  "geometry": { "type": "Point", "coordinates": [23.7275, 37.9795] },
                  "properties": {
                    "street": "Ermou",
                    "housenumber": "42",
                    "district": "Monastiraki",
                    "city": "Athens",
                    "country": "Greece"
                  }
                }
              ]
            }
        """.trimIndent()

        val results = parsePhotonResponse(json)

        assertEquals(2, results.size)
        assertEquals("Syntagma Square", results[0].name)
        assertEquals("Leoforos Vasilissis Amalias, Athens, Greece", results[0].subtitle)
        assertEquals(37.9755, results[0].latitude, 0.0001)
        assertEquals(23.7348, results[0].longitude, 0.0001)

        // When name is absent, street + housenumber becomes the display name and is not duplicated in subtitle.
        assertEquals("Ermou 42", results[1].name)
        assertEquals("Monastiraki, Athens, Greece", results[1].subtitle)
        assertEquals(37.9795, results[1].latitude, 0.0001)
        assertEquals(23.7275, results[1].longitude, 0.0001)
    }

    @Test
    fun `skips malformed features and deduplicates identical results`() {
        val json = """
            {
              "features": [
                {
                  "geometry": { "coordinates": [23.73] },
                  "properties": { "name": "Bad coordinates" }
                },
                {
                  "geometry": { "coordinates": [23.73, 37.98] },
                  "properties": {}
                },
                {
                  "geometry": { "coordinates": [23.731, 37.981] },
                  "properties": { "name": "Coffee Lab", "city": "Athens" }
                },
                {
                  "geometry": { "coordinates": [23.731, 37.981] },
                  "properties": { "name": "Coffee Lab", "city": "Athens" }
                }
              ]
            }
        """.trimIndent()

        val results = parsePhotonResponse(json)

        assertEquals(1, results.size)
        assertEquals("Coffee Lab", results.single().name)
        assertEquals("Athens", results.single().subtitle)
    }

    @Test
    fun `returns empty list when features array is empty`() {
        val results = parsePhotonResponse("""{"type":"FeatureCollection","features":[]}""")
        assertTrue(results.isEmpty())
    }
}
