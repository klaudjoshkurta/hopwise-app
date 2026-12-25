package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.UpdateMarkerUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class MarkerViewModel @Inject constructor(
    private val currentPosition: MarkerPositionUseCase,
    private val observeMarkers: ObserveMarkersUseCase,
    private val addMarker: AddMarkerUseCase,
    private val updateMarker: UpdateMarkerUseCase,
    private val searchPlacesUseCase: SearchPlacesUseCase,
) : ViewModel() {
    var position by mutableStateOf<DataResult<GeoPoint>?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var saved by mutableStateOf(false)
        private set
    private var locating = false

    fun observeMarker(markerId: String): Flow<SavedMarker?> =
        observeMarkers().map { list -> list.firstOrNull { it.id == markerId } }

    fun locate() {
        if (locating || saving) return
        locating = true
        position = null
        viewModelScope.launch {
            position = currentPosition()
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
        val point = target ?: (position as? DataResult.Success)?.data ?: return
        if (saving || saved || name.isBlank() || icon.isBlank()) return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                addMarker(name, icon, point, color, initialTodoTitle, initialTodoNotes, moveGeneralTodoId)
                saved = true
            } catch (_: IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }

    fun update(markerId: String, name: String, icon: String, color: Int, point: GeoPoint? = null) {
        if (saving || saved || name.isBlank() || icon.isBlank()) return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                updateMarker(markerId, name, icon, color, point)
                saved = true
            } catch (_: IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }
}
