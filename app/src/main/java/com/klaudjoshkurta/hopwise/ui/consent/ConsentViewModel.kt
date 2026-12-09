package com.klaudjoshkurta.hopwise.ui.consent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.klaudjoshkurta.hopwise.domain.usecase.SavePrivacyConsentUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Saves the consent screen's answer. The app root watches the stored consent and leaves the
 * screen by itself once it is saved, and the Application applies it to Firebase.
 */
@HiltViewModel
class ConsentViewModel @Inject constructor(
    private val savePrivacyConsent: SavePrivacyConsentUseCase,
) : ViewModel() {
    fun save(usageStatistics: Boolean, crashReports: Boolean) {
        viewModelScope.launch { savePrivacyConsent(usageStatistics, crashReports) }
    }
}
