package com.klaudjoshkurta.hopwise.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AddGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddTodoUiState(
    val markers: List<SavedMarker> = emptyList(),
    val userLocation: GeoPoint? = null,
    val saving: Boolean = false,
    val failed: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class AddTodoViewModel @Inject constructor(
    observeMarkers: ObserveMarkersUseCase,
    private val getCurrentLocation: GetCurrentLocationUseCase,
    private val addMarkerTodo: AddMarkerTodoUseCase,
    private val addGeneralTodo: AddGeneralTodoUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {

    private val localState = MutableStateFlow(AddTodoUiState())

    val uiState: StateFlow<AddTodoUiState> = combine(
        observeMarkers(),
        localState,
    ) { markers, state ->
        state.copy(markers = markers)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddTodoUiState())

    private var locating = false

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

    fun save(title: String, notes: String, targetMarkerId: String?) {
        val current = localState.value
        if (current.saving || current.saved || title.isBlank()) return
        localState.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            try {
                if (targetMarkerId != null) {
                    addMarkerTodo(targetMarkerId, title, notes)
                } else {
                    addGeneralTodo(title, notes)
                }
                localState.update { it.copy(saved = true) }
            } catch (_: IOException) {
                localState.update { it.copy(failed = true) }
            } finally {
                localState.update { it.copy(saving = false) }
            }
        }
    }
}
