package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Finds stops around the user's current (coarse) location. */
class GetNearbyStopsUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val stopsRepository: StopsRepository,
) {
    suspend operator fun invoke(): DataResult<NearbyStops> =
        when (val location = locationRepository.currentLocation()) {
            is DataResult.Failure -> location
            is DataResult.Success -> stopsRepository.getNearbyStops(location.data)
        }
}

class ObserveLanguageUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<AppLanguage> = settingsRepository.language
}

class SetLanguageUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(language: AppLanguage) = settingsRepository.setLanguage(language)
}
