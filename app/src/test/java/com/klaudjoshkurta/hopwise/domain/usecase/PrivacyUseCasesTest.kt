package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import com.klaudjoshkurta.hopwise.testing.FakeConsentRepository
import com.klaudjoshkurta.hopwise.testing.FakeTelemetry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyUseCasesTest {

    private val consent = FakeConsentRepository()
    private val telemetry = FakeTelemetry()

    @Test
    fun `consent is needed until answered, and again after a policy change`() = runTest {
        val needed = ObserveConsentNeededUseCase(consent)
        assertTrue(needed().first())

        SavePrivacyConsentUseCase(consent, TimeProvider { 1_000L })(usageStatistics = false, crashReports = false)
        assertFalse(needed().first())

        consent.consent.value = consent.consent.value!!.copy(policyVersion = PrivacyConsent.CURRENT_POLICY_VERSION - 1)
        assertTrue(needed().first())
    }

    @Test
    fun `saving stores both choices with the time and current policy version`() = runTest {
        SavePrivacyConsentUseCase(consent, TimeProvider { 42L })(usageStatistics = true, crashReports = false)

        assertEquals(PrivacyConsent(true, false, 42L, PrivacyConsent.CURRENT_POLICY_VERSION), consent.consent.value)
    }

    @Test
    fun `no events before consent or after rejecting, events after accepting`() = runTest {
        val toggle = ToggleFavoriteStopUseCase(AlwaysAddsFavorites, telemetry)

        toggle("400075")
        telemetry.applyConsent(PrivacyConsent(false, false, 1L, PrivacyConsent.CURRENT_POLICY_VERSION))
        toggle("400075")
        assertTrue(telemetry.events.isEmpty())

        telemetry.applyConsent(PrivacyConsent(true, false, 2L, PrivacyConsent.CURRENT_POLICY_VERSION))
        toggle("400075")
        assertEquals(listOf(TelemetryEvent.FavoriteAdded), telemetry.events)
    }

    @Test
    fun `an outdated consent counts as no consent`() = runTest {
        telemetry.applyConsent(PrivacyConsent(true, true, 1L, PrivacyConsent.CURRENT_POLICY_VERSION - 1))

        assertNull(GetAppInstanceIdUseCase(telemetry)(telemetry.consent))
        ToggleFavoriteStopUseCase(AlwaysAddsFavorites, telemetry)("400075")
        assertTrue(telemetry.events.isEmpty())
    }

    @Test
    fun `the app ID is only available while usage statistics are allowed`() = runTest {
        val getId = GetAppInstanceIdUseCase(telemetry)
        assertNull(getId(null))
        assertEquals("test-instance-id", getId(PrivacyConsent(true, false, 1L, PrivacyConsent.CURRENT_POLICY_VERSION)))
        assertNull(getId(PrivacyConsent(false, true, 2L, PrivacyConsent.CURRENT_POLICY_VERSION)))
    }

    /** Every toggle stars the stop. */
    private object AlwaysAddsFavorites : FavoritesRepository {
        override fun observeFavoriteStops(): Flow<List<Stop>> = emptyFlow()
        override fun observeIsFavorite(stopCode: String): Flow<Boolean> = emptyFlow()
        override suspend fun toggleFavorite(stopCode: String): Boolean = true
    }
}
