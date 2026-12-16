package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import javax.inject.Inject

class SignInWithEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String) =
        authRepository.signInWithEmail(email.trim(), password)
}