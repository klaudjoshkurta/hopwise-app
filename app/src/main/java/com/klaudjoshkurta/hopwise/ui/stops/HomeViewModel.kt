package com.klaudjoshkurta.hopwise.ui.stops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.usecase.GetNearbyStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopsInBoundsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.AddRecentStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshBackoff
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration.Companion.milliseconds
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
    data class Content(
        val stops: List<NearbyStop>,
        val isFromCache: Boolean,
        val userLocation: GeoPoint? = null,
    ) : NearbyState
}

data class HomeUiState(
    val favorites: FavoritesState = FavoritesState.Loading,
    val nearby: NearbyState = NearbyState.Idle,
    val mapStops: List<Stop> = emptyList(),
    val isOffline: Boolean = false,
    val lastUpdatedMillis: Long? = null,
    /** Cached arrivals for each nearby stop, by stop code. Missing until the first read. */
    val nearbyArrivals: Map<String, Cached<List<Arrival>>> = emptyMap(),
    val favoriteStopCodes: Set<String> = emptySet(),
    /** Where to draw the user's pin: the live location, else the fix nearby stops came from. */
    val userLocation: GeoPoint? = null,
    /** The profile avatar for the menu button; null until loaded. */
    val avatarId: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeFavoriteStops: ObserveFavoriteStopsUseCase,
    private val refreshFavoriteArrivals: RefreshFavoriteArrivalsUseCase,
    private val getNearbyStops: GetNearbyStopsUseCase,
    private val getStopsInBounds: GetStopsInBoundsUseCase,
    private val getStopArrivals: GetStopArrivalsUseCase,
    private val refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
    private val addRecentStop: AddRecentStopUseCase,
    private val observeLocation: ObserveLocationUseCase,
    observeProfile: ObserveProfileUseCase,
) : ViewModel() {

    private val nearby = MutableStateFlow<NearbyState>(NearbyState.Idle)
    private val mapStops = MutableStateFlow<List<Stop>>(emptyList())
    private var boundsJob: Job? = null
    private var requestedBounds: MapBounds? = null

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

    /**
     * Cached arrivals of the nearby stops, kept fresh while Home is visible: each stop is refreshed
     * every [NEARBY_REFRESH_INTERVAL], a few at a time. A new set of nearby stops restarts both.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val nearbyArrivals = nearby
        .map { state -> (state as? NearbyState.Content)?.stops?.map { it.stop.code }.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { codes ->
            if (codes.isEmpty()) return@flatMapLatest flowOf(emptyMap())
            channelFlow {
                launch {
                    val gate = Semaphore(MAX_CONCURRENT_ARRIVAL_REFRESHES)
                    while (true) {
                        coroutineScope {
                            codes.forEach { code -> launch { gate.withPermit { refreshArrivals(code) } } }
                        }
                        delay(NEARBY_REFRESH_INTERVAL)
                    }
                }
                combine(codes.map { code -> getStopArrivals(code).map { code to it } }) { it.toMap() }
                    .collect { send(it) }
            }
        }
        .onStart { emit(emptyMap()) }

    /**
     * Live location for the user's pin. Only runs once permission was granted (nearby stops loaded)
     * and while Home is visible, so location updates stop in the background.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val liveLocation = nearby
        .map { it is NearbyState.Content }
        .distinctUntilChanged()
        .flatMapLatest { hasLocation ->
            if (hasLocation) observeLocation().map<GeoPoint, GeoPoint?> { it } else flowOf(null)
        }
        .onStart { emit(null) }

    val uiState: StateFlow<HomeUiState> = combine(
        observeFavoriteStops(),
        favoritesRefresh,
        nearby,
        mapStops,
        nearbyArrivals,
    ) { favorites, refreshStatus, nearbyState, stops, arrivals ->
        HomeUiState(
            favorites = if (favorites.isEmpty()) FavoritesState.Empty else FavoritesState.Content(favorites),
            nearby = nearbyState,
            mapStops = stops,
            isOffline = favorites.isNotEmpty() && refreshStatus.isOffline,
            lastUpdatedMillis = favorites.mapNotNull { it.lastUpdatedMillis }.maxOrNull(),
            nearbyArrivals = arrivals,
            favoriteStopCodes = favorites.mapTo(HashSet()) { it.stop.code },
        )
    }.combine(liveLocation) { state, live ->
        state.copy(userLocation = live ?: (state.nearby as? NearbyState.Content)?.userLocation)
    }.combine(observeProfile()) { state, profile ->
        state.copy(avatarId = profile?.avatarId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Loads OASA stops for the rectangle on screen. Small pans of the same area are ignored. */
    fun onVisibleBounds(bounds: MapBounds) {
        val snapped = bounds.snapped()
        if (snapped == requestedBounds) return
        requestedBounds = snapped
        boundsJob?.cancel()
        boundsJob = viewModelScope.launch {
            delay(BOUNDS_DEBOUNCE)
            when (val result = getStopsInBounds(snapped)) {
                // Add to the pins we already have instead of replacing them: every change to the
                // map's data makes MapLibre fade all pins out and back in.
                is DataResult.Success -> {
                    val merged = LinkedHashMap<String, Stop>()
                    mapStops.value.associateByTo(merged) { it.code }
                    result.data.associateByTo(merged) { it.code }
                    if (merged.size != mapStops.value.size) mapStops.value = merged.values.toList()
                }
                is DataResult.Failure -> Unit
            }
        }
    }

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
                    else NearbyState.Content(result.data.stops, result.data.isFromCache, result.data.origin)
            }
        }
    }

    fun onToggleFavorite(stopCode: String) {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }

    /** A pin tapped on the map: it joins the recent stops search shows. */
    fun onMapStopOpened(stopCode: String) {
        viewModelScope.launch { addRecentStop(stopCode) }
    }

    fun onLocationPermissionDenied(permanently: Boolean) {
        nearby.value = NearbyState.PermissionDenied(permanently)
    }

    /**
     * About 280 m. Pans smaller than this reuse the stops already requested. Edges snap outward, so
     * the requested rectangle always covers the whole screen and pins at the edges aren't dropped.
     */
    private fun MapBounds.snapped(): MapBounds = MapBounds(
        south = floor(south * BOUNDS_SNAP) / BOUNDS_SNAP,
        west = floor(west * BOUNDS_SNAP) / BOUNDS_SNAP,
        north = ceil(north * BOUNDS_SNAP) / BOUNDS_SNAP,
        east = ceil(east * BOUNDS_SNAP) / BOUNDS_SNAP,
    )

    private companion object {
        val FAVORITES_REFRESH_INTERVAL = 60.seconds
        val NEARBY_REFRESH_INTERVAL = 30.seconds
        const val MAX_CONCURRENT_ARRIVAL_REFRESHES = 4
        val BOUNDS_DEBOUNCE = 400.milliseconds
        const val BOUNDS_SNAP = 400.0
    }
}
