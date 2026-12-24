package com.klaudjoshkurta.hopwise.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.usecase.AddMarkerUseCase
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
        add("  Καφές  ", "coffee", point)
        add("Work", "briefcase", point)
        val rows = LocalMarkerRepository(store).markers.first()
        assertEquals(listOf("Καφές", "Work"), rows.map { it.name })
        assertEquals("coffee", rows.first().icon)
        assertEquals(point.latitude, rows.first().latitude, 0.0)
        assertEquals(point.longitude, rows.first().longitude, 0.0)
        assertNotEquals(rows.first().id, rows.last().id)
    }
}
