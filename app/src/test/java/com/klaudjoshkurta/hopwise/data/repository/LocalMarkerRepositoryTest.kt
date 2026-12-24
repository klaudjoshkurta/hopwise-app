package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.klaudjoshkurta.hopwise.domain.model.DEFAULT_MARKER_COLOR
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class LocalMarkerRepositoryTest {
    @Test fun savesMultipleMarkersAtTheSamePoint() = runTest {
        val store = object : DataStore<Preferences> {
            override val data = MutableStateFlow(emptyPreferences())
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
                return transform(data.value).also { data.value = it }
            }
        }
        val add = AddMarkerUseCase(LocalMarkerRepository(store))
        val point = GeoPoint(37.97, 23.73)
        val pink = 0xFFFF8DB8.toInt()
        add("  Καφές  ", "coffee", point, pink)
        add("Work", "briefcase", point)
        val rows = LocalMarkerRepository(store).markers.first()
        assertEquals(listOf("Καφές", "Work"), rows.map { it.name })
        assertEquals("coffee", rows.first().icon)
        assertEquals(pink, rows.first().color)
        assertEquals(DEFAULT_MARKER_COLOR, rows.last().color)
        assertEquals(point.latitude, rows.first().latitude, 0.0)
        assertEquals(point.longitude, rows.first().longitude, 0.0)
        assertNotEquals(rows.first().id, rows.last().id)
    }

    @Test fun readsLegacyMarkersWithoutColor() = runTest {
        val legacyJson = """[{"id":"m1","name":"Home","icon":"house","latitude":37.98,"longitude":23.72}]"""
        val store = object : DataStore<Preferences> {
            override val data = MutableStateFlow(preferencesOf(stringPreferencesKey("saved_markers") to legacyJson))
            override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = data.value
        }
        val rows = LocalMarkerRepository(store).markers.first()
        assertEquals(1, rows.size)
        assertEquals(DEFAULT_MARKER_COLOR, rows.single().color)
    }
}
