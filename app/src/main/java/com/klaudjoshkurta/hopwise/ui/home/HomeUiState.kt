package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.Stop

/** Everything the Home screen draws: the map, the nearby list and the favourites list. */
data class HomeUiState(
    val favorites: FavoritesState = FavoritesState.Loading,
    val nearby: NearbyState = NearbyState.Idle,
    /** OASA stops loaded for the map so far (grows as the user pans). */
    val mapStops: List<Stop> = emptyList(),
    /** Favourites' arrivals couldn't be refreshed because we're offline. */
    val isOffline: Boolean = false,
    val lastUpdatedMillis: Long? = null,
    /** Cached arrivals for each nearby stop, by stop code. Missing until the first read. */
    val nearbyArrivals: Map<String, Cached<List<Arrival>>> = emptyMap(),
    val favoriteStopCodes: Set<String> = emptySet(),
    /** Where to draw the user's pin: the live location, else the fix nearby stops came from. */
    val userLocation: GeoPoint? = null,
    /** The profile avatar for the menu button; null until loaded. */
    val avatarId: String? = null,
    /** Favourites' arrivals failed to refresh for a reason other than being offline. */
    val favoritesRefreshError: DataError? = null,
    /** Every nearby stop's arrivals failed to refresh in the latest round. */
    val nearbyRefreshError: DataError? = null,
    /** Stops for the map area couldn't be looked up, so pins may be missing. */
    val mapStopsError: DataError? = null,
)

/** The Favorites tab of the Home sheet. */
sealed interface FavoritesState {
    data object Loading : FavoritesState
    data object Empty : FavoritesState
    data class Content(val favorites: List<FavoriteStop>) : FavoritesState
}

/** The Nearby tab of the Home sheet, driven by location permission and the nearby-stops lookup. */
sealed interface NearbyState {
    /** Location not requested yet: show the explanation and a "Use my location" button. */
    data object Idle : NearbyState
    data object Loading : NearbyState
    data class PermissionDenied(val permanently: Boolean) : NearbyState
    data class Error(val error: DataError) : NearbyState
    data object Empty : NearbyState
    data class Content(
        val stops: List<NearbyStop>,
        val isFromCache: Boolean,
        val userLocation: GeoPoint? = null,
    ) : NearbyState
}
