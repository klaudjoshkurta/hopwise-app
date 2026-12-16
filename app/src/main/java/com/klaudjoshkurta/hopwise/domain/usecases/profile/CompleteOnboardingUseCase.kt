package com.klaudjoshkurta.hopwise.domain.usecases.profile

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import com.klaudjoshkurta.hopwise.domain.usecases.avatar.GenerateAvatarSeedsUseCase
import javax.inject.Inject

/**
 * Runs after every successful sign-up or log-in.
 * newProfile = true (sign-up mode): the form wins, so the row is upserted.
 * newProfile = false (log-in mode): an existing profile is kept; one is created only if missing.
 */
class CompleteOnboardingUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val saveProfile: SaveProfileUseCase,
    private val generateAvatarSeeds: GenerateAvatarSeedsUseCase,
) {
    suspend operator fun invoke(displayName: String, avatarSeed: String, newProfile: Boolean): UserProfile {
        val user = authRepository.currentUser() ?: error("Signed in, but no user was found.")
        val existing = profileRepository.refreshProfile(user.id)
        if (!newProfile && existing != null) return existing

        val name = displayName.trim()
            .ifBlank { existing?.displayName.orEmpty() }
            .ifBlank { user.suggestedName.orEmpty() }
            .ifBlank { "New user" }
        return saveProfile(user.id, name, avatarSeed, existing?.avatarStyle ?: GenerateAvatarSeedsUseCase.DEFAULT_STYLE)
    }
}