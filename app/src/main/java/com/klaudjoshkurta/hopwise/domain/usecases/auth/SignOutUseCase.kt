package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import com.klaudjoshkurta.hopwise.domain.repository.ProfileRepository
import javax.inject.Inject

/** Signs out and forgets the cached profile, so the next user never sees the previous one's name. */
class SignOutUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) {
    suspend operator fun invoke() {
        try {
            authRepository.signOut()
        } finally {
            profileRepository.clearCache()
        }
    }
}