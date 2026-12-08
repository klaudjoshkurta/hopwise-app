package com.klaudjoshkurta.hopwise.ui.lines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.usecase.GetLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetRouteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshRouteStopsUseCase
import com.klaudjoshkurta.hopwise.ui.common.RefreshStatus
import com.klaudjoshkurta.hopwise.ui.common.isOffline
import com.klaudjoshkurta.hopwise.ui.common.toRefreshStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RouteStopsState {
    data object Loading : RouteStopsState
    data class Error(val error: DataError) : RouteStopsState
    data object Empty : RouteStopsState
    data class Content(val stops: List<Stop>) : RouteStopsState
}

sealed interface LineDetailUiState {
    data object Loading : LineDetailUiState
    data class Error(val error: DataError) : LineDetailUiState
    data class Content(
        val line: Line?,
        val routes: List<Route>,
        val selectedRouteCode: String?,
        val stops: RouteStopsState,
        val lastUpdatedMillis: Long?,
        val isOffline: Boolean,
    ) : LineDetailUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = LineDetailViewModel.Factory::class)
class LineDetailViewModel @AssistedInject constructor(
    @Assisted private val lineCode: String,
    getLineRoutes: GetLineRoutesUseCase,
    private val getRouteStops: GetRouteStopsUseCase,
    private val refreshLineRoutes: RefreshLineRoutesUseCase,
    private val refreshRouteStops: RefreshRouteStopsUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(lineCode: String): LineDetailViewModel
    }

    private val routesStatus = MutableStateFlow<RefreshStatus>(RefreshStatus.Running)
    private val stopsStatus = MutableStateFlow<Map<String, RefreshStatus>>(emptyMap())
    private val selectedRouteCode = MutableStateFlow<String?>(null)

    private val lineWithRoutes = getLineRoutes(lineCode)

    /** The chosen direction, defaulting to the first one once routes are known. */
    private val effectiveRoute = combine(lineWithRoutes, selectedRouteCode) { line, selected ->
        selected?.takeIf { code -> line.routes.any { it.code == code } } ?: line.routes.firstOrNull()?.code
    }

    private val routeStops = effectiveRoute.flatMapLatest { routeCode ->
        if (routeCode == null) flowOf(null)
        else getRouteStops(routeCode).map { routeCode to it }
    }

    val uiState: StateFlow<LineDetailUiState> = combine(
        lineWithRoutes, effectiveRoute, routeStops, routesStatus, stopsStatus,
    ) { line, routeCode, stops, routeStatus, stopStatuses ->
        if (line.routes.isEmpty()) {
            return@combine when (routeStatus) {
                RefreshStatus.Running -> LineDetailUiState.Loading
                is RefreshStatus.Failed -> LineDetailUiState.Error(routeStatus.error)
                RefreshStatus.Succeeded -> LineDetailUiState.Content(line.line, emptyList(), null, RouteStopsState.Empty, line.lastUpdatedMillis, false)
            }
        }
        val stopStatus = routeCode?.let { stopStatuses[it] } ?: RefreshStatus.Running
        val cachedStops = stops?.takeIf { it.first == routeCode }?.second
        val stopsState = when {
            // The selected direction's stops haven't been read from the cache yet (e.g. just switched).
            cachedStops == null -> RouteStopsState.Loading
            cachedStops.data.isNotEmpty() -> RouteStopsState.Content(cachedStops.data)
            stopStatus is RefreshStatus.Running -> RouteStopsState.Loading
            stopStatus is RefreshStatus.Failed -> RouteStopsState.Error(stopStatus.error)
            else -> RouteStopsState.Empty
        }
        LineDetailUiState.Content(
            line = line.line,
            routes = line.routes,
            selectedRouteCode = routeCode,
            stops = stopsState,
            lastUpdatedMillis = line.lastUpdatedMillis,
            isOffline = routeStatus.isOffline || stopStatus.isOffline,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LineDetailUiState.Loading)

    init {
        refreshRoutes(force = false)
        // Fetch each direction's stops the first time it's shown.
        viewModelScope.launch {
            effectiveRoute.collect { routeCode ->
                if (routeCode != null && stopsStatus.value[routeCode] == null) refreshStops(routeCode, force = false)
            }
        }
    }

    fun onSelectRoute(routeCode: String) {
        selectedRouteCode.value = routeCode
    }

    fun onRetry() {
        val state = uiState.value
        if (state is LineDetailUiState.Content && state.selectedRouteCode != null) {
            refreshStops(state.selectedRouteCode, force = true)
        } else {
            refreshRoutes(force = true)
        }
    }

    private fun refreshRoutes(force: Boolean) {
        routesStatus.value = RefreshStatus.Running
        viewModelScope.launch { routesStatus.value = refreshLineRoutes(lineCode, force).toRefreshStatus() }
    }

    private fun refreshStops(routeCode: String, force: Boolean) {
        stopsStatus.value += routeCode to RefreshStatus.Running
        viewModelScope.launch {
            val status = refreshRouteStops(routeCode, force).toRefreshStatus()
            stopsStatus.value += routeCode to status
        }
    }
}
