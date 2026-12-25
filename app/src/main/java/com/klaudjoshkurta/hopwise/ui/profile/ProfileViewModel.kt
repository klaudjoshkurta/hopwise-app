package com.klaudjoshkurta.hopwise.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SaveProfileUseCase
import com.klaudjoshkurta.hopwise.utils.Avatars
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val name: String = "",
    val avatarId: String = Avatars.randomSeed(),
    val avatarChoices: List<String> = emptyList(),
    val isSaving: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}

/**
 * Dedicated ViewModel for [ProfileScreen] ("Edit profile"), backed by a single immutable
 * [StateFlow] of [ProfileUiState].
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeProfile: ObserveProfileUseCase,
    private val saveProfile: SaveProfileUseCase,
) : ViewModel() {

    private val _uiState: MutableStateFlow<ProfileUiState>
    val uiState: StateFlow<ProfileUiState>

    private var edited = false

    init {
        val initialAvatar = Avatars.randomSeed()
        _uiState = MutableStateFlow(
            ProfileUiState(
                avatarId = initialAvatar,
                avatarChoices = listOf(initialAvatar) + Avatars.randomSeeds(Avatars.CHOICES - 1),
            ),
        )
        uiState = _uiState.asStateFlow()

        viewModelScope.launch {
            val saved = observeProfile().first() ?: return@launch
            // Don't overwrite what the user already typed while the profile was loading.
            if (!edited) {
                _uiState.update { current ->
                    current.copy(
                        name = saved.name,
                        avatarId = saved.avatarId,
                        avatarChoices = listOf(saved.avatarId) + current.avatarChoices.drop(1),
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        edited = true
        _uiState.update { it.copy(name = value.take(MAX_NAME_LENGTH)) }
    }

    fun onAvatarSelected(id: String) {
        edited = true
        _uiState.update { it.copy(avatarId = id) }
    }

    /** Swaps every avatar on offer for new random ones, keeping the selected avatar first. */
    fun onShuffleAvatars() {
        _uiState.update { current ->
            current.copy(
                avatarChoices = listOf(current.avatarId) + Avatars.randomSeeds(Avatars.CHOICES - 1),
            )
        }
    }

    fun save(onSaved: () -> Unit) {
        val current = _uiState.value
        if (!current.canSave) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                saveProfile(current.name, current.avatarId)
                onSaved()
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
