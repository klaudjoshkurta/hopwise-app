package com.klaudjoshkurta.hopwise

import android.app.Application
import com.klaudjoshkurta.hopwise.domain.usecase.ObserveTransitSyncStateUseCase
import com.klaudjoshkurta.hopwise.domain.repository.TransitState
import com.klaudjoshkurta.hopwise.work.TransitVersionCheckWorker
import kotlinx.coroutines.flow.first
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.klaudjoshkurta.hopwise.domain.usecase.ApplyPrivacyConsentUseCase
import com.klaudjoshkurta.hopwise.data.local.dao.FavoriteDao
import com.klaudjoshkurta.hopwise.work.RefreshFavoritesWorker
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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

    @Inject lateinit var transit: ObserveTransitSyncStateUseCase
    @Inject lateinit var favorites: FavoriteDao
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Firebase starts with collection off (manifest). Turn on only what the user allowed, now
        // and whenever they change it in Settings.
        appScope.launch { applyPrivacyConsent() }
        appScope.launch {
            transit().first { it != TransitState.NotSynced }
            TransitVersionCheckWorker.schedule(this@HopwiseApplication)
        }
        appScope.launch {
            val prefs = getSharedPreferences("work", MODE_PRIVATE)
            if (!prefs.getBoolean("room_v2", false)) {
                RefreshFavoritesWorker.cancel(this@HopwiseApplication)
                prefs.edit().putBoolean("room_v2", true).apply()
            }
            favorites.observeAll().map { it.isNotEmpty() }.distinctUntilChanged().collect {
                RefreshFavoritesWorker.reconcile(this@HopwiseApplication, it)
            }
        }
    }
}
