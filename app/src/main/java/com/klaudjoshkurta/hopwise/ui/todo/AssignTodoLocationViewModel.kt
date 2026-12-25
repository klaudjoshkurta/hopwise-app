package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AssignGeneralTodoToMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveGeneralTodosUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AssignTodoLocationViewModel @Inject constructor(
    private val observeGeneralTodos: ObserveGeneralTodosUseCase,
    observeMarkers: ObserveMarkersUseCase,
    private val currentPosition: MarkerPositionUseCase,
    private val assignGeneralTodoToMarker: AssignGeneralTodoToMarkerUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {

    val markers: StateFlow<List<SavedMarker>> = observeMarkers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var userLocation by mutableStateOf<GeoPoint?>(null)
        private set
    var assigning by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var assigned by mutableStateOf(false)
        private set

    private var locating = false

    fun observeTodo(todoId: String): Flow<MarkerTodo?> =
        observeGeneralTodos().map { list -> list.firstOrNull { it.id == todoId } }

    fun loadLocation() {
        if (locating || userLocation != null) return
        locating = true
        viewModelScope.launch {
            val result = currentPosition()
            if (result is DataResult.Success) {
                userLocation = result.data
            }
            locating = false
        }
    }

    suspend fun searchPlaces(query: String, bias: GeoPoint?): DataResult<List<PlaceSearchResult>> =
        searchPlacesUseCase(query = query, bias = bias)

    fun assignToMarker(todoId: String, markerId: String) {
        if (assigning || assigned) return
        assigning = true
        failed = false
        viewModelScope.launch {
            try {
                assignGeneralTodoToMarker(todoId = todoId, markerId = markerId)
                assigned = true
            } catch (_: IOException) {
                failed = true
            } finally {
                assigning = false
            }
        }
    }
}
