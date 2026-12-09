package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.repository.ConsentRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The stored privacy choices; null until the consent screen has been answered. */
class ObservePrivacyConsentUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
) {
    operator fun invoke(): Flow<PrivacyConsent?> = consentRepository.consent
}

/** True while the consent screen must be shown: never answered, or answered for an older policy. */
class ObserveConsentNeededUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
) {
    operator fun invoke(): Flow<Boolean> = consentRepository.consent.map { it == null || !it.isCurrent }
}

/**
 * Saves the user's choices with the current time and policy version. Telemetry picks the change
 * up through [ApplyPrivacyConsentUseCase], which the Application keeps running.
 */
class SavePrivacyConsentUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val time: TimeProvider,
) {
    suspend operator fun invoke(usageStatistics: Boolean, crashReports: Boolean) {
        consentRepository.saveConsent(
            PrivacyConsent(
                usageStatistics = usageStatistics,
                crashReports = crashReports,
                decidedAtMillis = time.nowMillis(),
                policyVersion = PrivacyConsent.CURRENT_POLICY_VERSION,
            ),
        )
    }
}

/**
 * Applies the stored choices to telemetry at every app start and again whenever they change.
 * Suspends for as long as it is collected.
 */
class ApplyPrivacyConsentUseCase @Inject constructor(
    private val consentRepository: ConsentRepository,
    private val telemetry: Telemetry,
) {
    suspend operator fun invoke() {
        // DataStore re-emits on every settings change; only act when the consent itself changed.
        consentRepository.consent.distinctUntilChanged().collect { telemetry.applyConsent(it) }
    }
}

/** The anonymous Analytics app instance ID to quote in a deletion request, or null when off. */
class GetAppInstanceIdUseCase @Inject constructor(
    private val telemetry: Telemetry,
) {
    suspend operator fun invoke(consent: PrivacyConsent?): String? {
        // The Application applies a new consent too, possibly a moment later; applying it here
        // first (it is idempotent) means the ID matches what the user just chose.
        telemetry.applyConsent(consent)
        return telemetry.appInstanceId()
    }
}
