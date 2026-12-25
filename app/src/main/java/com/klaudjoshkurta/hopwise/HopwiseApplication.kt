package com.klaudjoshkurta.hopwise

import android.app.Application
import com.klaudjoshkurta.hopwise.domain.usecase.ApplyPrivacyConsentUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** `@HiltAndroidApp` generates the app-wide DI container. */
@HiltAndroidApp
class HopwiseApplication : Application() {

    @Inject lateinit var applyPrivacyConsent: ApplyPrivacyConsentUseCase

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Firebase starts with collection off (manifest). Turn on only what the user allowed, now
        // and whenever they change it in Settings.
        appScope.launch { applyPrivacyConsent() }
    }
}
