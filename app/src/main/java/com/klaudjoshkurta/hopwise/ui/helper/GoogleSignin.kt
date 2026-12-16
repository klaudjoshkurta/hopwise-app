package com.klaudjoshkurta.hopwise.ui.helper

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.MessageDigest
import java.util.UUID

sealed interface GoogleIdTokenResult {
    data class Success(val idToken: String, val rawNonce: String) : GoogleIdTokenResult
    data object Cancelled : GoogleIdTokenResult
    data class Failure(val message: String) : GoogleIdTokenResult
}

/**
 * Shows the "Sign in with Google" sheet and returns a Google ID token.
 * Needs an Activity context, so call it from the UI, then hand the token to the ViewModel.
 */
suspend fun requestGoogleIdToken(activityContext: Context, webClientId: String): GoogleIdTokenResult {
    // Google gets the SHA-256 hash of the nonce; Supabase gets the raw one and compares.
    val rawNonce = UUID.randomUUID().toString()
    val hashedNonce = MessageDigest.getInstance("SHA-256")
        .digest(rawNonce.toByteArray())
        .joinToString("") { "%02x".format(it) }

    val option = GetSignInWithGoogleOption.Builder(webClientId) // the WEB client id, not the Android one
        .setNonce(hashedNonce)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(option)
        .build()

    return try {
        val credential = CredentialManager.create(activityContext)
            .getCredential(activityContext, request)
            .credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
            GoogleIdTokenResult.Success(idToken, rawNonce)
        } else {
            GoogleIdTokenResult.Failure("Unexpected credential type.")
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleIdTokenResult.Cancelled
    } catch (e: GetCredentialException) {
        GoogleIdTokenResult.Failure(e.message ?: "Google sign-in failed.")
    } catch (e: GoogleIdTokenParsingException) {
        GoogleIdTokenResult.Failure("Couldn't read the Google token.")
    }
}
