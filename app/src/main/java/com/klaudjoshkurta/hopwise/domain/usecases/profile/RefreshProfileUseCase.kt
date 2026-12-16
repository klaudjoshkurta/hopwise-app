package com.klaudjoshkurta.hopwise.domain.usecases.profile

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import javax.inject.Inject

class RefreshProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke(userId: String): UserProfile? = profileRepository.refreshProfile(userId)
}