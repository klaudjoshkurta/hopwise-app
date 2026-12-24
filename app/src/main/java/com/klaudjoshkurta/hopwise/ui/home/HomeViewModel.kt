package com.klaudjoshkurta.hopwise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.errorOrNull
import com.klaudjoshkurta.hopwise.domain.model.isOffline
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
import com.klaudjoshkurta.hopwise.ui.common.errorOrNull
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * State holder for Home: favourites, nearby stops (after location permission), the pins in the
 * visible map area, and the live user location. Arrivals for favourites and nearby stops refresh
 * in the background while Home is on screen.
 */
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
    observeMarkers: ObserveMarkersUseCase,
    private val toggleMarkerTodo: ToggleMarkerTodoUseCase,
    private val deleteMarkerTodo: DeleteMarkerTodoUseCase,
) : ViewModel() {

    val markers = observeMarkers()
    private val nearby = MutableStateFlow<NearbyState>(NearbyState.Idle)
    private val mapStops = MutableStateFlow<List<Stop>>(emptyList())
    /** Why stops for the map area couldn't be looked up; null when they could. */
    private val mapStopsError = MutableStateFlow<DataError?>(null)
    /** Set when a whole round of nearby-arrival refreshes failed. */
    private val nearbyRefreshError = MutableStateFlow<DataError?>(null)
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
     * every [NEARBY_REFRESH_INTERVAL], a few at a time, backing off while every refresh in a round
     * fails. A new set of nearby stops restarts both.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val nearbyArrivals = nearby
        .map { state -> (state as? NearbyState.Content)?.stops?.map { it.stop.code }.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { codes ->
            if (codes.isEmpty()) {
                nearbyRefreshError.value = null
                return@flatMapLatest flowOf(emptyMap())
            }
            channelFlow {
                launch {
                    val gate = Semaphore(MAX_CONCURRENT_ARRIVAL_REFRESHES)
                    val backoff = RefreshBackoff(interval = NEARBY_REFRESH_INTERVAL)
                    while (true) {
                        val results = coroutineScope {
                            codes.map { code -> async { gate.withPermit { refreshArrivals(code) } } }.awaitAll()
                        }
                        // One stop failing is noise; all of them failing means the service is down or we're offline.
                        val roundResult = results.firstOrNull { it is DataResult.Success }
                            ?: results.firstOrNull { (it as? DataResult.Failure)?.error == DataError.RateLimited }
                            ?: results.first()
                        nearbyRefreshError.value = roundResult.errorOrNull
                        delay(backoff.nextDelay(roundResult))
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
            favoritesRefreshError = refreshStatus.errorOrNull?.takeIf { favorites.isNotEmpty() && !it.isOffline },
            lastUpdatedMillis = favorites.mapNotNull { it.lastUpdatedMillis }.maxOrNull(),
            nearbyArrivals = arrivals,
            favoriteStopCodes = favorites.mapTo(HashSet()) { it.stop.code },
        )
    }.combine(liveLocation) { state, live ->
        state.copy(userLocation = live ?: (state.nearby as? NearbyState.Content)?.userLocation)
    }.combine(observeProfile()) { state, profile ->
        state.copy(avatarId = profile?.avatarId)
    }.combine(combine(mapStopsError, nearbyRefreshError, ::Pair)) { state, (mapError, nearbyError) ->
        state.copy(mapStopsError = mapError, nearbyRefreshError = nearbyError)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Loads stops for the rectangle on screen. Small pans of the same area are ignored. */
    fun onVisibleBounds(bounds: MapBounds) {
        val snapped = bounds.snapped()
        if (snapped == requestedBounds) return
        requestedBounds = snapped
        boundsJob?.cancel()
        boundsJob = viewModelScope.launch {
            delay(BOUNDS_DEBOUNCE)
            loadMapStops(snapped, force = false)
        }
    }

    /** The map's "Try again": looks the area up again now, even while lookups are paused. */
    fun onRetryMapStops() {
        val bounds = requestedBounds ?: return
        boundsJob?.cancel()
        boundsJob = viewModelScope.launch { loadMapStops(bounds, force = true) }
    }

    /**
     * Pins for [bounds]. While the lookup fails, the error shows on the map and the same area is
     * tried again with growing delays, until it works or the user moves the map.
     */
    private suspend fun loadMapStops(bounds: MapBounds, force: Boolean) {
        val backoff = RefreshBackoff(interval = MAP_RETRY_INTERVAL, maxDelay = MAP_RETRY_MAX_DELAY)
        var forceNext = force
        while (true) {
            val result = getStopsInBounds(bounds, forceNext)
            forceNext = false
            // Add to the pins we already have instead of replacing them: every change to the
            // map's data makes MapLibre fade all pins out and back in.
            val merged = LinkedHashMap<String, Stop>()
            mapStops.value.associateByTo(merged) { it.code }
            result.stops.associateByTo(merged) { it.code }
            if (merged.size != mapStops.value.size) mapStops.value = merged.values.toList()
            mapStopsError.value = result.error
            val error = result.error ?: return
            delay(backoff.nextDelay(DataResult.Failure(error)))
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
                    NearbyState.Content(result.data.stops, result.data.isFromCache, result.data.origin)
            }
        }
    }

    fun onToggleFavorite(stopCode: String) {
        viewModelScope.launch { toggleFavoriteStop(stopCode) }
    }

    fun onToggleMarkerTodo(markerId: String, todoId: String) {
        viewModelScope.launch { toggleMarkerTodo(markerId, todoId) }
    }

    fun onDeleteMarkerTodo(markerId: String, todoId: String) {
        viewModelScope.launch { deleteMarkerTodo(markerId, todoId) }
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
        val BOUNDS_DEBOUNCE = 600.milliseconds
        val MAP_RETRY_INTERVAL = 10.seconds
        val MAP_RETRY_MAX_DELAY = 2.minutes
        const val BOUNDS_SNAP = 400.0
    }
}
