package com.klaudjoshkurta.hopwise.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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

    private companion object {
        val LANGUAGE = stringPreferencesKey("language")
    }
}
