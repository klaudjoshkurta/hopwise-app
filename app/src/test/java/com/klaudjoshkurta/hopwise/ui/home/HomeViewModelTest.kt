package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.MarkerPositionUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetMarkerReminderUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeMarkerRepository
import com.klaudjoshkurta.hopwise.testing.FakeProfileRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val location = FakeLocationRepository()
    private val markers = FakeMarkerRepository()

    private fun viewModel(): HomeViewModel = HomeViewModel(
        currentLocation = MarkerPositionUseCase(location),
        observeLocation = ObserveLocationUseCase(location),
        observeProfile = ObserveProfileUseCase(FakeProfileRepository()),
        observeMarkers = ObserveMarkersUseCase(markers),
        deleteMarker = DeleteMarkerUseCase(markers),
        toggleMarkerTodo = ToggleMarkerTodoUseCase(markers),
        deleteMarkerTodo = DeleteMarkerTodoUseCase(markers),
        setMarkerReminder = SetMarkerReminderUseCase(markers),
    )

    @Test
    fun `locating the user populates userLocation and nearby content`() = runTest(main.dispatcher) {
        val point = GeoPoint(37.9755, 23.7348)
        location.locationResult = DataResult.Success(point)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onLoadNearby()
        runCurrent()

        assertEquals(point, vm.uiState.value.userLocation)
        assertEquals(point, (vm.uiState.value.nearby as NearbyState.Content).userLocation)
    }

    @Test
    fun `missing permission reports PermissionDenied`() = runTest(main.dispatcher) {
        location.locationResult = DataResult.Failure(DataError.LocationPermissionMissing)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onLoadNearby()
        runCurrent()

        assertTrue(vm.uiState.value.nearby is NearbyState.PermissionDenied)
    }
}
