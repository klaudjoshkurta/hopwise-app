package com.klaudjoshkurta.hopwise.ui.stops

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.isOffline
import com.klaudjoshkurta.hopwise.domain.model.errorOrNull
import com.klaudjoshkurta.hopwise.domain.usecase.AddRecentStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ClearRecentStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveRecentStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchStopsAndLinesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchResultsState {
    /** Empty query: show the hint. */
    data object Idle : SearchResultsState
    data object Loading : SearchResultsState
    data class Empty(val query: String) : SearchResultsState
    data class Content(val stops: List<Stop>, val lines: List<Line>) : SearchResultsState
}

data class SearchUiState(
    val results: SearchResultsState = SearchResultsState.Idle,
    /** The line list couldn't be refreshed because we're offline; search still runs on the cache. */
    val isOffline: Boolean = false,
    val linesError: DataError? = null,
    /** Stops opened from search before, newest first; shown while the query is empty. */
    val recentStops: List<Stop> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchStopsAndLines: SearchStopsAndLinesUseCase,
    private val refreshLines: RefreshLinesUseCase,
    observeRecentStops: ObserveRecentStopsUseCase,
    private val addRecentStop: AddRecentStopUseCase,
    private val clearRecentStops: ClearRecentStopsUseCase,
) : ViewModel() {

    private val _query = MutableStateFlow("")

    /** The text field reads this directly so typing never lags behind the debounced search. */
    val query: StateFlow<String> = _query.asStateFlow()

    private val linesError = MutableStateFlow<DataError?>(null)

    private val results = _query
        .debounce(SEARCH_DEBOUNCE_MILLIS)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(SearchResultsState.Idle)
            } else {
                searchStopsAndLines(query)
                    .map { results ->
                        if (results.isEmpty) SearchResultsState.Empty(query.trim())
                        else SearchResultsState.Content(results.stops, results.lines)
                    }
                    .onStart { emit(SearchResultsState.Loading) }
            }
        }

    val uiState: StateFlow<SearchUiState> = combine(results, linesError, observeRecentStops()) { results, error, recent ->
        SearchUiState(
            results = results,
            isOffline = error?.isOffline == true,
            linesError = error,
            recentStops = recent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    init {
        // Make sure the (daily-cached) line list exists so line search works offline later.
        viewModelScope.launch { linesError.value = refreshLines().errorOrNull }
    }

    fun onQueryChange(query: String) {
        _query.value = query
    }

    /** A stop was opened from search: remember it for next time. */
    fun onStopOpened(stopCode: String) {
        viewModelScope.launch { addRecentStop(stopCode) }
    }

    fun onClearRecentStops() {
        viewModelScope.launch { clearRecentStops() }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 250L
    }
}
