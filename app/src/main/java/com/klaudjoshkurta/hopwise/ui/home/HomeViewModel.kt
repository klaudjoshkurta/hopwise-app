package com.klaudjoshkurta.hopwise.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ResolveMapStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState
import com.klaudjoshkurta.hopwise.ui.stopdetail.stopStateFlow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** The bottom sheet for a tapped map stop. */
sealed interface StopSheetState {
    /** The OpenStreetMap stop that was tapped (position and name). */
    val mapStop: MapBusStop

    /** Looking up the OASA stop behind the tapped marker. */
    data class Resolving(override val mapStop: MapBusStop) : StopSheetState

    /** OASA has no stop at this place, so there are no live arrivals for it. */
    data class NotFound(override val mapStop: MapBusStop) : StopSheetState

    /** The lookup failed (e.g. offline with nothing cached nearby). */
    data class Failed(override val mapStop: MapBusStop, val error: DataError) : StopSheetState

    /** Matched: the OASA stop with live arrivals, as on the stop screen. */
    data class Found(override val mapStop: MapBusStop, val stop: StopDetailUiState) : StopSheetState
}

data class HomeUiState(
    /** True when zoomed out too far for bus stops to show: the map shows a "zoom in" hint instead. */
    val zoomInToSeeStops: Boolean = false,
    /** The sheet for the tapped stop; null when it's closed. */
    val stopSheet: StopSheetState? = null,
)

/**
 * Home: the map of bus stops and the sheet for a tapped stop. Markers come from OpenStreetMap
 * (in the map tiles), so the only network work here is matching a tapped stop to OASA.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val resolveMapStop: ResolveMapStopUseCase,
    private val getStopArrivals: GetStopArrivalsUseCase,
    private val observeStop: ObserveStopUseCase,
    private val observeIsFavorite: ObserveIsFavoriteUseCase,
    private val refreshArrivals: RefreshArrivalsUseCase,
    private val toggleFavoriteStop: ToggleFavoriteStopUseCase,
) : ViewModel() {

    private val zoom = MutableStateFlow<Double?>(null)
    private val selection = MutableStateFlow<Selection?>(null)
    private val retryRequests = Channel<Unit>(Channel.CONFLATED)

    /** A tap on the map; [attempt] changes on "try again" so a failed lookup runs again. */
    private data class Selection(val mapStop: MapBusStop, val attempt: Int = 0)

    private val stopSheet = selection.flatMapLatest { current ->
        if (current == null) flowOf(null) else sheetFor(current.mapStop)
    }

    val uiState: StateFlow<HomeUiState> = combine(zoom, stopSheet) { zoom, sheet ->
        HomeUiState(
            zoomInToSeeStops = zoom != null && zoom < MIN_STOPS_ZOOM,
            stopSheet = sheet,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun sheetFor(mapStop: MapBusStop): Flow<StopSheetState> = flow {
        emit(StopSheetState.Resolving(mapStop))
        when (val result = resolveMapStop(mapStop)) {
            is DataResult.Failure -> emit(StopSheetState.Failed(mapStop, result.error))
            is DataResult.Success -> {
                val stop = result.data
                if (stop == null) {
                    emit(StopSheetState.NotFound(mapStop))
                } else {
                    val live = stopStateFlow(stop.code, getStopArrivals, observeStop, observeIsFavorite, refreshArrivals, retryRequests)
                    emitAll(live.map { StopSheetState.Found(mapStop, it) })
                }
            }
        }
    }

    fun onZoomChanged(newZoom: Double) {
        zoom.value = newZoom
    }

    fun onBusStopClick(mapStop: MapBusStop) {
        selection.value = Selection(mapStop)
    }

    fun onSheetDismissed() {
        selection.value = null
    }

    /** Retries whatever failed: the OASA lookup, or the arrivals refresh of a matched stop. */
    fun onRetry() {
        when (uiState.value.stopSheet) {
            is StopSheetState.Failed -> selection.value = selection.value?.let { it.copy(attempt = it.attempt + 1) }
            else -> retryRequests.trySend(Unit)
        }
    }

    fun onToggleFavorite() {
        val found = uiState.value.stopSheet as? StopSheetState.Found ?: return
        viewModelScope.launch { toggleFavoriteStop(found.stop.stopCode) }
    }

    companion object {
        /** OpenMapTiles has bus stops from zoom 14; below that a "zoom in" hint shows. */
        const val MIN_STOPS_ZOOM = 14.0
    }
}
