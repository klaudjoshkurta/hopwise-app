package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker

/** Everything the Home screen draws: the map, the Places sheet, and the active place checklist. */
data class HomeUiState(
    val locationState: HomeLocationState = HomeLocationState.Idle,
    /** Live or last-known user position for the blue dot and distance sorting. */
    val userLocation: GeoPoint? = null,
    /** The user's display name for the Places sheet header pill; empty until loaded. */
    val userName: String = "",
    /** The profile avatar for the menu button; null until loaded. */
    val avatarId: String? = null,
    /** Total incomplete todos across saved places and general todos. */
    val activeTodoCount: Int = 0,
    /** Incomplete unassigned (general) todos that can be dragged straight onto a place. */
    val unassignedTodos: List<MarkerTodo> = emptyList(),
    /** Saved places displayed on the map and in the Places sheet. */
    val markers: List<SavedMarker> = emptyList(),
    /** True once the initial emission from local storage has completed. */
    val markersLoaded: Boolean = false,
)

/** Location lookup state for Home. */
sealed interface HomeLocationState {
    data object Idle : HomeLocationState
    data object Loading : HomeLocationState
    data class PermissionDenied(val permanently: Boolean) : HomeLocationState
    data class Error(val error: DataError) : HomeLocationState
    data class Content(val userLocation: GeoPoint? = null) : HomeLocationState
}

/** Result of resolving a notification deep-link [pendingMarkerId] against [HomeUiState]. */
sealed interface PendingMarkerResolution {
    /** Still waiting for the initial markers list from local storage. */
    data object Waiting : PendingMarkerResolution

    /** Target marker exists and should be focused & opened. */
    data class Open(val marker: SavedMarker) : PendingMarkerResolution

    /** Target marker no longer exists; clear the pending deep-link cleanly. */
    data object NotFound : PendingMarkerResolution
}

fun resolvePendingMarker(
    pendingMarkerId: String?,
    markers: List<SavedMarker>,
    markersLoaded: Boolean,
): PendingMarkerResolution {
    if (pendingMarkerId == null) return PendingMarkerResolution.Waiting
    if (!markersLoaded) return PendingMarkerResolution.Waiting
    val found = markers.firstOrNull { it.id == pendingMarkerId }
    return if (found != null) PendingMarkerResolution.Open(found) else PendingMarkerResolution.NotFound
}
