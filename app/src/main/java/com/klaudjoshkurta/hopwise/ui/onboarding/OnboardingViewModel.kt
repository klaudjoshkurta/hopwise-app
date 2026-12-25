package com.klaudjoshkurta.hopwise.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.SavePrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SaveProfileUseCase
import com.klaudjoshkurta.hopwise.utils.Avatars
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val name: String = "",
    val avatarId: String = Avatars.randomSeed(),
    val avatarChoices: List<String> = emptyList(),
    val usageStatistics: Boolean = false,
    val crashReports: Boolean = false,
    val isSavingConsent: Boolean = false,
    val isSaving: Boolean = false,
) {
    val canFinish: Boolean get() = name.isNotBlank() && !isSaving
}

/**
 * Dedicated ViewModel for [OnboardingScreen], keeping onboarding state (privacy opt-ins and
 * initial local profile) isolated from [com.klaudjoshkurta.hopwise.ui.profile.ProfileScreen].
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saveProfile: SaveProfileUseCase,
    private val savePrivacyConsent: SavePrivacyConsentUseCase,
) : ViewModel() {

    private val _uiState: MutableStateFlow<OnboardingUiState>
    val uiState: StateFlow<OnboardingUiState>

    init {
        val initialAvatar = Avatars.randomSeed()
        _uiState = MutableStateFlow(
            OnboardingUiState(
                avatarId = initialAvatar,
                avatarChoices = listOf(initialAvatar) + Avatars.randomSeeds(Avatars.CHOICES - 1),
            ),
        )
        uiState = _uiState.asStateFlow()
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH)) }
    }

    fun onAvatarSelected(id: String) {
        _uiState.update { it.copy(avatarId = id) }
    }

    fun onShuffleAvatars() {
        _uiState.update { current ->
            current.copy(
                avatarChoices = listOf(current.avatarId) + Avatars.randomSeeds(Avatars.CHOICES - 1),
            )
        }
    }

    fun onUsageStatisticsChange(enabled: Boolean) {
        _uiState.update { it.copy(usageStatistics = enabled) }
    }

    fun onCrashReportsChange(enabled: Boolean) {
        _uiState.update { it.copy(crashReports = enabled) }
    }

    fun saveConsent(
        usageStatistics: Boolean,
        crashReports: Boolean,
        onSaved: () -> Unit,
    ) {
        if (_uiState.value.isSavingConsent) return
        _uiState.update {
            it.copy(
                usageStatistics = usageStatistics,
                crashReports = crashReports,
                isSavingConsent = true,
            )
        }
        viewModelScope.launch {
            try {
                savePrivacyConsent(usageStatistics, crashReports)
                onSaved()
            } finally {
                _uiState.update { it.copy(isSavingConsent = false) }
            }
        }
    }

    fun finish(onFinished: () -> Unit) {
        val current = _uiState.value
        if (!current.canFinish) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                saveProfile(current.name, current.avatarId)
                onFinished()
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
