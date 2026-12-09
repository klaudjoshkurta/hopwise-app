package com.klaudjoshkurta.hopwise.ui.search

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.usecase.AddRecentStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ClearRecentStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveRecentStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchStopsAndLinesUseCase
import com.klaudjoshkurta.hopwise.testing.FakeLinesRepository
import com.klaudjoshkurta.hopwise.testing.FakeRecentStopsRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val syntagma = Stop("400075", "Σύνταγμα", "Syntagma")
    private val stops = FakeStopsRepository(listOf(syntagma))
    private val lines = FakeLinesRepository()
    private val recent = FakeRecentStopsRepository()

    private fun viewModel() = SearchViewModel(
        searchStopsAndLines = SearchStopsAndLinesUseCase(stops, lines),
        refreshLines = RefreshLinesUseCase(lines),
        observeRecentStops = ObserveRecentStopsUseCase(recent, stops),
        addRecentStop = AddRecentStopUseCase(recent),
        clearRecentStops = ClearRecentStopsUseCase(recent),
    )

    @Test
    fun `typing a latin spelling finds the greek stop`() = runTest(main.dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onQueryChange("sintagma")
        advanceUntilIdle()

        assertEquals(SearchResultsState.Content(listOf(syntagma), emptyList()), vm.uiState.value.results)
        assertEquals("sintagma", vm.query.value)
    }

    @Test
    fun `no match shows the trimmed query`() = runTest(main.dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onQueryChange(" Kifisia ")
        advanceUntilIdle()

        assertEquals(SearchResultsState.Empty("Kifisia"), vm.uiState.value.results)
    }

    @Test
    fun `clearing the query goes back to idle`() = runTest(main.dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onQueryChange("Syntagma")
        advanceUntilIdle()
        vm.onQueryChange("")
        advanceUntilIdle()

        assertEquals(SearchResultsState.Idle, vm.uiState.value.results)
    }

    @Test
    fun `offline line refresh is surfaced`() = runTest(main.dispatcher) {
        lines.refreshResult = DataResult.Failure(DataError.Network)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isOffline)
        assertEquals(DataError.Network, vm.uiState.value.linesError)
    }

    @Test
    fun `opened stops become recent stops, newest first, until cleared`() = runTest(main.dispatcher) {
        val omonia = Stop("400076", "Ομόνοια", "Omonia")
        stops.stops.value = listOf(syntagma, omonia)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onStopOpened(syntagma.code)
        vm.onStopOpened(omonia.code)
        advanceUntilIdle()
        assertEquals(listOf(omonia, syntagma), vm.uiState.value.recentStops)

        vm.onClearRecentStops()
        advanceUntilIdle()
        assertEquals(emptyList<Stop>(), vm.uiState.value.recentStops)
    }
}
