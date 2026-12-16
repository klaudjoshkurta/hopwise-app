package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import javax.inject.Inject

class SignInWithGoogleUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(idToken: String, rawNonce: String) =
        authRepository.signInWithGoogle(idToken, rawNonce)
}