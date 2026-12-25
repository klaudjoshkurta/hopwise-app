package com.klaudjoshkurta.hopwise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetMarkerReminderUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * State holder for Home: saved markers & todos, the user's live location, arrival reminder
 * toggles, and the profile avatar.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val currentLocation: MarkerPositionUseCase,
    private val observeLocation: ObserveLocationUseCase,
    observeProfile: ObserveProfileUseCase,
    observeMarkers: ObserveMarkersUseCase,
    private val deleteMarker: DeleteMarkerUseCase,
    private val toggleMarkerTodo: ToggleMarkerTodoUseCase,
    private val deleteMarkerTodo: DeleteMarkerTodoUseCase,
    private val setMarkerReminder: SetMarkerReminderUseCase,
) : ViewModel() {

    val markers = observeMarkers()
    private val nearby = MutableStateFlow<NearbyState>(NearbyState.Idle)

    /** Live location while permission is granted; restarts automatically if granted later. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val liveLocation = nearby
        .map { it is NearbyState.Content }
        .distinctUntilChanged()
        .flatMapLatest { active ->
            if (active) observeLocation().map<GeoPoint, GeoPoint?> { it }.onStart { emit(null) }
            else flowOf(null)
        }

    val uiState: StateFlow<HomeUiState> = combine(
        nearby,
        liveLocation,
        observeProfile(),
    ) { nearbyState, live, profile ->
        HomeUiState(
            nearby = nearbyState,
            userLocation = live ?: (nearbyState as? NearbyState.Content)?.userLocation,
            avatarId = profile?.avatarId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Called once permission is granted (either just now, or already on screen open). */
    fun onLoadNearby() {
        if (nearby.value == NearbyState.Loading) return
        nearby.value = NearbyState.Loading
        viewModelScope.launch {
            nearby.value = when (val result = currentLocation()) {
                is DataResult.Failure -> when (result.error) {
                    DataError.LocationPermissionMissing -> NearbyState.PermissionDenied(permanently = false)
                    else -> NearbyState.Error(result.error)
                }
                is DataResult.Success -> NearbyState.Content(userLocation = result.data)
            }
        }
    }

    fun onSetMarkerReminder(markerId: String, enabled: Boolean) {
        viewModelScope.launch {
            try {
                setMarkerReminder(markerId, enabled)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onDeleteMarker(markerId: String) {
        viewModelScope.launch {
            try {
                deleteMarker(markerId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onToggleMarkerTodo(markerId: String, todoId: String) {
        viewModelScope.launch {
            try {
                toggleMarkerTodo(markerId, todoId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onDeleteMarkerTodo(markerId: String, todoId: String) {
        viewModelScope.launch {
            try {
                deleteMarkerTodo(markerId, todoId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onLocationPermissionDenied(permanently: Boolean) {
        nearby.value = NearbyState.PermissionDenied(permanently)
    }
}
