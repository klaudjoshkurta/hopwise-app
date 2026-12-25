package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult

interface PlaceSearchRepository {
    suspend fun search(query: String, bias: GeoPoint? = null): DataResult<List<PlaceSearchResult>>
}
