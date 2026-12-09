package com.klaudjoshkurta.hopwise.ui.line

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.GetLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetRouteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLinesUseCase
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One line's directions and the stops of the selected one. The line code comes in through assisted
 * injection. Routes are refreshed on open; each direction's stops the first time it is shown.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = LineViewModel.Factory::class)
class LineViewModel @AssistedInject constructor(
    @Assisted private val lineCode: String,
    getLineRoutes: GetLineRoutesUseCase,
    private val getRouteStops: GetRouteStopsUseCase,
    private val refreshLineRoutes: RefreshLineRoutesUseCase,
    private val refreshLines: RefreshLinesUseCase,
    private val refreshRouteStops: RefreshRouteStopsUseCase,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(lineCode: String): LineViewModel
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

    val uiState: StateFlow<LineUiState> = combine(
        lineWithRoutes, effectiveRoute, routeStops, routesStatus, stopsStatus,
    ) { line, routeCode, stops, routeStatus, stopStatuses ->
        if (line.routes.isEmpty()) {
            return@combine when (routeStatus) {
                RefreshStatus.Running -> LineUiState.Loading
                is RefreshStatus.Failed -> LineUiState.Error(routeStatus.error)
                RefreshStatus.Succeeded -> LineUiState.Content(line.line, emptyList(), null, RouteStopsState.Empty, line.lastUpdatedMillis, false)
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
        LineUiState.Content(
            line = line.line,
            routes = line.routes,
            selectedRouteCode = routeCode,
            stops = stopsState,
            lastUpdatedMillis = line.lastUpdatedMillis,
            isOffline = routeStatus.isOffline || stopStatus.isOffline,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LineUiState.Loading)

    init {
        refreshRoutes(force = false)
        // Opened straight from an arrival, the line list may never have been fetched, so the line's
        // number and name aren't cached yet: fetch the list so the header doesn't show the internal code.
        viewModelScope.launch {
            if (lineWithRoutes.first().line == null) refreshLines(force = false)
        }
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
        if (state is LineUiState.Content && state.selectedRouteCode != null) {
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
