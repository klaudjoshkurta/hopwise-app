package com.klaudjoshkurta.hopwise.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.usecase.GetAppInstanceIdUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObservePrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveThemeModeUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SavePrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetLanguageUseCase
import com.klaudjoshkurta.hopwise.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Reads and saves the theme mode, app language and privacy choices shown on the settings screen. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeLanguage: ObserveLanguageUseCase,
    observeThemeMode: ObserveThemeModeUseCase,
    private val observePrivacyConsent: ObservePrivacyConsentUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val setThemeMode: SetThemeModeUseCase,
    private val savePrivacyConsent: SavePrivacyConsentUseCase,
    private val getAppInstanceId: GetAppInstanceIdUseCase,
) : ViewModel() {

    /** The consent with the app instance ID it allows (null when usage statistics are off). */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val consentWithId = observePrivacyConsent()
        .distinctUntilChanged()
        .mapLatest { consent -> consent to getAppInstanceId(consent) }

    val uiState: StateFlow<SettingsUiState> =
        combine(observeLanguage(), observeThemeMode(), consentWithId) { language, theme, (consent, appId) ->
            val current = consent?.takeIf { it.isCurrent }
            SettingsUiState.Content(
                language = language,
                themeMode = theme,
                usageStatistics = current?.usageStatistics == true,
                crashReports = current?.crashReports == true,
                appInstanceId = appId,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState.Loading)

    /** Saves the choice; MainActivity observes it and applies the locale. */
    fun onSelectLanguage(language: AppLanguage) {
        viewModelScope.launch { setLanguage(language) }
    }

    /** Saves the choice; MainActivity observes it and switches the colours straight away. */
    fun onSelectThemeMode(mode: ThemeMode) {
        viewModelScope.launch { setThemeMode(mode) }
    }

    fun onUsageStatisticsChange(enabled: Boolean) = updateConsent { it.copy(usageStatistics = enabled) }

    fun onCrashReportsChange(enabled: Boolean) = updateConsent { it.copy(crashReports = enabled) }

    /** Saves a new consent (new timestamp, current policy version); the Application applies it. */
    private fun updateConsent(change: (PrivacyConsent) -> PrivacyConsent) {
        viewModelScope.launch {
            val stored = observePrivacyConsent().first()?.takeIf { it.isCurrent }
                ?: PrivacyConsent(false, false, 0L, PrivacyConsent.CURRENT_POLICY_VERSION)
            val updated = change(stored)
            savePrivacyConsent(usageStatistics = updated.usageStatistics, crashReports = updated.crashReports)
        }
    }
}
