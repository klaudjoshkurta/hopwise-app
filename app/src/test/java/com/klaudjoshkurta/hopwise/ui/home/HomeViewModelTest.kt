package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import kotlinx.coroutines.flow.flowOf
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
import com.klaudjoshkurta.hopwise.domain.usecase.AddRecentStopUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetNearbyStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetStopsInBoundsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveFavoriteStopsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.RefreshFavoriteArrivalsUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleFavoriteStopUseCase
import com.klaudjoshkurta.hopwise.testing.FakeArrivalsRepository
import com.klaudjoshkurta.hopwise.testing.FakeFavoritesRepository
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeProfileRepository
import com.klaudjoshkurta.hopwise.testing.FakeRecentStopsRepository
import com.klaudjoshkurta.hopwise.testing.FakeStopsRepository
import com.klaudjoshkurta.hopwise.testing.FakeTelemetry
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val stops = FakeStopsRepository()
    private val arrivals = FakeArrivalsRepository()
    private val favorites = FakeFavoritesRepository()
    private val location = FakeLocationRepository()

    private val syntagma = Stop("400075", "Σύνταγμα", "Syntagma", GeoPoint(37.9755, 23.7348))
    private val bounds = MapBounds(south = 37.970, west = 23.725, north = 37.980, east = 23.745)
    private val elsewhere = MapBounds(south = 37.990, west = 23.725, north = 38.000, east = 23.745)

    private fun viewModel(): HomeViewModel {
        val refreshArrivals = RefreshArrivalsUseCase(arrivals, stops)
        val markerRepository = object : MarkerRepository {
            override val markers = flowOf(emptyList<SavedMarker>())
            override val generalTodos = flowOf(emptyList<MarkerTodo>())
            override suspend fun add(marker: SavedMarker) = Unit
            override suspend fun addTodo(markerId: String, todo: MarkerTodo) = Unit
            override suspend fun toggleTodo(markerId: String, todoId: String) = Unit
            override suspend fun deleteTodo(markerId: String, todoId: String) = Unit
            override suspend fun addGeneralTodo(todo: MarkerTodo) = Unit
            override suspend fun toggleGeneralTodo(todoId: String) = Unit
            override suspend fun deleteGeneralTodo(todoId: String) = Unit
        }
        return HomeViewModel(
            observeMarkers = ObserveMarkersUseCase(markerRepository),
            toggleMarkerTodo = ToggleMarkerTodoUseCase(markerRepository),
            deleteMarkerTodo = DeleteMarkerTodoUseCase(markerRepository),
            observeFavoriteStops = ObserveFavoriteStopsUseCase(favorites, arrivals),
            refreshFavoriteArrivals = RefreshFavoriteArrivalsUseCase(favorites, refreshArrivals),
            getNearbyStops = GetNearbyStopsUseCase(location, stops),
            getStopsInBounds = GetStopsInBoundsUseCase(stops),
            getStopArrivals = GetStopArrivalsUseCase(arrivals),
            refreshArrivals = refreshArrivals,
            toggleFavoriteStop = ToggleFavoriteStopUseCase(favorites, FakeTelemetry()),
            addRecentStop = AddRecentStopUseCase(FakeRecentStopsRepository()),
            observeLocation = ObserveLocationUseCase(location),
            observeProfile = ObserveProfileUseCase(FakeProfileRepository()),
        )
    }

    /** Past the bounds debounce, without running the open-ended refresh loops to completion. */
    private fun TestScope.settle() {
        advanceTimeBy(1_000)
        runCurrent()
    }

    @Test
    fun `locating the user keeps the map pin even without nearby stops`() = runTest(main.dispatcher) {
        val point = GeoPoint(37.9755, 23.7348)
        location.locationResult = DataResult.Success(point)
        stops.nearbyResult = DataResult.Success(NearbyStops(emptyList(), isFromCache = false))
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onLoadNearby()
        runCurrent()

        assertEquals(point, vm.uiState.value.userLocation)
        assertEquals(point, (vm.uiState.value.nearby as NearbyState.Content).userLocation)
    }

    @Test
    fun `stops for the visible area become map pins`() = runTest(main.dispatcher) {
        stops.stopsInBoundsResult = StopsInBounds(listOf(syntagma))
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onVisibleBounds(bounds)
        settle()

        assertEquals(listOf(syntagma), vm.uiState.value.mapStops)
        assertNull(vm.uiState.value.mapStopsError)
    }

    @Test
    fun `quick pans are debounced into one lookup`() = runTest(main.dispatcher) {
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onVisibleBounds(bounds)
        advanceTimeBy(100)
        vm.onVisibleBounds(elsewhere)
        settle()

        assertEquals(1, stops.stopsInBoundsCalls.size)
    }

    @Test
    fun `a failed lookup is shown, retried with backoff, and cleared on success`() = runTest(main.dispatcher) {
        stops.stopsInBoundsResult = StopsInBounds(listOf(syntagma), DataError.Network)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onVisibleBounds(bounds)
        settle()
        assertEquals(DataError.Network, vm.uiState.value.mapStopsError)
        // Cached pins still show while the lookup fails.
        assertEquals(listOf(syntagma), vm.uiState.value.mapStops)
        assertEquals(1, stops.stopsInBoundsCalls.size)

        // First retry after 20 s (10 s interval, doubled once), not before.
        advanceTimeBy(19_000)
        runCurrent()
        assertEquals(1, stops.stopsInBoundsCalls.size)
        stops.stopsInBoundsResult = StopsInBounds(listOf(syntagma))
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(2, stops.stopsInBoundsCalls.size)
        assertNull(vm.uiState.value.mapStopsError)
    }

    @Test
    fun `try again forces a lookup right away`() = runTest(main.dispatcher) {
        stops.stopsInBoundsResult = StopsInBounds(emptyList(), DataError.RateLimited)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        vm.onVisibleBounds(bounds)
        settle()

        stops.stopsInBoundsResult = StopsInBounds(listOf(syntagma))
        vm.onRetryMapStops()
        runCurrent()

        assertEquals(true, stops.stopsInBoundsCalls.last().second)
        assertNull(vm.uiState.value.mapStopsError)
        assertEquals(listOf(syntagma), vm.uiState.value.mapStops)
    }
}
