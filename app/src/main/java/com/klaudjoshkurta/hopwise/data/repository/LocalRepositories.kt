package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SettingsDataSource
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class DataStoreSettingsRepository @Inject constructor(
    private val dataSource: SettingsDataSource,
) : SettingsRepository {
    override val language: Flow<AppLanguage> = dataSource.language
    override suspend fun setLanguage(language: AppLanguage) = dataSource.setLanguage(language)
    override val themeMode: Flow<ThemeMode> = dataSource.themeMode
    override suspend fun setThemeMode(mode: ThemeMode) = dataSource.setThemeMode(mode)
}

class DataStoreProfileRepository @Inject constructor(
    private val dataSource: SettingsDataSource,
) : ProfileRepository {
    override val profile: Flow<UserProfile?> = dataSource.profile
    override suspend fun saveProfile(profile: UserProfile) = dataSource.saveProfile(profile)
}

class DataStoreConsentRepository @Inject constructor(
    private val dataSource: SettingsDataSource,
) : ConsentRepository {
    override val consent: Flow<PrivacyConsent?> = dataSource.privacyConsent
    override suspend fun saveConsent(consent: PrivacyConsent) = dataSource.savePrivacyConsent(consent)
}
