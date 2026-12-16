package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.model.SignUpResult
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import javax.inject.Inject

class SignUpWithEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String, displayName: String): SignUpResult =
        authRepository.signUpWithEmail(email.trim(), password, displayName.trim())
}