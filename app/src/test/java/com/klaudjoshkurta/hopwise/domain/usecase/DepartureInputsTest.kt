package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class DepartureInputsTest {
    private val live = Arrival("a", "vehicle", 6, "1")
    private val schedule = Timetable(
        listOf(
            ScheduledDeparture("a", "1", "01", "A", 300_000, false),
            ScheduledDeparture("b", "1", "01", "B", 180_000, false),
            ScheduledDeparture("c", "2", "02", "C", 10_000, false),
            ScheduledDeparture("c", "2", "02", "C", 240_000, true),
        ), setOf("a", "b", "c"), null,
    )
    private fun inputs(vararg rows: Arrival) = DepartureInputs(Cached(rows.toList(), 0), schedule, 60_000)

    @Test fun liveFirstAndOtherDirectionScheduled() {
        val rows = inputs(live).merge(false)
        assertEquals(listOf(DepartureSource.LIVE, DepartureSource.SCHEDULED), rows.map { it.source })
        assertEquals(listOf(5, 2), rows.map { it.arrival.minutesUntilArrival })
        assertEquals("b", rows.last().arrival.routeCode)
    }

    @Test fun unknownRouteFallsBackToLine() {
        assertEquals(1, inputs(live.copy(routeCode = "unknown")).merge(false).size)
        assertEquals(3, inputs(live.copy(routeCode = "unknown", lineCode = null)).merge(false).size)
    }

    @Test fun emptyOrFailedLiveShowsAllUpcomingServices() {
        val rows = inputs(live).merge(true)
        assertEquals(inputs().merge(false), rows)
        assertEquals(listOf("b", "a"), rows.map { it.arrival.routeCode })
        assertEquals(setOf(DepartureSource.SCHEDULED), rows.map { it.source }.toSet())
    }
}
