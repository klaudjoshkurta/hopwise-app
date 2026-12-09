package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopLookupThrottleTest {

    private var now = 1_000_000L
    private val throttle = StopLookupThrottle(
        time = { now },
        cellTtlMillis = 60_000L,
        baseBackoffMillis = 5_000L,
        maxBackoffMillis = 60_000L,
    )

    /** About 1.1 km by 1.8 km around Syntagma. */
    private val syntagma = MapBounds(south = 37.970, west = 23.725, north = 37.980, east = 23.745)

    @Test
    fun `a small area inside one cell maps to that cell however it was reached`() {
        val cell = StopLookupGrid.cellsFor(syntagma).first()
        val center = cell.center
        val around = { offset: Double ->
            MapBounds(
                south = center.latitude + offset - 0.0001,
                west = center.longitude + offset - 0.0001,
                north = center.latitude + offset + 0.0001,
                east = center.longitude + offset + 0.0001,
            )
        }
        assertEquals(listOf(cell), StopLookupGrid.cellsFor(around(0.0)))
        assertEquals(listOf(cell), StopLookupGrid.cellsFor(around(0.0005)))
        assertEquals(listOf(cell), StopLookupGrid.cellsFor(around(-0.0005)))
    }

    @Test
    fun `cells nearest the centre of the area come first`() {
        val cells = StopLookupGrid.cellsFor(syntagma)
        val first = cells.first().center
        val last = cells.last().center
        val centerLat = (syntagma.south + syntagma.north) / 2
        val centerLng = (syntagma.west + syntagma.east) / 2
        val firstDistance = kotlin.math.abs(first.latitude - centerLat) + kotlin.math.abs(first.longitude - centerLng)
        val lastDistance = kotlin.math.abs(last.latitude - centerLat) + kotlin.math.abs(last.longitude - centerLng)
        assertTrue(firstDistance < lastDistance)
    }

    @Test
    fun `cells cover the whole area`() {
        val cells = StopLookupGrid.cellsFor(syntagma)
        val rows = cells.map { it.row }.toSet()
        val cols = cells.map { it.col }.toSet()
        assertEquals(rows.size * cols.size, cells.size)
        assertTrue(cells.minOf { it.center.latitude } - StopLookupGrid.LAT_STEP / 2 <= syntagma.south)
        assertTrue(cells.maxOf { it.center.latitude } + StopLookupGrid.LAT_STEP / 2 >= syntagma.north)
        assertTrue(cells.minOf { it.center.longitude } - StopLookupGrid.LNG_STEP / 2 <= syntagma.west)
        assertTrue(cells.maxOf { it.center.longitude } + StopLookupGrid.LNG_STEP / 2 >= syntagma.east)
    }

    @Test
    fun `a cell looked up recently is skipped until it expires`() {
        val cells = StopLookupGrid.cellsFor(syntagma)
        throttle.onSuccess(cells[0])
        assertFalse(cells[0] in throttle.cellsToFetch(cells))
        assertEquals(cells.size - 1, throttle.cellsToFetch(cells).size)

        now += 60_000L
        assertTrue(cells[0] in throttle.cellsToFetch(cells))
    }

    @Test
    fun `failures pause lookups for longer each time`() {
        throttle.onFailure(DataError.Network)
        assertTrue(throttle.isPaused())
        assertEquals(DataError.Network, throttle.lastError)
        now += 5_000L
        assertFalse(throttle.isPaused())

        throttle.onFailure(DataError.Network)
        now += 5_000L
        assertTrue(throttle.isPaused())
        now += 5_000L
        assertFalse(throttle.isPaused())
    }

    @Test
    fun `rate limiting pauses longer than a plain failure`() {
        throttle.onFailure(DataError.RateLimited)
        now += 5_000L
        assertTrue(throttle.isPaused())
        now += 5_000L
        assertFalse(throttle.isPaused())
    }

    @Test
    fun `the pause is capped`() {
        repeat(30) { throttle.onFailure(DataError.Network) }
        now += 60_000L
        assertFalse(throttle.isPaused())
    }

    @Test
    fun `resume ends the pause and a success clears the error`() {
        throttle.onFailure(DataError.Network)
        throttle.resume()
        assertFalse(throttle.isPaused())

        throttle.onSuccess(StopLookupGrid.cellsFor(syntagma).first())
        assertNull(throttle.lastError)
    }
}
