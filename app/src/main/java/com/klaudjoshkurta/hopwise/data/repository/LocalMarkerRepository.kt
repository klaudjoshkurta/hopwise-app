package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class LocalMarkerRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) : MarkerRepository {
    private val key = stringPreferencesKey("saved_markers")
    private val generalTodosKey = stringPreferencesKey("general_todos")

    private fun read(prefs: Preferences): List<SavedMarker> =
        prefs[key]?.let { raw ->
            try {
                Json.decodeFromString<List<SavedMarker>>(raw)
            } catch (_: SerializationException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        }.orEmpty()

    private fun readGeneralTodos(prefs: Preferences): List<MarkerTodo> =
        prefs[generalTodosKey]?.let { raw ->
            try {
                Json.decodeFromString<List<MarkerTodo>>(raw)
            } catch (_: SerializationException) {
                emptyList()
            } catch (_: IllegalArgumentException) {
                emptyList()
            }
        }.orEmpty()

    override val markers = store.data.map(::read).distinctUntilChanged()

    override val generalTodos = store.data.map(::readGeneralTodos).distinctUntilChanged()

    override suspend fun add(marker: SavedMarker) {
        store.edit { prefs ->
            prefs[key] = Json.encodeToString(read(prefs) + marker)
        }
    }

    override suspend fun update(markerId: String, name: String, icon: String, color: Int, point: GeoPoint?) {
        updateMarker(markerId) { marker ->
            marker.copy(
                name = name,
                icon = icon,
                color = color,
                latitude = point?.latitude ?: marker.latitude,
                longitude = point?.longitude ?: marker.longitude,
            )
        }
    }

    override suspend fun setRemindOnArrival(markerId: String, enabled: Boolean) {
        updateMarker(markerId) { marker ->
            marker.copy(remindOnArrival = enabled)
        }
    }

    override suspend fun delete(markerId: String) {
        store.edit { prefs ->
            val updated = read(prefs).filterNot { it.id == markerId }
            prefs[key] = Json.encodeToString(updated)
        }
    }

    override suspend fun addTodo(markerId: String, todo: MarkerTodo) {
        updateMarker(markerId) { it.copy(todos = it.todos + todo) }
    }

    override suspend fun toggleTodo(markerId: String, todoId: String) {
        updateMarker(markerId) { marker ->
            marker.copy(
                todos = marker.todos.map { todo ->
                    if (todo.id == todoId) todo.copy(done = !todo.done) else todo
                },
            )
        }
    }

    override suspend fun deleteTodo(markerId: String, todoId: String) {
        updateMarker(markerId) { marker ->
            marker.copy(todos = marker.todos.filterNot { it.id == todoId })
        }
    }

    override suspend fun addGeneralTodo(todo: MarkerTodo) {
        store.edit { prefs ->
            prefs[generalTodosKey] = Json.encodeToString(readGeneralTodos(prefs) + todo)
        }
    }

    override suspend fun toggleGeneralTodo(todoId: String) {
        store.edit { prefs ->
            val updated = readGeneralTodos(prefs).map { todo ->
                if (todo.id == todoId) todo.copy(done = !todo.done) else todo
            }
            prefs[generalTodosKey] = Json.encodeToString(updated)
        }
    }

    override suspend fun deleteGeneralTodo(todoId: String) {
        store.edit { prefs ->
            val updated = readGeneralTodos(prefs).filterNot { it.id == todoId }
            prefs[generalTodosKey] = Json.encodeToString(updated)
        }
    }

    override suspend fun assignGeneralTodoToMarker(todoId: String, markerId: String) {
        store.edit { prefs ->
            val general = readGeneralTodos(prefs)
            val todo = general.firstOrNull { it.id == todoId } ?: return@edit
            val currentMarkers = read(prefs)
            if (currentMarkers.none { it.id == markerId }) return@edit

            val updatedMarkers = currentMarkers.map { marker ->
                if (marker.id == markerId) marker.copy(todos = marker.todos + todo) else marker
            }
            prefs[key] = Json.encodeToString(updatedMarkers)
            prefs[generalTodosKey] = Json.encodeToString(general.filterNot { it.id == todoId })
        }
    }

    override suspend fun addWithGeneralTodo(marker: SavedMarker, generalTodoId: String) {
        store.edit { prefs ->
            val general = readGeneralTodos(prefs)
            val todo = general.firstOrNull { it.id == generalTodoId }
            val markerWithTodo = if (todo != null) {
                marker.copy(todos = marker.todos + todo)
            } else {
                marker
            }
            prefs[key] = Json.encodeToString(read(prefs) + markerWithTodo)
            if (todo != null) {
                prefs[generalTodosKey] = Json.encodeToString(general.filterNot { it.id == generalTodoId })
            }
        }
    }

    private suspend fun updateMarker(markerId: String, transform: (SavedMarker) -> SavedMarker) {
        store.edit { prefs ->
            val updated = read(prefs).map { marker ->
                if (marker.id == markerId) transform(marker) else marker
            }
            prefs[key] = Json.encodeToString(updated)
        }
    }
}
