package com.klaudjoshkurta.hopwise.ui.line

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.domain.model.Stop

/** One line: its directions (routes), the selected one, and that direction's stops. */
sealed interface LineUiState {
    data object Loading : LineUiState
    data class Error(val error: DataError) : LineUiState
    data class Content(
        val line: Line?,
        val routes: List<Route>,
        val selectedRouteCode: String?,
        val stops: RouteStopsState,
        val lastUpdatedMillis: Long?,
        val isOffline: Boolean,
    ) : LineUiState
}

/** The stops of the selected direction, loaded separately from the line's routes. */
sealed interface RouteStopsState {
    data object Loading : RouteStopsState
    data class Error(val error: DataError) : RouteStopsState
    data object Empty : RouteStopsState
    data class Content(val stops: List<Stop>) : RouteStopsState
}
