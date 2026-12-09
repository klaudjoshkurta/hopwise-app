package com.klaudjoshkurta.hopwise.domain.model

/**
 * What the user chose on the consent screen: anonymous usage statistics (Google Analytics for
 * Firebase) and crash reports (Firebase Crashlytics), each opt-in. Stored with when it was
 * decided and which version of the privacy policy it was given for.
 */
data class PrivacyConsent(
    val usageStatistics: Boolean,
    val crashReports: Boolean,
    val decidedAtMillis: Long,
    val policyVersion: Int,
) {
    /** False once the policy has changed since the choice: the screen is shown again. */
    val isCurrent: Boolean get() = policyVersion >= CURRENT_POLICY_VERSION

    companion object {
        /**
         * Bump when the privacy policy changes what is collected: everyone is asked again, and
         * until they answer nothing is collected.
         */
        const val CURRENT_POLICY_VERSION = 1
    }
}

/**
 * The only events Hopwise sends to Analytics. Names only, never parameters: no stop codes, names,
 * locations or anything the user typed.
 */
enum class TelemetryEvent(val eventName: String) {
    FavoriteAdded("favorite_added"),
    WidgetAdded("widget_added"),
}

/** Generic screen names for screen-view events (a stop screen is "stop", never which stop). */
enum class TelemetryScreen(val screenName: String) {
    Home("home"),
    Onboarding("onboarding"),
    Menu("menu"),
    Profile("profile"),
    Search("search"),
    Lines("lines"),
    Line("line"),
    Stop("stop"),
    Settings("settings"),
    About("about"),
}
