package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** The saved profile, or null until onboarding has created one. */
class ObserveProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    operator fun invoke(): Flow<UserProfile?> = profileRepository.profile
}

/** Saves the profile with a trimmed name. Onboarding and "Edit profile" both use it. */
class SaveProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(name: String, avatarId: String) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Profile name must not be blank" }
        profileRepository.saveProfile(UserProfile(name = trimmed, avatarId = avatarId))
    }
}
