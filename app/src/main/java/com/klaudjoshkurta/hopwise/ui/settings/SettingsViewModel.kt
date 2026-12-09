package com.klaudjoshkurta.hopwise.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveThemeModeUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(val language: AppLanguage, val themeMode: ThemeMode) : SettingsUiState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeLanguage: ObserveLanguageUseCase,
    observeThemeMode: ObserveThemeModeUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val setThemeMode: SetThemeModeUseCase,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> =
        combine(observeLanguage(), observeThemeMode()) { language, theme ->
            SettingsUiState.Content(language, theme)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    /** Saves the choice; MainActivity observes it and applies the locale. */
    fun onSelectLanguage(language: AppLanguage) {
        viewModelScope.launch { setLanguage(language) }
    }

    /** Saves the choice; MainActivity observes it and switches the colours straight away. */
    fun onSelectThemeMode(mode: ThemeMode) {
        viewModelScope.launch { setThemeMode(mode) }
    }
}
