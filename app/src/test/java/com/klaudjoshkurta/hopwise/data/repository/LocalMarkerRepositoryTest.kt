package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_REMINDER_RADIUS_METERS
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AssignGeneralTodoToMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetMarkerReminderUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.UpdateMarkerUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class LocalMarkerRepositoryTest {
    private fun inMemoryStore(initial: Preferences = emptyPreferences()) = object : DataStore<Preferences> {
        override val data = MutableStateFlow(initial)
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            return transform(data.value).also { data.value = it }
        }
    }

    @Test fun savesMultipleMarkersAtTheSamePoint() = runTest {
        val store = inMemoryStore()
        val add = AddMarkerUseCase(LocalMarkerRepository(store))
        val point = GeoPoint(37.97, 23.73)
        val pink = 0xFFFF8DB8.toInt()
        add("  Καφές  ", "coffee", point, pink)
        add("Work", "briefcase", point)
        val rows = LocalMarkerRepository(store).markers.first()
        assertEquals(listOf("Καφές", "Work"), rows.map { it.name })
        assertEquals("coffee", rows.first().icon)
        assertEquals(pink, rows.first().color)
        assertEquals(DEFAULT_MARKER_COLOR, rows.last().color)
        assertEquals(point.latitude, rows.first().latitude, 0.0)
        assertEquals(point.longitude, rows.first().longitude, 0.0)
        assertNotEquals(rows.first().id, rows.last().id)
    }

    @Test fun updatesSavedPlaceWithoutLosingCoordinatesOrTodos() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        val point = GeoPoint(37.981, 23.732)
        AddMarkerUseCase(repo)("Old Name", "map-pin", point, DEFAULT_MARKER_COLOR)
        val markerId = repo.markers.first().single().id
        AddMarkerTodoUseCase(repo)(markerId, "Pick up keys")

        val green = 0xFF8BE28B.toInt()
        UpdateMarkerUseCase(repo)(markerId, "  New Name  ", "star", green)

        val updated = repo.markers.first().single()
        assertEquals("New Name", updated.name)
        assertEquals("star", updated.icon)
        assertEquals(green, updated.color)
        assertEquals(point.latitude, updated.latitude, 0.0)
        assertEquals(point.longitude, updated.longitude, 0.0)
        assertEquals(listOf("Pick up keys"), updated.todos.map { it.title })
    }

    @Test fun updatesSavedPlaceCoordinatesWithoutLosingTodosOrReminder() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        AddMarkerUseCase(repo)("Cafe", "coffee", GeoPoint(37.981, 23.732), DEFAULT_MARKER_COLOR)
        val markerId = repo.markers.first().single().id
        AddMarkerTodoUseCase(repo)(markerId, "Try flat white")
        SetMarkerReminderUseCase(repo)(markerId, true)

        val moved = GeoPoint(37.985, 23.741)
        UpdateMarkerUseCase(repo)(markerId, "Cafe", "coffee", DEFAULT_MARKER_COLOR, moved)

        val updated = repo.markers.first().single()
        assertEquals(moved.latitude, updated.latitude, 0.0)
        assertEquals(moved.longitude, updated.longitude, 0.0)
        assertEquals(listOf("Try flat white"), updated.todos.map { it.title })
        assertTrue(updated.remindOnArrival)
    }

    @Test fun deletesSavedPlaceAndItsTodos() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        val add = AddMarkerUseCase(repo)
        add("Place A", "map-pin", GeoPoint(37.98, 23.73))
        add("Place B", "heart", GeoPoint(37.99, 23.74))
        val markers = repo.markers.first()
        AddMarkerTodoUseCase(repo)(markers.first().id, "Task A")

        DeleteMarkerUseCase(repo)(markers.first().id)

        val remaining = repo.markers.first()
        assertEquals(1, remaining.size)
        assertEquals("Place B", remaining.single().name)
    }

    @Test fun readsLegacyMarkersWithoutColorTodosOrRemindOnArrival() = runTest {
        val legacyJson = """[{"id":"m1","name":"Home","icon":"house","latitude":37.98,"longitude":23.72}]"""
        val store = inMemoryStore(preferencesOf(stringPreferencesKey("saved_markers") to legacyJson))
        val marker = LocalMarkerRepository(store).markers.first().single()
        assertEquals(DEFAULT_MARKER_COLOR, marker.color)
        assertTrue(marker.todos.isEmpty())
        assertFalse(marker.remindOnArrival)
        assertEquals(DEFAULT_REMINDER_RADIUS_METERS, marker.radiusMeters)
    }

    @Test fun togglesRemindOnArrivalAndSavesInitialTodoAtomically() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        AddMarkerUseCase(repo)(
            name = "Pharmacy",
            icon = "pill",
            point = GeoPoint(37.98, 23.73),
            initialTodoTitle = "  Pick up prescription  ",
        )
        val created = repo.markers.first().single()
        assertFalse(created.remindOnArrival)
        assertEquals(listOf("Pick up prescription"), created.todos.map { it.title })

        val setReminder = SetMarkerReminderUseCase(repo)
        setReminder(created.id, true)
        assertTrue(repo.markers.first().single().remindOnArrival)

        setReminder(created.id, false)
        assertFalse(repo.markers.first().single().remindOnArrival)
    }

    @Test fun fallsBackToEmptyListOnCorruptJson() = runTest {
        val store = inMemoryStore(
            preferencesOf(
                stringPreferencesKey("saved_markers") to "{not valid json",
                stringPreferencesKey("general_todos") to "broken",
            ),
        )
        val repo = LocalMarkerRepository(store)
        assertTrue(repo.markers.first().isEmpty())
        assertTrue(repo.generalTodos.first().isEmpty())
    }

    @Test fun addsTogglesAndDeletesTodosForMarker() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        AddMarkerUseCase(repo)("Supermarket", "shopping-bag", GeoPoint(37.98, 23.73))
        val markerId = repo.markers.first().single().id

        val addTodo = AddMarkerTodoUseCase(repo)
        val toggleTodo = ToggleMarkerTodoUseCase(repo)
        val deleteTodo = DeleteMarkerTodoUseCase(repo)

        addTodo(markerId, "  Buy milk  ", "  Oat milk, unsweetened  ")
        addTodo(markerId, "Pick up bread")
        addTodo(markerId, "   ")

        var todos = repo.markers.first().single().todos
        assertEquals(listOf("Buy milk", "Pick up bread"), todos.map { it.title })
        assertEquals(listOf("Oat milk, unsweetened", ""), todos.map { it.notes })
        assertEquals(listOf(false, false), todos.map { it.done })

        toggleTodo(markerId, todos.first().id)
        todos = repo.markers.first().single().todos
        assertEquals(listOf(true, false), todos.map { it.done })

        deleteTodo(markerId, todos.first().id)
        todos = repo.markers.first().single().todos
        assertEquals(listOf("Pick up bread"), todos.map { it.title })
    }

    @Test fun addsTogglesAndDeletesGeneralTodos() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        val add = AddGeneralTodoUseCase(repo)
        val toggle = ToggleGeneralTodoUseCase(repo)
        val delete = DeleteGeneralTodoUseCase(repo)

        add("  Call dentist  ", "  Ask for morning slot  ")
        add("Pay electricity bill")
        add("   ")

        var todos = repo.generalTodos.first()
        assertEquals(listOf("Call dentist", "Pay electricity bill"), todos.map { it.title })
        assertEquals(listOf("Ask for morning slot", ""), todos.map { it.notes })
        assertEquals(listOf(false, false), todos.map { it.done })

        toggle(todos.first().id)
        todos = repo.generalTodos.first()
        assertEquals(listOf(true, false), todos.map { it.done })

        delete(todos.first().id)
        todos = repo.generalTodos.first()
        assertEquals(listOf("Pay electricity bill"), todos.map { it.title })
    }

    @Test fun assignsGeneralTodoToExistingMarkerPreservingState() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        AddMarkerUseCase(repo)("Bakery", "cake", GeoPoint(37.98, 23.73))
        val markerId = repo.markers.first().single().id

        AddGeneralTodoUseCase(repo)("Buy sourdough", "Whole wheat loaf")
        val generalTodo = repo.generalTodos.first().single()
        ToggleGeneralTodoUseCase(repo)(generalTodo.id)

        AssignGeneralTodoToMarkerUseCase(repo)(todoId = generalTodo.id, markerId = markerId)

        assertTrue(repo.generalTodos.first().isEmpty())
        val moved = repo.markers.first().single().todos.single()
        assertEquals(generalTodo.id, moved.id)
        assertEquals("Buy sourdough", moved.title)
        assertEquals("Whole wheat loaf", moved.notes)
        assertTrue(moved.done)
    }

    @Test fun movesGeneralTodoWhenCreatingNewMarker() = runTest {
        val repo = LocalMarkerRepository(inMemoryStore())
        AddGeneralTodoUseCase(repo)("Return books", "Before Friday")
        val generalTodo = repo.generalTodos.first().single()

        AddMarkerUseCase(repo)(
            name = "Library",
            icon = "book-open",
            point = GeoPoint(37.982, 23.735),
            initialTodoTitle = generalTodo.title,
            moveGeneralTodoId = generalTodo.id,
        )

        assertTrue(repo.generalTodos.first().isEmpty())
        val marker = repo.markers.first().single()
        assertEquals("Library", marker.name)
        val moved = marker.todos.single()
        assertEquals(generalTodo.id, moved.id)
        assertEquals("Return books", moved.title)
        assertEquals("Before Friday", moved.notes)
    }
}
