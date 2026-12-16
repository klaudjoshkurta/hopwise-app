package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.ProfileDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.remote.ProfileApi
import com.klaudjoshkurta.hopwise.data.remote.ProfileUpsertDto
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DefaultProfileRepository @Inject constructor(
    private val profileApi: ProfileApi,
    private val profileDao: ProfileDao,
) : ProfileRepository {

    override fun observeProfile(): Flow<UserProfile?> =
        profileDao.observeProfile().map { it?.toDomain() }

    override suspend fun refreshProfile(userId: String): UserProfile? {
        val remote = profileApi.getProfiles(idFilter = "eq.$userId", select = "*").firstOrNull()
            ?: return null
        val entity = remote.toEntity()
        profileDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun saveProfile(
        userId: String,
        displayName: String,
        avatarSeed: String,
        avatarStyle: String,
    ): UserProfile {
        val saved = profileApi.upsertProfile(
            ProfileUpsertDto(
                id = userId,
                displayName = displayName,
                avatarSeed = avatarSeed,
                avatarStyle = avatarStyle,
            )
        ).first()
        val entity = saved.toEntity()
        profileDao.upsert(entity)
        return entity.toDomain()
    }

    override suspend fun clearCache() = profileDao.clear()
}
