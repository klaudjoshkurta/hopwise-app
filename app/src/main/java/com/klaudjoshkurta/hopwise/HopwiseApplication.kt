package com.klaudjoshkurta.hopwise

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.klaudjoshkurta.hopwise.domain.usecase.ApplyPrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.work.RefreshFavoritesWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * `@HiltAndroidApp` generates the app-wide DI container. Implementing Configuration.Provider
 * lets WorkManager build workers through Hilt (the default initializer is removed in the manifest).
 */
@HiltAndroidApp
class HopwiseApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var applyPrivacyConsent: ApplyPrivacyConsentUseCase

    /** Lives as long as the process; used only to keep the consent applied. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Firebase starts with collection off (manifest). Turn on only what the user allowed, now
        // and whenever they change it in Settings.
        appScope.launch { applyPrivacyConsent() }
        RefreshFavoritesWorker.schedule(this)
    }
}
