package com.klaudjoshkurta.hopwise.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.klaudjoshkurta.hopwise.domain.model.SessionStatus
import com.klaudjoshkurta.hopwise.domain.usecases.auth.ObserveSessionUseCase
import com.klaudjoshkurta.hopwise.ui.navigation.HomeRoute
import com.klaudjoshkurta.hopwise.ui.navigation.OnboardingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class RootViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
) : ViewModel() {

    val sessionStatus: StateFlow<SessionStatus> = observeSession()
        .stateIn(viewModelScope, SharingStarted.Eagerly, SessionStatus.Loading)

    /** Decided once: the first answer that isn't Loading picks the first screen. */
    val startRoute: StateFlow<NavKey?> = flow {
        val first = sessionStatus.first { it != SessionStatus.Loading }
        emit(if (first == SessionStatus.SignedIn) HomeRoute else OnboardingRoute)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
