package com.klaudjoshkurta.hopwise.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import com.klaudjoshkurta.hopwise.domain.model.PrivacyConsent
import com.klaudjoshkurta.hopwise.domain.model.ThemeMode
import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/**
 * Small key-value settings in Preferences DataStore (the coroutine-based replacement for
 * SharedPreferences; think of it as an async localStorage that exposes a Flow).
 */
class SettingsDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val language: Flow<AppLanguage> = dataStore.data.map { prefs ->
        prefs[LANGUAGE]?.let { stored -> AppLanguage.entries.firstOrNull { it.name == stored } }
            ?: AppLanguage.SYSTEM
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE] = language.name }
    }

    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        prefs[THEME_MODE]?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    val profile: Flow<UserProfile?> = dataStore.data.map { prefs ->
        val name = prefs[PROFILE_NAME] ?: return@map null
        val avatar = prefs[PROFILE_AVATAR] ?: return@map null
        UserProfile(name = name, avatarId = avatar)
    }

    suspend fun saveProfile(profile: UserProfile) {
        dataStore.edit {
            it[PROFILE_NAME] = profile.name
            it[PROFILE_AVATAR] = profile.avatarId
        }
    }

    /** Stop codes opened from search, newest first. */
    val recentStopCodes: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[RECENT_STOPS]?.split(RECENT_SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()
    }

    /** Moves [stopCode] to the front of the recents, keeping at most [limit]. */
    suspend fun addRecentStop(stopCode: String, limit: Int) {
        dataStore.edit { prefs ->
            val current = prefs[RECENT_STOPS]?.split(RECENT_SEPARATOR)?.filter { it.isNotBlank() }.orEmpty()
            prefs[RECENT_STOPS] = (listOf(stopCode) + (current - stopCode)).take(limit).joinToString(RECENT_SEPARATOR)
        }
    }

    suspend fun clearRecentStops() {
        dataStore.edit { it.remove(RECENT_STOPS) }
    }

    /** The privacy choices, or null if the user has never answered the consent screen. */
    val privacyConsent: Flow<PrivacyConsent?> = dataStore.data.map { prefs ->
        val version = prefs[CONSENT_POLICY_VERSION] ?: return@map null
        PrivacyConsent(
            usageStatistics = prefs[CONSENT_USAGE_STATISTICS] ?: false,
            crashReports = prefs[CONSENT_CRASH_REPORTS] ?: false,
            decidedAtMillis = prefs[CONSENT_DECIDED_AT] ?: 0L,
            policyVersion = version,
        )
    }

    suspend fun savePrivacyConsent(consent: PrivacyConsent) {
        dataStore.edit {
            it[CONSENT_USAGE_STATISTICS] = consent.usageStatistics
            it[CONSENT_CRASH_REPORTS] = consent.crashReports
            it[CONSENT_DECIDED_AT] = consent.decidedAtMillis
            it[CONSENT_POLICY_VERSION] = consent.policyVersion
        }
    }

    /**
     * Random anonymous reporter ID persisted on this device for community stop reports.
     * Generated lazily on first use inside a single [DataStore.edit] so concurrent callers get the
     * same ID. Never shown, logged, or sent to analytics.
     */
    suspend fun reporterId(): String {
        val prefs = dataStore.edit { mutable ->
            if (mutable[COMMUNITY_REPORTER_ID].isNullOrBlank()) {
                mutable[COMMUNITY_REPORTER_ID] = UUID.randomUUID().toString()
            }
        }
        return requireNotNull(prefs[COMMUNITY_REPORTER_ID])
    }

    private companion object {
        val CONSENT_USAGE_STATISTICS = booleanPreferencesKey("consent_usage_statistics")
        val CONSENT_CRASH_REPORTS = booleanPreferencesKey("consent_crash_reports")
        val CONSENT_DECIDED_AT = longPreferencesKey("consent_decided_at")
        val CONSENT_POLICY_VERSION = intPreferencesKey("consent_policy_version")
        val COMMUNITY_REPORTER_ID = stringPreferencesKey("community_reporter_id")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_AVATAR = stringPreferencesKey("profile_avatar")
        val RECENT_STOPS = stringPreferencesKey("recent_stops")
        const val RECENT_SEPARATOR = ","
    }
}
