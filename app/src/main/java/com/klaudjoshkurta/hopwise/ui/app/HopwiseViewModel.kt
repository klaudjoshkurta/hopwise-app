package com.klaudjoshkurta.hopwise.ui.app

import androidx.lifecycle.ViewModel
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveTransitSyncStateUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SyncTransitNetworkUseCase
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveConsentNeededUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * App-level state for [HopwiseApp]: decides where the app opens, onboarding until a profile
 * exists, then Home.
 */
@HiltViewModel
class HopwiseViewModel @Inject constructor(
    observeTransit: ObserveTransitSyncStateUseCase,
    private val sync: SyncTransitNetworkUseCase,
    observeProfile: ObserveProfileUseCase,
    observeConsentNeeded: ObserveConsentNeededUseCase,
    private val telemetry: Telemetry,
) : ViewModel() {
    val transit = observeTransit()
    private var started = false

    fun startSync() {
        if (!started) retrySync()
    }

    fun retrySync() {
        started = true
        viewModelScope.launch { sync() }
    }

    /** Logs a generic screen view (a no-op unless usage statistics are allowed). */
    fun onScreenShown(screen: TelemetryScreen) = telemetry.logScreenView(screen)

    /** Null until the stored profile has been read. */
    val hasProfile: StateFlow<Boolean?> = observeProfile()
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Null until read; true while the privacy consent screen must be shown first. */
    val consentNeeded: StateFlow<Boolean?> = observeConsentNeeded()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
