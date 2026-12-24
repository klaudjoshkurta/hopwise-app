package com.klaudjoshkurta.hopwise

import android.app.Application
import androidx.core.content.edit
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.klaudjoshkurta.hopwise.domain.usecase.ApplyPrivacyConsentUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * `@HiltAndroidApp` generates the app-wide DI container. Implementing Configuration.Provider
 * lets WorkManager build workers through Hilt (the default initializer is removed in the manifest).
 */
@HiltAndroidApp
class HopwiseApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var applyPrivacyConsent: ApplyPrivacyConsentUseCase

    @Inject lateinit var widgetUpdater: com.klaudjoshkurta.hopwise.work.WidgetUpdater
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Firebase starts with collection off (manifest). Turn on only what the user allowed, now
        // and whenever they change it in Settings.
        appScope.launch { applyPrivacyConsent() }
        appScope.launch {
            val prefs = getSharedPreferences("work", MODE_PRIVATE)
            if (!prefs.getBoolean("local_only", false)) {
                val manager = androidx.work.WorkManager.getInstance(this@HopwiseApplication)
                manager.cancelUniqueWork("refresh_favorites")
                manager.cancelUniqueWork("transit_version")
                widgetUpdater.updateAll()
                prefs.edit { putBoolean("local_only", true) }
            }
        }
    }
}
