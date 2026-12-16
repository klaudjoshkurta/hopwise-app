package com.klaudjoshkurta.hopwise.domain.usecases.profile

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.usecases.avatar.GenerateAvatarSeedsUseCase
import javax.inject.Inject

class SaveProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(
        userId: String,
        displayName: String,
        avatarSeed: String,
        avatarStyle: String = GenerateAvatarSeedsUseCase.DEFAULT_STYLE,
    ): UserProfile {
        val name = displayName.trim()
        require(name.isNotEmpty()) { "Your name can't be empty." }
        return profileRepository.saveProfile(userId, name, avatarSeed, avatarStyle)
    }
}