package com.klaudjoshkurta.hopwise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AssignGeneralTodoToMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveGeneralTodosUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetMarkerReminderUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleGeneralTodoUseCase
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
    private val getCurrentLocation: GetCurrentLocationUseCase,
    private val observeLocation: ObserveLocationUseCase,
    observeProfile: ObserveProfileUseCase,
    observeMarkers: ObserveMarkersUseCase,
    observeGeneralTodos: ObserveGeneralTodosUseCase,
    private val deleteMarker: DeleteMarkerUseCase,
    private val toggleMarkerTodo: ToggleMarkerTodoUseCase,
    private val deleteMarkerTodo: DeleteMarkerTodoUseCase,
    private val toggleGeneralTodo: ToggleGeneralTodoUseCase,
    private val assignGeneralTodoToMarker: AssignGeneralTodoToMarkerUseCase,
    private val setMarkerReminder: SetMarkerReminderUseCase,
) : ViewModel() {

    private val locationState = MutableStateFlow<HomeLocationState>(HomeLocationState.Idle)

    /** Live location while permission is granted; restarts automatically if granted later. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val liveLocation = locationState
        .map { it is HomeLocationState.Content }
        .distinctUntilChanged()
        .flatMapLatest { active ->
            if (active) observeLocation().map<GeoPoint, GeoPoint?> { it }.onStart { emit(null) }
            else flowOf(null)
        }

    private val loadedMarkers = observeMarkers()
        .map<List<SavedMarker>, Pair<List<SavedMarker>, Boolean>> { it to true }
        .onStart { emit(emptyList<SavedMarker>() to false) }

    val uiState: StateFlow<HomeUiState> = combine(
        locationState,
        liveLocation,
        observeProfile(),
        loadedMarkers,
        observeGeneralTodos(),
    ) { locState, live, profile, (markers, loaded), generalTodos ->
        val openGeneralTodos = generalTodos.filter { !it.done }
        val activeTodos = markers.sumOf { marker -> marker.todos.count { !it.done } } +
            openGeneralTodos.size
        HomeUiState(
            locationState = locState,
            userLocation = live ?: (locState as? HomeLocationState.Content)?.userLocation,
            userName = profile?.name.orEmpty(),
            avatarId = profile?.avatarId,
            activeTodoCount = activeTodos,
            unassignedTodos = openGeneralTodos,
            markers = markers,
            markersLoaded = loaded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Called once permission is granted (either just now, or already on screen open). */
    fun onLoadLocation() {
        if (locationState.value == HomeLocationState.Loading) return
        locationState.value = HomeLocationState.Loading
        viewModelScope.launch {
            locationState.value = when (val result = getCurrentLocation()) {
                is DataResult.Failure -> when (result.error) {
                    DataError.LocationPermissionMissing -> HomeLocationState.PermissionDenied(permanently = false)
                    else -> HomeLocationState.Error(result.error)
                }
                is DataResult.Success -> HomeLocationState.Content(userLocation = result.data)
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

    fun onToggleGeneralTodo(todoId: String) {
        viewModelScope.launch {
            try {
                toggleGeneralTodo(todoId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onAssignGeneralTodoToMarker(todoId: String, markerId: String) {
        viewModelScope.launch {
            try {
                assignGeneralTodoToMarker(todoId = todoId, markerId = markerId)
            } catch (_: IOException) {
                // Keep UI responsive on transient DataStore I/O errors.
            }
        }
    }

    fun onLocationPermissionDenied(permanently: Boolean) {
        locationState.value = HomeLocationState.PermissionDenied(permanently)
    }
}
