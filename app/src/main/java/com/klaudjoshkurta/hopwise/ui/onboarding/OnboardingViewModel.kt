package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.AuthError
import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.domain.model.SignUpResult
import com.klaudjoshkurta.hopwise.domain.usecases.auth.ObserveSessionUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.auth.SignInWithEmailUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.auth.SignInWithGoogleUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.auth.SignUpWithEmailUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.avatar.GenerateAvatarSeedsUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.avatar.GetAvatarUrlUseCase
import com.klaudjoshkurta.hopwise.domain.usecases.profile.CompleteOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.io.IOException
import retrofit2.HttpException
import javax.inject.Inject

enum class AuthMode { SignUp, LogIn }

/** A seed plus its ready-to-load DiceBear URL, so the UI never builds URLs itself. */
data class AvatarOption(
    val seed: String,
    val url: String,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val observeSession: ObserveSessionUseCase,
    private val signUpWithEmail: SignUpWithEmailUseCase,
    private val signInWithEmail: SignInWithEmailUseCase,
    private val signInWithGoogle: SignInWithGoogleUseCase,
    private val completeOnboarding: CompleteOnboardingUseCase,
    private val generateAvatarSeeds: GenerateAvatarSeedsUseCase,
    private val getAvatarUrl: GetAvatarUrlUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        shuffleAvatars()
        // Only matters with a confirmation deep link (see the optional section):
        // the session arrives while we wait, so finish the profile then.
        viewModelScope.launch {
            observeSession().collect { status ->
                if (status == SessionStatus.SignedIn && _uiState.value.awaitingEmailConfirmation) {
                    _uiState.update { it.copy(awaitingEmailConfirmation = false) }
                    runAuth { finishOnboarding() }
                }
            }
        }
    }

    /** Six new random avatars; the first one is selected. */
    fun shuffleAvatars() {
        val options = generateAvatarSeeds(AVATAR_CHOICES).map { AvatarOption(it, getAvatarUrl(it)) }
        _uiState.update { it.copy(avatarOptions = options, avatarSeed = options.first().seed) }
    }

    fun onAvatarSelected(seed: String) = _uiState.update { it.copy(avatarSeed = seed) }

    fun onModeChange(mode: AuthMode) =
        _uiState.update { it.copy(mode = mode, errorMessage = null, infoMessage = null) }

    fun onNameChange(value: String) = _uiState.update { it.copy(displayName = value.take(50)) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim()) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }
    fun onGoogleFailed(message: String) = _uiState.update { it.copy(errorMessage = message) }

    fun onEmailSubmit() {
        val form = _uiState.value
        if (!form.canSubmitEmail) return
        runAuth {
            when (form.mode) {
                AuthMode.SignUp -> {
                    val result = signUpWithEmail(form.email, form.password, form.displayName)
                    when (result) {
                        SignUpResult.SignedIn -> finishOnboarding()
                        SignUpResult.ConfirmEmail -> _uiState.update {
                            it.copy(
                                isLoading = false,
                                mode = AuthMode.LogIn,
                                password = "",
                                awaitingEmailConfirmation = true,
                                infoMessage = "We sent a link to ${form.email}. Confirm it, then log in here.",
                            )
                        }
                    }
                }
                AuthMode.LogIn -> {
                    signInWithEmail(form.email, form.password)
                    finishOnboarding()
                }
            }
        }
    }

    fun onGoogleIdToken(idToken: String, rawNonce: String) = runAuth {
        signInWithGoogle(idToken, rawNonce)
        finishOnboarding()
    }

    private suspend fun finishOnboarding() {
        val form = _uiState.value
        completeOnboarding(
            displayName = form.displayName,
            avatarSeed = form.avatarSeed,
            newProfile = form.mode == AuthMode.SignUp,
        )
        _uiState.update { it.copy(isLoading = false, isFinished = true) }
    }

    private fun runAuth(block: suspend () -> Unit) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) }
            }
        }
    }

    private companion object {
        const val AVATAR_CHOICES = 6
    }
}

private fun Throwable.toUserMessage(): String = when (this) {
    is AuthError -> message ?: "Sign-in failed."
    is HttpException -> when (code()) {
        400 -> "The server rejected the profile (HTTP 400). Check the profiles columns."
        401, 403 -> "The server refused this (HTTP ${code()}). Check the RLS policies."
        else -> "Server error (HTTP ${code()})."
    }
    is IOException -> "Network problem. Check your connection and try again."
    else -> message ?: "Something went wrong."
}