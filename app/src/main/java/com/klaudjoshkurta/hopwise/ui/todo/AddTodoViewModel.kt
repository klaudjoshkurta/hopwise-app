package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AddGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AddTodoViewModel @Inject constructor(
    observeMarkers: ObserveMarkersUseCase,
    private val currentPosition: MarkerPositionUseCase,
    private val addMarkerTodo: AddMarkerTodoUseCase,
    private val addGeneralTodo: AddGeneralTodoUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {

    val markers: StateFlow<List<SavedMarker>> = observeMarkers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var userLocation by mutableStateOf<GeoPoint?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set

    private var locating = false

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

    fun save(title: String, notes: String, targetMarkerId: String?) {
        if (saving || saved || title.isBlank()) return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                if (targetMarkerId != null) {
                    addMarkerTodo(targetMarkerId, title, notes)
                } else {
                    addGeneralTodo(title, notes)
                }
                saved = true
            } catch (_: IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }
}
