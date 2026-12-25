package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Shared one-shot current-location helper used across Home, Marker, and Todo ViewModels. */
class GetCurrentLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    suspend operator fun invoke(): DataResult<GeoPoint> = locationRepository.currentLocation()

    /** Returns the current position if available, or `null` when unavailable/unpermitted. */
    suspend fun orNull(): GeoPoint? = (locationRepository.currentLocation() as? DataResult.Success)?.data
}

/** The user's live location stream for the blue dot on the map. */
class ObserveLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    operator fun invoke(): Flow<GeoPoint> = locationRepository.locationUpdates()
}
