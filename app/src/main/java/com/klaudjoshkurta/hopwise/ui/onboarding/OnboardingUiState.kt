package com.klaudjoshkurta.hopwise.ui.onboarding

data class OnboardingUiState(
    val mode: AuthMode = AuthMode.SignUp,
    val displayName: String = "",
    val avatarSeed: String = "",
    val avatarOptions: List<AvatarOption> = emptyList(),
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val awaitingEmailConfirmation: Boolean = false,
    val isFinished: Boolean = false,
) {
    val avatarUrl: String? get() = avatarOptions.firstOrNull { it.seed == avatarSeed }?.url
    private val needsName get() = mode == AuthMode.SignUp && displayName.isBlank()
    val canSubmitEmail get() = !isLoading && !needsName && email.isNotBlank() && password.length >= 6
    val canUseGoogle get() = !isLoading && !needsName
}