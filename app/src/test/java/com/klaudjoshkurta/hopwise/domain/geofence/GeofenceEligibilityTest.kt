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
        latitude: Double = 37.98,
        longitude: Double = 23.73,
        radiusMeters: Int = 250,
    ) = SavedMarker(
        id = id,
        name = "Place $id",
        icon = "map-pin",
        latitude = latitude,
        longitude = longitude,
        todos = todos,
        remindOnArrival = remindOnArrival,
        radiusMeters = radiusMeters,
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

    @Test
    fun `checking off one of several open todos leaves geofence diff empty`() {
        val before = listOf(
            marker(
                id = "a",
                remindOnArrival = true,
                todos = listOf(
                    MarkerTodo("t1", "Milk", done = false),
                    MarkerTodo("t2", "Bread", done = false),
                ),
            ),
        )
        val after = listOf(
            marker(
                id = "a",
                remindOnArrival = true,
                todos = listOf(
                    MarkerTodo("t1", "Milk", done = true),
                    MarkerTodo("t2", "Bread", done = false),
                ),
            ),
        )

        val registered = eligibleGeofenceSpecs(before).associateBy { it.id }
        val diff = diffGeofences(registered, eligibleGeofenceSpecs(after))

        assertTrue(diff.isEmpty)
        assertTrue(diff.toRemove.isEmpty())
        assertTrue(diff.toAdd.isEmpty())
    }

    @Test
    fun `diff removes only completed or disabled places and adds only new or changed ones`() {
        val specA = GeofenceSpec("a", 37.98, 23.73, 250)
        val specB = GeofenceSpec("b", 37.99, 23.74, 250)
        val specC = GeofenceSpec("c", 38.00, 23.75, 250)
        val specDNew = GeofenceSpec("d", 38.01, 23.76, 250)
        val specBChanged = specB.copy(radiusMeters = 400)

        val registered = mapOf("a" to specA, "b" to specB, "c" to specC)
        val desired = listOf(specA, specBChanged, specDNew)

        val diff = diffGeofences(registered, desired)

        assertEquals(listOf("c"), diff.toRemove)
        assertEquals(listOf(specBChanged, specDNew), diff.toAdd)
    }

    @Test
    fun `enforces minimum geofence radius in specs`() {
        val specs = eligibleGeofenceSpecs(
            listOf(
                marker(
                    id = "small",
                    remindOnArrival = true,
                    todos = listOf(MarkerTodo("t1", "Task", done = false)),
                    radiusMeters = 25,
                ),
            ),
        )

        assertEquals(MIN_GEOFENCE_RADIUS_METERS, specs.single().radiusMeters)
    }
}
