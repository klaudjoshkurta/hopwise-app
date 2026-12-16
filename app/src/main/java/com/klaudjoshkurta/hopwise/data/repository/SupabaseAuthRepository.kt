package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.domain.model.AuthError
import com.klaudjoshkurta.hopwise.domain.model.AuthUser
import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.domain.model.SignUpResult
import com.klaudjoshkurta.hopwise.domain.repository.AuthRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class SupabaseAuthRepository @Inject constructor(
    private val auth: Auth,
) : AuthRepository {

    override val sessionStatus: Flow<SessionStatus> = auth.sessionStatus.map { status ->
        when (status) {
            SupabaseSessionStatus.Initializing -> SessionStatus.Loading
            is SupabaseSessionStatus.Authenticated -> SessionStatus.SignedIn
            // A saved session exists but refreshing it failed (often: offline). Keep the user in.
            is SupabaseSessionStatus.RefreshFailure -> SessionStatus.SignedIn
            is SupabaseSessionStatus.NotAuthenticated -> SessionStatus.SignedOut
        }
    }

    override fun currentUser(): AuthUser? {
        val user = auth.currentUserOrNull() ?: return null
        val metadata = user.userMetadata
        // "display_name" is what we send on email sign-up; Google accounts usually carry
        // "full_name" / "name". Fall back to the part of the email before the @.
        val suggestedName = listOf("display_name", "full_name", "name").firstNotNullOfOrNull { key ->
            metadata?.get(key)?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        } ?: user.email?.substringBefore('@')
        return AuthUser(id = user.id, suggestedName = suggestedName)
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String,
    ): SignUpResult = mapAuthErrors {
        auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject { put("display_name", displayName) }
        }
        // "Confirm email" on: you get the user back but no session until they click the link.
        if (auth.currentSessionOrNull() != null) SignUpResult.SignedIn else SignUpResult.ConfirmEmail
    }

    override suspend fun signInWithEmail(email: String, password: String) = mapAuthErrors {
        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    override suspend fun signInWithGoogle(idToken: String, rawNonce: String) = mapAuthErrors {
        auth.signInWith(IDToken) {
            this.idToken = idToken
            provider = Google
            nonce = rawNonce // the raw nonce; Google got the SHA-256 hash of it
        }
    }

    override suspend fun signOut() = auth.signOut()

    private suspend fun <T> mapAuthErrors(block: suspend () -> T): T = try {
        block()
    } catch (e: AuthRestException) {
        throw when (e.errorCode) {
            AuthErrorCode.InvalidCredentials -> AuthError.InvalidCredentials()
            AuthErrorCode.EmailNotConfirmed -> AuthError.EmailNotConfirmed()
            AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists -> AuthError.EmailTaken()
            AuthErrorCode.WeakPassword -> AuthError.WeakPassword()
            else -> AuthError.Other(e.errorDescription)
        }
    }
}