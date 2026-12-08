package com.klaudjoshkurta.hopwise.ui

import app.cash.turbine.test
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.NearbyStop
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.Route
import com.klaudjoshkurta.hopwise.domain.usecase.GetLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetNearbyStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetRouteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLineRoutesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshRouteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchStopsAndLinesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetLanguageUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeLinesRepository
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeSettingsRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import com.klaudjoshkurta.hopwise.testing.NOW
import com.klaudjoshkurta.hopwise.testing.arrival
import com.klaudjoshkurta.hopwise.testing.awaitItemMatching
import com.klaudjoshkurta.hopwise.testing.awaitItemOfType
import com.klaudjoshkurta.hopwise.testing.stop
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailUiState
import com.klaudjoshkurta.hopwise.ui.lines.LineDetailViewModel
import com.klaudjoshkurta.hopwise.ui.lines.LinesUiState
import com.klaudjoshkurta.hopwise.ui.lines.LinesViewModel
import com.klaudjoshkurta.hopwise.ui.lines.RouteStopsState
import com.klaudjoshkurta.hopwise.ui.settings.SettingsUiState
import com.klaudjoshkurta.hopwise.ui.settings.SettingsViewModel
import com.klaudjoshkurta.hopwise.ui.stops.FavoritesState
import com.klaudjoshkurta.hopwise.ui.stops.HomeViewModel
import com.klaudjoshkurta.hopwise.ui.stops.NearbyState
import com.klaudjoshkurta.hopwise.ui.stops.SearchResultsState
import com.klaudjoshkurta.hopwise.ui.stops.SearchViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val arrivals = FakeArrivalsRepository()
    private val stops = FakeStopsRepository()
    private val favorites = FakeFavoritesRepository()
    private val location = FakeLocationRepository()

    private fun viewModel() = HomeViewModel(
        observeFavoriteStops = ObserveFavoriteStopsUseCase(favorites, arrivals),
        refreshFavoriteArrivals = RefreshFavoriteArrivalsUseCase(favorites, RefreshArrivalsUseCase(arrivals, stops)),
        getNearbyStops = GetNearbyStopsUseCase(location, stops),
    )

    @Test
    fun `no favorites shows the empty state and idle nearby`() = runTest {
        viewModel().uiState.test {
            val state = awaitItemMatching { it.favorites != FavoritesState.Loading }
            assertEquals(FavoritesState.Empty, state.favorites)
            assertEquals(NearbyState.Idle, state.nearby)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `favorites show next arrivals and offline flag when refresh fails offline`() = runTest {
        favorites.favorites.value = listOf(stop("1"))
        arrivals.setCached("1", listOf(arrival(3)))
        arrivals.defaultRefreshResult = DataResult.Failure(DataError.Network)
        viewModel().uiState.test {
            val state = awaitItemMatching { it.isOffline }
            val content = state.favorites as FavoritesState.Content
            assertEquals(listOf(3), content.favorites.single().nextArrivals.map { it.minutesUntilArrival })
            assertEquals(NOW, state.lastUpdatedMillis)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `nearby stops load after permission is granted`() = runTest {
        stops.nearbyResult = DataResult.Success(NearbyStops(listOf(NearbyStop(stop("9"), 80)), isFromCache = false))
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onLoadNearby()
            val nearby = awaitItemMatching { it.nearby is NearbyState.Content }.nearby as NearbyState.Content
            assertEquals("9", nearby.stops.single().stop.code)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `nearby errors and denials are explicit states`() = runTest {
        location.result = DataResult.Failure(DataError.LocationUnavailable)
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onLoadNearby()
            assertEquals(NearbyState.Error(DataError.LocationUnavailable), awaitItemMatching { it.nearby is NearbyState.Error }.nearby)
            viewModel.onLocationPermissionDenied(permanently = true)
            assertEquals(NearbyState.PermissionDenied(true), awaitItemMatching { it.nearby is NearbyState.PermissionDenied }.nearby)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no stops nearby is the empty state`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onLoadNearby()
            assertEquals(NearbyState.Empty, awaitItemMatching { it.nearby == NearbyState.Empty }.nearby)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val stops = FakeStopsRepository().apply { this.stops.value = mapOf("1" to stop("1", "ΣΥΝΤΑΓΜΑ", "SYNTAGMA")) }
    private val lines = FakeLinesRepository().apply {
        this.lines.value = Cached(listOf(Line("815", "040", "ΠΕΙΡΑΙΑΣ - ΣΥΝΤΑΓΜΑ", null)), NOW)
    }

    private fun viewModel() = SearchViewModel(SearchStopsAndLinesUseCase(stops, lines), RefreshLinesUseCase(lines))

    @Test
    fun `idle, then grouped results after debounce`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(SearchResultsState.Idle, awaitItem().results)
            viewModel.onQueryChange("Σύνταγμα")
            assertEquals("Σύνταγμα", viewModel.query.value)
            advanceTimeBy(300)
            val content = awaitItemMatching { it.results is SearchResultsState.Content }
                .results as SearchResultsState.Content
            assertEquals(listOf("1"), content.stops.map { it.code })
            assertEquals(listOf("040"), content.lines.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no matches is the empty state with the query`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            viewModel.onQueryChange("xyz")
            advanceTimeBy(300)
            assertEquals(SearchResultsState.Empty("xyz"), awaitItemMatching { it.results is SearchResultsState.Empty }.results)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `offline line refresh flags offline but search still works`() = runTest {
        lines.refreshResult = DataResult.Failure(DataError.Network)
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertTrue(awaitItemMatching { it.isOffline }.isOffline)
            viewModel.onQueryChange("040")
            advanceTimeBy(300)
            assertTrue(awaitItemMatching { it.results is SearchResultsState.Content }.isOffline)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LinesViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val lines = FakeLinesRepository()
    private fun viewModel() = LinesViewModel(GetLinesUseCase(lines), RefreshLinesUseCase(lines))

    @Test
    fun `error without cache, retry loads content`() = runTest {
        lines.refreshResult = DataResult.Failure(DataError.Network)
        lines.linesAfterRefresh = listOf(Line("815", "040", "ΠΕΙΡΑΙΑΣ", null))
        val viewModel = viewModel()
        viewModel.uiState.test {
            assertEquals(LinesUiState.Error(DataError.Network), awaitItemOfType<LinesUiState, LinesUiState.Error>())
            lines.refreshResult = DataResult.Success(Unit)
            viewModel.onRetry()
            val content = awaitItemOfType<LinesUiState, LinesUiState.Content>()
            assertEquals(listOf("040"), content.lines.map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `successful refresh with no lines is empty`() = runTest {
        viewModel().uiState.test {
            assertEquals(LinesUiState.Empty, awaitItemMatching { it == LinesUiState.Empty })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `cached lines stay visible offline`() = runTest {
        lines.lines.value = Cached(listOf(Line("815", "040", "ΠΕΙΡΑΙΑΣ", null)), NOW)
        lines.refreshResult = DataResult.Failure(DataError.Network)
        viewModel().uiState.test {
            val content = awaitItemMatching { it is LinesUiState.Content && it.isOffline } as LinesUiState.Content
            assertEquals(NOW, content.lastUpdatedMillis)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LineDetailViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val lines = FakeLinesRepository().apply {
        this.lines.value = Cached(listOf(Line("815", "040", "ΠΕΙΡΑΙΑΣ - ΣΥΝΤΑΓΜΑ", null)), NOW)
        routes.value = mapOf("815" to listOf(Route("2045", "815", "ΠΡΟΣ ΣΥΝΤΑΓΜΑ", null), Route("2047", "815", "ΠΡΟΣ ΠΕΙΡΑΙΑ", null)))
    }
    private val stops = FakeStopsRepository().apply {
        routeStops.value = mapOf(
            "2045" to Cached(listOf(stop("1"), stop("2")), NOW),
            "2047" to Cached(listOf(stop("3")), NOW),
        )
    }

    private fun viewModel() = LineDetailViewModel(
        "815", GetLineRoutesUseCase(lines), GetRouteStopsUseCase(stops), RefreshLineRoutesUseCase(lines), RefreshRouteStopsUseCase(stops),
    )

    @Test
    fun `first direction is selected by default and switching changes the stops`() = runTest {
        val viewModel = viewModel()
        viewModel.uiState.test {
            val first = awaitItemMatching { (it as? LineDetailUiState.Content)?.stops is RouteStopsState.Content } as LineDetailUiState.Content
            assertEquals("2045", first.selectedRouteCode)
            assertEquals(listOf("1", "2"), (first.stops as RouteStopsState.Content).stops.map { it.code })
            viewModel.onSelectRoute("2047")
            val second = awaitItemMatching {
                it is LineDetailUiState.Content && it.selectedRouteCode == "2047" && it.stops is RouteStopsState.Content
            } as LineDetailUiState.Content
            assertEquals(listOf("3"), (second.stops as RouteStopsState.Content).stops.map { it.code })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `no routes and failed refresh is an error`() = runTest {
        lines.routes.value = emptyMap()
        lines.routesRefreshResult = DataResult.Failure(DataError.Parse)
        viewModel().uiState.test {
            assertEquals(LineDetailUiState.Error(DataError.Parse), awaitItemOfType<LineDetailUiState, LineDetailUiState.Error>())
            cancelAndIgnoreRemainingEvents()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `selecting a language persists it`() = runTest {
        val settings = FakeSettingsRepository()
        val viewModel = SettingsViewModel(ObserveLanguageUseCase(settings), SetLanguageUseCase(settings))
        viewModel.uiState.test {
            assertEquals(SettingsUiState.Content(AppLanguage.SYSTEM), awaitItemOfType<SettingsUiState, SettingsUiState.Content>())
            viewModel.onSelectLanguage(AppLanguage.GREEK)
            assertEquals(SettingsUiState.Content(AppLanguage.GREEK), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}

