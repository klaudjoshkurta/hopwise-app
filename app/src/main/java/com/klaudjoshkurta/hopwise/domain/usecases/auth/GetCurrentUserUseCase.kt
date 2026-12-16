package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.model.AuthUser
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import javax.inject.Inject

class GetCurrentUserUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke(): AuthUser? = authRepository.currentUser()
}