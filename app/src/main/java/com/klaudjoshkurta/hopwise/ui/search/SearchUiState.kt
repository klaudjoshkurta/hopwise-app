package com.klaudjoshkurta.hopwise.ui.search

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.Stop

/** The search screen: what the query found, plus offline status and recently opened stops. */
data class SearchUiState(
    val results: SearchResultsState = SearchResultsState.Idle,
    /** The line list couldn't be refreshed because we're offline; search still runs on the cache. */
    val isOffline: Boolean = false,
    val linesError: DataError? = null,
    /** Stops opened from search before, newest first; shown while the query is empty. */
    val recentStops: List<Stop> = emptyList(),
)

/** What the current query found, or that there is no query yet. */
sealed interface SearchResultsState {
    /** Empty query: show the hint. */
    data object Idle : SearchResultsState
    data object Loading : SearchResultsState
    data class Empty(val query: String) : SearchResultsState
    data class Content(val stops: List<Stop>, val lines: List<Line>) : SearchResultsState
}
