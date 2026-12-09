package com.klaudjoshkurta.hopwise.ui.settings

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode

/** The saved appearance and language choices, once read from preferences. */
sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(val language: AppLanguage, val themeMode: ThemeMode) : SettingsUiState
}
