package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SettingsDataSource
import com.klaudjoshkurta.hopwise.data.local.dao.FavoriteDao
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopEntity
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.repository.RecentStopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.SettingsRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomFavoritesRepository @Inject constructor(
    private val favoriteDao: FavoriteDao,
    private val time: TimeProvider,
) : FavoritesRepository {
    override fun observeFavoriteStops(): Flow<List<Stop>> =
        favoriteDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeIsFavorite(stopCode: String): Flow<Boolean> = favoriteDao.observeIsFavorite(stopCode)

    override suspend fun toggleFavorite(stopCode: String): Boolean =
        if (favoriteDao.isFavorite(stopCode)) {
            favoriteDao.delete(stopCode)
            false
        } else {
            favoriteDao.upsert(FavoriteStopEntity(stopCode, time.nowMillis()))
            true
        }
}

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

class DataStoreRecentStopsRepository @Inject constructor(
    private val dataSource: SettingsDataSource,
) : RecentStopsRepository {
    override val recentStopCodes: Flow<List<String>> = dataSource.recentStopCodes
    override suspend fun addRecentStop(stopCode: String, limit: Int) = dataSource.addRecentStop(stopCode, limit)
    override suspend fun clearRecentStops() = dataSource.clearRecentStops()
}

class DataStoreConsentRepository @Inject constructor(
    private val dataSource: SettingsDataSource,
) : ConsentRepository {
    override val consent: Flow<PrivacyConsent?> = dataSource.privacyConsent
    override suspend fun saveConsent(consent: PrivacyConsent) = dataSource.savePrivacyConsent(consent)
}
