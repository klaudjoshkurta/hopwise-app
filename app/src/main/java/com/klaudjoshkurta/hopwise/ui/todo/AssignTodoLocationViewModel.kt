package com.klaudjoshkurta.hopwise.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AssignGeneralTodoToMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveGeneralTodosUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssignTodoLocationUiState(
    val markers: List<SavedMarker> = emptyList(),
    val userLocation: GeoPoint? = null,
    val assigning: Boolean = false,
    val failed: Boolean = false,
    val assigned: Boolean = false,
)

@HiltViewModel
class AssignTodoLocationViewModel @Inject constructor(
    private val observeGeneralTodos: ObserveGeneralTodosUseCase,
    observeMarkers: ObserveMarkersUseCase,
    private val getCurrentLocation: GetCurrentLocationUseCase,
    private val assignGeneralTodoToMarker: AssignGeneralTodoToMarkerUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {

    private val localState = MutableStateFlow(AssignTodoLocationUiState())

    val uiState: StateFlow<AssignTodoLocationUiState> = combine(
        observeMarkers(),
        localState,
    ) { markers, state ->
        state.copy(markers = markers)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AssignTodoLocationUiState())

    private var locating = false

    fun observeTodo(todoId: String): Flow<MarkerTodo?> =
        observeGeneralTodos().map { list -> list.firstOrNull { it.id == todoId } }

    fun loadLocation() {
        if (locating || localState.value.userLocation != null) return
        locating = true
        viewModelScope.launch {
            val point = getCurrentLocation.orNull()
            if (point != null) {
                localState.update { it.copy(userLocation = point) }
            }
            locating = false
        }
    }

    suspend fun searchPlaces(query: String, bias: GeoPoint?): DataResult<List<PlaceSearchResult>> =
        searchPlacesUseCase(query = query, bias = bias)

    fun assignToMarker(todoId: String, markerId: String) {
        val current = localState.value
        if (current.assigning || current.assigned) return
        localState.update { it.copy(assigning = true, failed = false) }
        viewModelScope.launch {
            try {
                assignGeneralTodoToMarker(todoId = todoId, markerId = markerId)
                localState.update { it.copy(assigned = true) }
            } catch (_: IOException) {
                localState.update { it.copy(failed = true) }
            } finally {
                localState.update { it.copy(assigning = false) }
            }
        }
    }
}
