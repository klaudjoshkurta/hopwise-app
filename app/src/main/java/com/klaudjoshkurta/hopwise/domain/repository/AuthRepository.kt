package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.AuthUser
import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.domain.model.SignUpResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionStatus: Flow<SessionStatus>
    fun currentUser(): AuthUser?
    suspend fun signUpWithEmail(email: String, password: String, displayName: String): SignUpResult
    suspend fun signInWithEmail(email: String, password: String)
    suspend fun signInWithGoogle(idToken: String, rawNonce: String)
    suspend fun signOut()
}