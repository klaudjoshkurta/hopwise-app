package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class MarkerViewModel @Inject constructor(
    private val currentPosition: MarkerPositionUseCase,
    private val addMarker: AddMarkerUseCase,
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

    fun locate() {
        if (locating || saving) return
        locating = true
        position = null
        viewModelScope.launch {
            position = currentPosition()
            locating = false
        }
    }

    fun save(name: String, icon: String, color: Int, target: GeoPoint? = null) {
        val point = target ?: (position as? DataResult.Success)?.data ?: return
        if (saving || saved || name.isBlank() || icon.isBlank()) return
        saving = true
        failed = false
        viewModelScope.launch {
            try {
                addMarker(name, icon, point, color)
                saved = true
            } catch (_: IOException) {
                failed = true
            } finally {
                saving = false
            }
        }
    }
}
