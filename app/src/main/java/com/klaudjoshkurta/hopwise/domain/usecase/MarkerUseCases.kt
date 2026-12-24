package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import java.util.UUID
import javax.inject.Inject

class ObserveMarkersUseCase @Inject constructor(private val repository: MarkerRepository) {
    operator fun invoke() = repository.markers
}

class MarkerPositionUseCase @Inject constructor(private val location: LocationRepository) {
    suspend operator fun invoke() = location.currentLocation()
}

class AddMarkerUseCase @Inject constructor(private val repository: MarkerRepository) {
    suspend operator fun invoke(name: String, icon: String, point: GeoPoint) {
        require(name.isNotBlank() && icon.isNotBlank())
        repository.add(SavedMarker(UUID.randomUUID().toString(), name.trim(), icon, point.latitude, point.longitude))
    }
}
