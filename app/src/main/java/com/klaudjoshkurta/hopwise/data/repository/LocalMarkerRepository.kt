package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class LocalMarkerRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) : MarkerRepository {
    private val key = stringPreferencesKey("saved_markers")

    private fun read(prefs: Preferences): List<SavedMarker> =
        prefs[key]?.let { Json.decodeFromString<List<SavedMarker>>(it) }.orEmpty()

    override val markers = store.data.map(::read).distinctUntilChanged()

    override suspend fun add(marker: SavedMarker) {
        store.edit { prefs ->
            prefs[key] = Json.encodeToString(read(prefs) + marker)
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

    private suspend fun updateMarker(markerId: String, transform: (SavedMarker) -> SavedMarker) {
        store.edit { prefs ->
            val updated = read(prefs).map { marker ->
                if (marker.id == markerId) transform(marker) else marker
            }
            prefs[key] = Json.encodeToString(updated)
        }
    }
}
