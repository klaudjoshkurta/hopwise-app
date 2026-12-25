package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.repository.LocationRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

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

/** The user's live location, for their pin on the map and nearby todos. */
class ObserveLocationUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
) {
    operator fun invoke(): Flow<GeoPoint> = locationRepository.locationUpdates()
}
