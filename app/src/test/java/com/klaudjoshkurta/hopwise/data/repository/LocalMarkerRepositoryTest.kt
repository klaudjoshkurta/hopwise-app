package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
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

    @Test fun readsLegacyMarkersWithoutColorOrTodos() = runTest {
        val legacyJson = """[{"id":"m1","name":"Home","icon":"house","latitude":37.98,"longitude":23.72}]"""
        val store = inMemoryStore(preferencesOf(stringPreferencesKey("saved_markers") to legacyJson))
        val marker = LocalMarkerRepository(store).markers.first().single()
        assertEquals(DEFAULT_MARKER_COLOR, marker.color)
        assertTrue(marker.todos.isEmpty())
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
}
