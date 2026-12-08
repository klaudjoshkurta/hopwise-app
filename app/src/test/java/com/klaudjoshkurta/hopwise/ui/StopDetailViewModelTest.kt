package com.klaudjoshkurta.hopwise.ui

import app.cash.turbine.test
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import com.klaudjoshkurta.hopwise.testing.arrival
import com.klaudjoshkurta.hopwise.testing.awaitItemOfType
import com.klaudjoshkurta.hopwise.testing.awaitItemMatching
import com.klaudjoshkurta.hopwise.testing.stop
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StopDetailViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val arrivals = FakeArrivalsRepository()
    private val stops = FakeStopsRepository().apply { this.stops.value = mapOf("1" to stop("1", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA")) }
    private val favorites = FakeFavoritesRepository()

    private fun viewModel() = StopDetailViewModel(
        stopCode = "1",
        getStopArrivals = GetStopArrivalsUseCase(arrivals),
        observeStop = ObserveStopUseCase(stops),
        observeIsFavorite = ObserveIsFavoriteUseCase(favorites),
        refreshArrivals = RefreshArrivalsUseCase(arrivals, stops),
        toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites),
    )

    @Test
    fun `loading then content with arrivals`() = runTest {
        arrivals.onSuccessArrivals = mapOf("1" to listOf(arrival(8), arrival(2)))
        val viewModel = viewModel()
        assertEquals(StopDetailUiState.Loading("1"), viewModel.uiState.value)
        viewModel.uiState.test {
            val content = awaitItemOfType<StopDetailUiState, StopDetailUiState.Content>()
            assertEquals(listOf(2, 8), content.arrivals.map { it.minutesUntilArrival })
            assertEquals("SYNTAGMA", content.stop?.displayName)
            assertFalse(content.isOffline)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no upcoming buses is an empty content state`() = runTest {
        viewModel().uiState.test {
            val content = awaitItemOfType<StopDetailUiState, StopDetailUiState.Content>()
            assertTrue(content.isEmpty)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `error without cache, then retry recovers`() = runTest {
        arrivals.nextRefreshResults = ArrayDeque(listOf(DataResult.Failure(DataError.Http(500))))
        arrivals.onSuccessArrivals = mapOf("1" to listOf(arrival(4)))
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(DataError.Http(500), awaitItemOfType<StopDetailUiState, StopDetailUiState.Error>().error)
            viewModel.onRetry()
            assertEquals(1, awaitItemOfType<StopDetailUiState, StopDetailUiState.Content>().arrivals.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `offline with cached arrivals shows content with offline flag`() = runTest {
        arrivals.setCached("1", listOf(arrival(5)))
        arrivals.defaultRefreshResult = DataResult.Failure(DataError.Network)
        viewModel().uiState.test {
            val content = awaitItemMatching { it is StopDetailUiState.Content && it.isOffline } as StopDetailUiState.Content
            assertEquals(1, content.arrivals.size)
            assertEquals(null, content.refreshError)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `toggling favorite updates the state`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertFalse(awaitItemOfType<StopDetailUiState, StopDetailUiState.Content>().isFavorite)
            viewModel.onToggleFavorite()
            assertTrue((awaitItemMatching { it is StopDetailUiState.Content && it.isFavorite } as StopDetailUiState.Content).isFavorite)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `refreshes every 30 seconds while observed and stops when not`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            awaitItemOfType<StopDetailUiState, StopDetailUiState.Content>()
            assertEquals(1, arrivals.refreshedStops.size)
            advanceTimeBy(30_001)
            assertEquals(2, arrivals.refreshedStops.size)
            cancelAndIgnoreRemainingEvents()
        }
        // No collector: after the 5 s grace period the loop is cancelled.
        advanceTimeBy(5_001)
        runCurrent()
        val count = arrivals.refreshedStops.size
        advanceTimeBy(120_000)
        assertEquals(count, arrivals.refreshedStops.size)
    }
}
