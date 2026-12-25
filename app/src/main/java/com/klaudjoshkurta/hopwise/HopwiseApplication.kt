package com.klaudjoshkurta.hopwise

import android.app.Application
import com.klaudjoshkurta.hopwise.data.geofence.ArrivalNotificationHelper
import com.klaudjoshkurta.hopwise.data.geofence.GeofenceManager
import com.klaudjoshkurta.hopwise.domain.geofence.eligibleGeofenceSpecs
import com.klaudjoshkurta.hopwise.domain.repository.MarkerRepository
import com.klaudjoshkurta.hopwise.domain.usecase.ApplyPrivacyConsentUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/** `@HiltAndroidApp` generates the app-wide DI container. */
@HiltAndroidApp
class HopwiseApplication : Application() {

    @Inject lateinit var applyPrivacyConsent: ApplyPrivacyConsentUseCase
    @Inject lateinit var markerRepository: MarkerRepository
    @Inject lateinit var geofenceManager: GeofenceManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ArrivalNotificationHelper.ensureChannel(this)
        // Firebase starts with collection off (manifest). Turn on only what the user allowed, now
        // and whenever they change it in Settings.
        appScope.launch { applyPrivacyConsent() }
        // Keep Play Services geofences in sync only when eligible geofence specs actually change.
        appScope.launch {
            markerRepository.markers
                .distinctUntilChangedBy(::eligibleGeofenceSpecs)
                .collect { markers -> geofenceManager.sync(markers) }
        }
    }
}
