package com.klaudjoshkurta.hopwise.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetLanguageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(val language: AppLanguage) : SettingsUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeLanguage: ObserveLanguageUseCase,
    private val setLanguage: SetLanguageUseCase,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = observeLanguage()
        .map<AppLanguage, SettingsUiState> { SettingsUiState.Content(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    /** Saves the choice; MainActivity observes it and applies the locale. */
    fun onSelectLanguage(language: AppLanguage) {
        viewModelScope.launch { setLanguage(language) }
    }
}
