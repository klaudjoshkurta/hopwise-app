package com.klaudjoshkurta.hopwise.ui

import app.cash.turbine.test
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBusStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveIsFavoriteUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ResolveMapStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import com.klaudjoshkurta.hopwise.testing.arrival
import com.klaudjoshkurta.hopwise.testing.awaitItemMatching
import com.klaudjoshkurta.hopwise.testing.stop
import com.klaudjoshkurta.hopwise.ui.home.HomeViewModel
import com.klaudjoshkurta.hopwise.ui.home.StopSheetState
import com.klaudjoshkurta.hopwise.ui.stopdetail.StopDetailUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val arrivals = FakeArrivalsRepository()
    private val stops = FakeStopsRepository()
    private val favorites = FakeFavoritesRepository()

    private val osmStop = MapBusStop(GeoPoint(37.9755, 23.7348), name = "Σύνταγμα", nameLatin = "Syntagma")

    private fun viewModel() = HomeViewModel(
        resolveMapStop = ResolveMapStopUseCase(stops),
        getStopArrivals = GetStopArrivalsUseCase(arrivals),
        observeStop = ObserveStopUseCase(stops),
        observeIsFavorite = ObserveIsFavoriteUseCase(favorites),
        refreshArrivals = RefreshArrivalsUseCase(arrivals, stops),
        toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites),
    )

    @Test
    fun `the zoom in hint shows below the bus stop zoom`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertFalse(awaitItem().zoomInToSeeStops)
            viewModel.onZoomChanged(12.0)
            awaitItemMatching { it.zoomInToSeeStops }
            viewModel.onZoomChanged(15.0)
            awaitItemMatching { !it.zoomInToSeeStops }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `tapping a map stop matches it to OASA and shows live arrivals, favorite toggles, dismiss closes`() = runTest {
        stops.stops.value = mapOf("400075" to stop("400075", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA", GeoPoint(37.9755, 23.7348)))
        arrivals.setCached("400075", listOf(arrival(5)))
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertNull(awaitItem().stopSheet)
            viewModel.onBusStopClick(osmStop)
            val found = awaitItemMatching { (it.stopSheet as? StopSheetState.Found)?.stop is StopDetailUiState.Content }
                .stopSheet as StopSheetState.Found
            assertEquals(osmStop, found.mapStop)
            assertEquals(listOf(5), (found.stop as StopDetailUiState.Content).arrivals.map { it.minutesUntilArrival })

            viewModel.onToggleFavorite()
            awaitItemMatching { ((it.stopSheet as? StopSheetState.Found)?.stop as? StopDetailUiState.Content)?.isFavorite == true }

            viewModel.onSheetDismissed()
            awaitItemMatching { it.stopSheet == null }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a stop OASA doesn't know shows not found`() = runTest {
        stops.nearbyResult = DataResult.Success(NearbyStops(emptyList(), isFromCache = false))
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onBusStopClick(osmStop)
            assertEquals(StopSheetState.NotFound(osmStop), awaitItemMatching { it.stopSheet is StopSheetState.NotFound }.stopSheet)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a failed lookup can be retried`() = runTest {
        stops.nearbyResult = DataResult.Failure(DataError.Network)
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onBusStopClick(osmStop)
            awaitItemMatching { it.stopSheet is StopSheetState.Failed }

            stops.stops.value = mapOf("400075" to stop("400075", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA", GeoPoint(37.9755, 23.7348)))
            viewModel.onRetry()
            assertTrue(awaitItemMatching { it.stopSheet is StopSheetState.Found }.stopSheet is StopSheetState.Found)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
