package com.klaudjoshkurta.hopwise.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Supplies the saved profile to the menu header. A plain [UserProfile] is all the menu needs, so
 * there is no separate UI state class.
 */
@HiltViewModel
class MenuViewModel @Inject constructor(
    observeProfile: ObserveProfileUseCase,
) : ViewModel() {
    /** Null while loading (or, in theory, if onboarding was skipped). */
    val profile: StateFlow<UserProfile?> =
        observeProfile().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
