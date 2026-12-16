package com.klaudjoshkurta.hopwise.domain.model

/** Errors the UI can show as they are. The repository maps SDK errors into these. */
sealed class AuthError(message: String) : Exception(message) {
    class InvalidCredentials : AuthError("Wrong email or password.")
    class EmailNotConfirmed : AuthError("Confirm your email first, then log in.")
    class EmailTaken : AuthError("This email already has an account. Switch to log in.")
    class WeakPassword : AuthError("That password is too weak. Try a longer one.")
    class Other(message: String) : AuthError(message)
}