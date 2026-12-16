package com.klaudjoshkurta.hopwise.domain.usecases.auth

import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository,
) {
    operator fun invoke(): Flow<SessionStatus> = authRepository.sessionStatus
}