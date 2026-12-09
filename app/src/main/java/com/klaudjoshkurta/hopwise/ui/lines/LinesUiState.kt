package com.klaudjoshkurta.hopwise.ui.lines

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line

/** The list of all OASA lines: cached lines win over a failed or still-running refresh. */
sealed interface LinesUiState {
    data object Loading : LinesUiState
    data class Error(val error: DataError) : LinesUiState
    data object Empty : LinesUiState
    data class Content(val lines: List<Line>, val lastUpdatedMillis: Long?, val isOffline: Boolean) : LinesUiState
}
