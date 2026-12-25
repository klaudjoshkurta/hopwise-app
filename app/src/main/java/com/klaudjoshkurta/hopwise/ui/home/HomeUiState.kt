package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint

/** Everything the Home screen draws: the map, the nearby todos tab and the places tab. */
data class HomeUiState(
    val nearby: NearbyState = NearbyState.Idle,
    /** Where to draw the user's pin and calculate nearby todos. */
    val userLocation: GeoPoint? = null,
    /** The profile avatar for the menu button; null until loaded. */
    val avatarId: String? = null,
)

/** Location state for the Nearby tab of the Home sheet. */
sealed interface NearbyState {
    /** Location not requested yet: show the explanation and a "Use my location" button. */
    data object Idle : NearbyState
    data object Loading : NearbyState
    data class PermissionDenied(val permanently: Boolean) : NearbyState
    data class Error(val error: DataError) : NearbyState
    data class Content(val userLocation: GeoPoint? = null) : NearbyState
}
