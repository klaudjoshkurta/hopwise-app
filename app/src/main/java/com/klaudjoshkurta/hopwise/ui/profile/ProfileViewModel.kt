package com.klaudjoshkurta.hopwise.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SaveProfileUseCase
import com.klaudjoshkurta.hopwise.utils.Avatars
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The profile being created (onboarding) or edited. Starts from the saved profile if there is one,
 * otherwise from an empty name and a random avatar. Avatars are DiceBear seeds (see [Avatars]).
 *
 * Shared by [ProfileScreen] and onboarding. The form's fields are exposed as Compose state
 * ([name], [avatarId], [avatarChoices], [canSave]) so typing never goes through a flow, hence no UI
 * state class.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeProfile: ObserveProfileUseCase,
    private val saveProfile: SaveProfileUseCase,
) : ViewModel() {

    var name by mutableStateOf("")
        private set
    var avatarId by mutableStateOf(Avatars.randomSeed())
        private set

    /** The avatars on offer: the chosen one first, then fresh random ones. See [onShuffleAvatars]. */
    var avatarChoices by mutableStateOf(listOf(avatarId) + Avatars.randomSeeds(Avatars.CHOICES - 1))
        private set
    var isSaving by mutableStateOf(false)
        private set

    val canSave: Boolean get() = name.isNotBlank() && !isSaving

    private var edited = false

    init {
        viewModelScope.launch {
            val saved = observeProfile().first() ?: return@launch
            // Don't overwrite what the user already typed while the profile was loading.
            if (!edited) {
                name = saved.name
                avatarId = saved.avatarId
                avatarChoices = listOf(saved.avatarId) + avatarChoices.drop(1)
            }
        }
    }

    fun onNameChange(value: String) {
        edited = true
        name = value.take(MAX_NAME_LENGTH)
    }

    fun onAvatarSelected(id: String) {
        edited = true
        avatarId = id
    }

    /** Swaps every avatar on offer for new random ones, keeping the selected avatar first. */
    fun onShuffleAvatars() {
        avatarChoices = listOf(avatarId) + Avatars.randomSeeds(Avatars.CHOICES - 1)
    }

    fun save(onSaved: () -> Unit) {
        if (!canSave) return
        isSaving = true
        viewModelScope.launch {
            try {
                saveProfile(name, avatarId)
                onSaved()
            } finally {
                isSaving = false
            }
        }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 30
    }
}
