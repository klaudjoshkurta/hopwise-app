package com.klaudjoshkurta.hopwise.data.telemetry

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.FirebaseAnalytics.ConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics.ConsentType
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.model.TelemetryScreen
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [Telemetry] on Google Analytics for Firebase and Firebase Crashlytics.
 *
 * Both start switched off by the manifest (`firebase_*_collection_enabled = false`), so nothing is
 * sent before [applyConsent] runs with a consent that allows it. Ads storage, ad user data and ad
 * personalisation are always denied, and nothing personal is ever attached: no user ID, user
 * properties, custom keys, logs or event parameters beyond a generic screen name.
 *
 * Without app/google-services.json there is no FirebaseApp, and every call is a no-op.
 */
@Singleton
class FirebaseTelemetry @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : Telemetry {

    private val firebaseAvailable: Boolean by lazy { FirebaseApp.getApps(context).isNotEmpty() }
    private val analytics: FirebaseAnalytics? by lazy {
        if (firebaseAvailable) FirebaseAnalytics.getInstance(context) else null
    }
    private val crashlytics: FirebaseCrashlytics? by lazy {
        if (firebaseAvailable) FirebaseCrashlytics.getInstance() else null
    }

    /** What was last applied in this process; null before the first [applyConsent]. */
    private var appliedUsageStatistics: Boolean? = null

    @Volatile private var usageStatisticsEnabled = false

    @Synchronized
    override fun applyConsent(consent: PrivacyConsent?) {
        val effective = consent?.takeIf { it.isCurrent }
        val usageStatistics = effective?.usageStatistics == true
        val crashReports = effective?.crashReports == true

        analytics?.let { analytics ->
            analytics.setConsent(
                mapOf(
                    ConsentType.ANALYTICS_STORAGE to if (usageStatistics) ConsentStatus.GRANTED else ConsentStatus.DENIED,
                    ConsentType.AD_STORAGE to ConsentStatus.DENIED,
                    ConsentType.AD_USER_DATA to ConsentStatus.DENIED,
                    ConsentType.AD_PERSONALIZATION to ConsentStatus.DENIED,
                ),
            )
            analytics.setAnalyticsCollectionEnabled(usageStatistics)
            // Withdrawn during this session: also wipe the locally stored analytics data and
            // the app instance ID, so a later opt-in starts from a new anonymous ID.
            if (appliedUsageStatistics == true && !usageStatistics) analytics.resetAnalyticsData()
        }
        crashlytics?.let { crashlytics ->
            crashlytics.setCrashlyticsCollectionEnabled(crashReports)
            if (!crashReports) crashlytics.deleteUnsentReports()
        }

        appliedUsageStatistics = usageStatistics
        usageStatisticsEnabled = usageStatistics
        Log.d(TAG, "Applied consent: usageStatistics=$usageStatistics crashReports=$crashReports firebase=$firebaseAvailable")
    }

    override fun logEvent(event: TelemetryEvent) {
        if (!usageStatisticsEnabled) return
        analytics?.logEvent(event.eventName, null)
    }

    override fun logScreenView(screen: TelemetryScreen) {
        if (!usageStatisticsEnabled) return
        analytics?.logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screen.screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screen.screenName)
            },
        )
    }

    override suspend fun appInstanceId(): String? {
        if (!usageStatisticsEnabled) return null
        val analytics = analytics ?: return null
        return runCatching { analytics.appInstanceId.await() }.getOrNull()
    }

    private companion object {
        const val TAG = "HopwiseTelemetry"
    }
}
