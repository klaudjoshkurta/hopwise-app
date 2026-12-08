package com.klaudjoshkurta.hopwise.ui.stops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.usecase.GetNearbyStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshBackoff
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

sealed interface FavoritesState {
    data object Loading : FavoritesState
    data object Empty : FavoritesState
    data class Content(val favorites: List<FavoriteStop>) : FavoritesState
}

sealed interface NearbyState {
    /** Location not requested yet: show the explanation and a "Use my location" button. */
    data object Idle : NearbyState
    data object Loading : NearbyState
    data class PermissionDenied(val permanently: Boolean) : NearbyState
    data class Error(val error: DataError) : NearbyState
    data object Empty : NearbyState
    data class Content(val stops: List<NearbyStop>, val isFromCache: Boolean) : NearbyState
}

data class HomeUiState(
    val favorites: FavoritesState = FavoritesState.Loading,
    val nearby: NearbyState = NearbyState.Idle,
    val isOffline: Boolean = false,
    val lastUpdatedMillis: Long? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeFavoriteStops: ObserveFavoriteStopsUseCase,
    private val refreshFavoriteArrivals: RefreshFavoriteArrivalsUseCase,
    private val getNearbyStops: GetNearbyStopsUseCase,
) : ViewModel() {

    private val nearby = MutableStateFlow<NearbyState>(NearbyState.Idle)

    /** Refreshes favorites' arrivals while Home is visible; less often than stop detail. */
    private val favoritesRefresh = flow {
        emit(RefreshStatus.Running)
        val backoff = RefreshBackoff(interval = FAVORITES_REFRESH_INTERVAL)
        while (true) {
            val result = refreshFavoriteArrivals()
            emit(result.toRefreshStatus())
            delay(backoff.nextDelay(result))
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        observeFavoriteStops(),
        favoritesRefresh,
        nearby,
    ) { favorites, refreshStatus, nearbyState ->
        HomeUiState(
            favorites = if (favorites.isEmpty()) FavoritesState.Empty else FavoritesState.Content(favorites),
            nearby = nearbyState,
            isOffline = favorites.isNotEmpty() && refreshStatus.isOffline,
            lastUpdatedMillis = favorites.mapNotNull { it.lastUpdatedMillis }.maxOrNull(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Called once permission is granted (either just now, or already on screen open). */
    fun onLoadNearby() {
        if (nearby.value == NearbyState.Loading) return
        nearby.value = NearbyState.Loading
        viewModelScope.launch {
            nearby.value = when (val result = getNearbyStops()) {
                is DataResult.Failure -> when (result.error) {
                    DataError.LocationPermissionMissing -> NearbyState.PermissionDenied(permanently = false)
                    else -> NearbyState.Error(result.error)
                }
                is DataResult.Success ->
                    if (result.data.stops.isEmpty()) NearbyState.Empty
                    else NearbyState.Content(result.data.stops, result.data.isFromCache)
            }
        }
    }

    fun onLocationPermissionDenied(permanently: Boolean) {
        nearby.value = NearbyState.PermissionDenied(permanently)
    }

    private companion object {
        val FAVORITES_REFRESH_INTERVAL = 60.seconds
    }
}
