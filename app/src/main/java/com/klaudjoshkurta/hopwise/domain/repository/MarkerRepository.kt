package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.SavedMarker
import kotlinx.coroutines.flow.Flow

interface MarkerRepository {
    val markers: Flow<List<SavedMarker>>
    suspend fun add(marker: SavedMarker)
}
