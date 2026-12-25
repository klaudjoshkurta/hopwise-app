package com.klaudjoshkurta.hopwise.domain.geofence

import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeofenceEligibilityTest {

    private fun marker(
        id: String,
        remindOnArrival: Boolean,
        todos: List<MarkerTodo>,
    ) = SavedMarker(
        id = id,
        name = "Place $id",
        icon = "map-pin",
        latitude = 37.98,
        longitude = 23.73,
        todos = todos,
        remindOnArrival = remindOnArrival,
    )

    @Test
    fun `only markers with remindOnArrival enabled and at least one open todo are eligible`() {
        val eligible = marker(
            id = "a",
            remindOnArrival = true,
            todos = listOf(
                MarkerTodo("t1", "Done task", done = true),
                MarkerTodo("t2", "Open task", done = false),
            ),
        )
        val reminderOff = marker(
            id = "b",
            remindOnArrival = false,
            todos = listOf(MarkerTodo("t3", "Open task", done = false)),
        )
        val allCompleted = marker(
            id = "c",
            remindOnArrival = true,
            todos = listOf(MarkerTodo("t4", "Done task", done = true)),
        )
        val noTodos = marker(
            id = "d",
            remindOnArrival = true,
            todos = emptyList(),
        )

        val result = eligibleGeofenceMarkers(listOf(eligible, reminderOff, allCompleted, noTodos))

        assertEquals(listOf("a"), result.map { it.id })
    }

    @Test
    fun `returns empty list when no markers qualify`() {
        val markers = listOf(
            marker("1", remindOnArrival = false, todos = listOf(MarkerTodo("t1", "Open"))),
            marker("2", remindOnArrival = true, todos = emptyList()),
        )

        assertTrue(eligibleGeofenceMarkers(markers).isEmpty())
    }

    @Test
    fun `caps eligible geofences at Android limit of 100`() {
        val many = (1..120).map { i ->
            marker(
                id = "m$i",
                remindOnArrival = true,
                todos = listOf(MarkerTodo("t$i", "Task $i", done = false)),
            )
        }

        val result = eligibleGeofenceMarkers(many)

        assertEquals(MAX_ACTIVE_GEOFENCES, result.size)
        assertEquals("m1", result.first().id)
        assertEquals("m100", result.last().id)
    }
}
