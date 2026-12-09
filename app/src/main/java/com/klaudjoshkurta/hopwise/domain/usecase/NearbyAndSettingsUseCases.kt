package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.model.NearbyStops
import com.klaudjoshkurta.hopwise.domain.model.StopsInBounds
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
            is DataResult.Success -> when (val nearby = stopsRepository.getNearbyStops(location.data)) {
                is DataResult.Failure -> nearby
                is DataResult.Success -> DataResult.Success(nearby.data.copy(origin = location.data))
            }
        }
}

/** Stops to draw for the map rectangle the user is looking at. */
class GetStopsInBoundsUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
) {
    suspend operator fun invoke(bounds: MapBounds, force: Boolean = false): StopsInBounds =
        stopsRepository.stopsInBounds(bounds, force)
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

class ObserveThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<ThemeMode> = settingsRepository.themeMode
}

class SetThemeModeUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(mode: ThemeMode) = settingsRepository.setThemeMode(mode)
}

/** The user's live location, for their pin on the map. */
class ObserveLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    operator fun invoke(): Flow<GeoPoint> = locationRepository.locationUpdates()
}
