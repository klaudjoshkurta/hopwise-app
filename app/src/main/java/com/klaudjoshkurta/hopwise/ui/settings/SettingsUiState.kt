package com.klaudjoshkurta.hopwise.ui.settings

import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode

/** The saved appearance, language and privacy choices, once read from preferences. */
sealed interface SettingsUiState {
    data object Loading : SettingsUiState
    data class Content(
        val language: AppLanguage,
        val themeMode: ThemeMode,
        val usageStatistics: Boolean,
        val crashReports: Boolean,
        /** The anonymous Analytics app instance ID; null when usage statistics are off. */
        val appInstanceId: String?,
    ) : SettingsUiState
}
