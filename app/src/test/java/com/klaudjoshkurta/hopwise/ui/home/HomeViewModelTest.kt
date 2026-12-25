package com.klaudjoshkurta.hopwise.ui.home

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MarkerTodo
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.usecase.AssignGeneralTodoToMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.DeleteMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveGeneralTodosUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetMarkerReminderUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleGeneralTodoUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ToggleMarkerTodoUseCase
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeMarkerRepository
import com.klaudjoshkurta.hopwise.testing.FakeProfileRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import com.klaudjoshkurta.hopwise.ui.home.components.hasArrivalReminderPermissions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        getCurrentLocation = GetCurrentLocationUseCase(location),
        observeLocation = ObserveLocationUseCase(location),
        observeProfile = ObserveProfileUseCase(FakeProfileRepository()),
        observeMarkers = ObserveMarkersUseCase(markers),
        observeGeneralTodos = ObserveGeneralTodosUseCase(markers),
        deleteMarker = DeleteMarkerUseCase(markers),
        toggleMarkerTodo = ToggleMarkerTodoUseCase(markers),
        deleteMarkerTodo = DeleteMarkerTodoUseCase(markers),
        toggleGeneralTodo = ToggleGeneralTodoUseCase(markers),
        assignGeneralTodoToMarker = AssignGeneralTodoToMarkerUseCase(markers),
        setMarkerReminder = SetMarkerReminderUseCase(markers),
    )

    @Test
    fun `locating the user populates userLocation and locationState content`() = runTest(main.dispatcher) {
        val point = GeoPoint(37.9755, 23.7348)
        location.locationResult = DataResult.Success(point)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onLoadLocation()
        runCurrent()

        assertEquals(point, vm.uiState.value.userLocation)
        assertEquals(point, (vm.uiState.value.locationState as HomeLocationState.Content).userLocation)
        assertTrue(vm.uiState.value.markersLoaded)
    }

    @Test
    fun `activeTodoCount sums incomplete marker and general todos`() = runTest(main.dispatcher) {
        markers.markers.value = listOf(
            SavedMarker(
                id = "m1",
                name = "Bakery",
                icon = "cake",
                latitude = 37.98,
                longitude = 23.73,
                todos = listOf(
                    MarkerTodo(id = "t1", title = "Bread", done = false),
                    MarkerTodo(id = "t2", title = "Cake", done = true),
                ),
            ),
        )
        markers.generalTodos.value = listOf(
            MarkerTodo(id = "g1", title = "Call mom", done = false),
            MarkerTodo(id = "g2", title = "Pay bill", done = false),
            MarkerTodo(id = "g3", title = "Done task", done = true),
        )
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()

        assertEquals(3, vm.uiState.value.activeTodoCount)
        assertEquals(listOf("g1", "g2"), vm.uiState.value.unassignedTodos.map { it.id })
    }

    @Test
    fun `assigning an unassigned todo moves it onto the target marker`() = runTest(main.dispatcher) {
        markers.markers.value = listOf(
            SavedMarker(id = "m1", name = "Gift Shop", icon = "gift", latitude = 37.98, longitude = 23.73),
        )
        markers.generalTodos.value = listOf(
            MarkerTodo(id = "g1", title = "Buy birthday card", done = false),
        )
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()

        vm.onAssignGeneralTodoToMarker(todoId = "g1", markerId = "m1")
        runCurrent()

        assertTrue(vm.uiState.value.unassignedTodos.isEmpty())
        assertEquals(listOf("Buy birthday card"), vm.uiState.value.markers.single().todos.map { it.title })
        assertEquals(1, vm.uiState.value.activeTodoCount)
    }

    @Test
    fun `missing permission reports PermissionDenied`() = runTest(main.dispatcher) {
        location.locationResult = DataResult.Failure(DataError.LocationPermissionMissing)
        val vm = viewModel()
        backgroundScope.launch { vm.uiState.collect {} }

        vm.onLoadLocation()
        runCurrent()

        assertTrue(vm.uiState.value.locationState is HomeLocationState.PermissionDenied)
    }

    @Test
    fun `resolvePendingMarker waits until markers load and clears when missing`() {
        val target = SavedMarker(id = "m1", name = "Bakery", icon = "cake", latitude = 37.98, longitude = 23.73)

        assertEquals(
            PendingMarkerResolution.Waiting,
            resolvePendingMarker("m1", emptyList(), markersLoaded = false),
        )
        assertEquals(
            PendingMarkerResolution.Open(target),
            resolvePendingMarker("m1", listOf(target), markersLoaded = true),
        )
        assertEquals(
            PendingMarkerResolution.NotFound,
            resolvePendingMarker("deleted-id", listOf(target), markersLoaded = true),
        )
        assertEquals(
            PendingMarkerResolution.Waiting,
            resolvePendingMarker(null, listOf(target), markersLoaded = true),
        )
    }

    @Test
    fun `arrival reminders require precise location, background location, and notifications`() {
        assertTrue(
            hasArrivalReminderPermissions(
                hasPreciseLocation = true,
                hasBackgroundLocation = true,
                hasNotifications = true,
            ),
        )
        assertFalse(
            hasArrivalReminderPermissions(
                hasPreciseLocation = false,
                hasBackgroundLocation = true,
                hasNotifications = true,
            ),
        )
        assertFalse(
            hasArrivalReminderPermissions(
                hasPreciseLocation = true,
                hasBackgroundLocation = false,
                hasNotifications = true,
            ),
        )
        assertFalse(
            hasArrivalReminderPermissions(
                hasPreciseLocation = true,
                hasBackgroundLocation = true,
                hasNotifications = false,
            ),
        )
    }
}
