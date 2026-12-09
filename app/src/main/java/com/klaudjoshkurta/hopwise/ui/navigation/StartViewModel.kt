package com.klaudjoshkurta.hopwise.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Decides where the app opens: onboarding until a profile exists, then Home. */
@HiltViewModel
class StartViewModel @Inject constructor(
    observeProfile: ObserveProfileUseCase,
) : ViewModel() {
    /** Null until the stored profile has been read. */
    val hasProfile: StateFlow<Boolean?> = observeProfile()
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
