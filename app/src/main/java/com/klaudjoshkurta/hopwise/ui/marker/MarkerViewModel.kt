package com.klaudjoshkurta.hopwise.ui.marker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.UpdateMarkerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MarkerUiState(
    val position: DataResult<GeoPoint>? = null,
    val saving: Boolean = false,
    val failed: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class MarkerViewModel @Inject constructor(
    private val getCurrentLocation: GetCurrentLocationUseCase,
    private val observeMarkers: ObserveMarkersUseCase,
    private val addMarker: AddMarkerUseCase,
    private val updateMarker: UpdateMarkerUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarkerUiState())
    val uiState: StateFlow<MarkerUiState> = _uiState.asStateFlow()

    private var locating = false

    fun observeMarker(markerId: String): Flow<SavedMarker?> =
        observeMarkers().map { list -> list.firstOrNull { it.id == markerId } }

    fun locate() {
        if (locating || _uiState.value.saving) return
        locating = true
        _uiState.update { it.copy(position = null) }
        viewModelScope.launch {
            val result = getCurrentLocation()
            _uiState.update { it.copy(position = result) }
            locating = false
        }
    }

    suspend fun searchPlaces(query: String, bias: GeoPoint?): DataResult<List<PlaceSearchResult>> =
        searchPlacesUseCase(query = query, bias = bias)

    fun save(
        name: String,
        icon: String,
        color: Int,
        target: GeoPoint? = null,
        initialTodoTitle: String? = null,
        initialTodoNotes: String = "",
        moveGeneralTodoId: String? = null,
    ) {
        val current = _uiState.value
        val point = target ?: (current.position as? DataResult.Success)?.data ?: return
        if (current.saving || current.saved || name.isBlank() || icon.isBlank()) return
        _uiState.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            try {
                addMarker(name, icon, point, color, initialTodoTitle, initialTodoNotes, moveGeneralTodoId)
                _uiState.update { it.copy(saved = true) }
            } catch (_: IOException) {
                _uiState.update { it.copy(failed = true) }
            } finally {
                _uiState.update { it.copy(saving = false) }
            }
        }
    }

    fun update(markerId: String, name: String, icon: String, color: Int, point: GeoPoint? = null) {
        val current = _uiState.value
        if (current.saving || current.saved || name.isBlank() || icon.isBlank()) return
        _uiState.update { it.copy(saving = true, failed = false) }
        viewModelScope.launch {
            try {
                updateMarker(markerId, name, icon, color, point)
                _uiState.update { it.copy(saved = true) }
            } catch (_: IOException) {
                _uiState.update { it.copy(failed = true) }
            } finally {
                _uiState.update { it.copy(saving = false) }
            }
        }
    }
}
