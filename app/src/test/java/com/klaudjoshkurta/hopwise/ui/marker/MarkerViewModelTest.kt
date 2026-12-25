package com.klaudjoshkurta.hopwise.ui.marker

import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.GetCurrentLocationUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveMarkersUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SearchPlacesUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.UpdateMarkerUseCase
import com.klaudjoshkurta.hopwise.testing.FakeLocationRepository
import com.klaudjoshkurta.hopwise.testing.FakeMarkerRepository
import com.klaudjoshkurta.hopwise.testing.FakePlaceSearchRepository
import com.klaudjoshkurta.hopwise.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MarkerViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `locate populates position and save creates marker via StateFlow`() = runTest(main.dispatcher) {
        val location = FakeLocationRepository().apply {
            locationResult = DataResult.Success(GeoPoint(37.98, 23.73))
        }
        val markers = FakeMarkerRepository()
        val vm = MarkerViewModel(
            getCurrentLocation = GetCurrentLocationUseCase(location),
            observeMarkers = ObserveMarkersUseCase(markers),
            addMarker = AddMarkerUseCase(markers),
            updateMarker = UpdateMarkerUseCase(markers),
            searchPlacesUseCase = SearchPlacesUseCase(FakePlaceSearchRepository()),
        )

        vm.locate()
        runCurrent()
        assertEquals(DataResult.Success(GeoPoint(37.98, 23.73)), vm.uiState.value.position)

        vm.save(name = "Bakery", icon = "cake", color = DEFAULT_MARKER_COLOR)
        runCurrent()

        assertTrue(vm.uiState.value.saved)
        assertEquals("Bakery", markers.markers.value.single().name)
    }
}
