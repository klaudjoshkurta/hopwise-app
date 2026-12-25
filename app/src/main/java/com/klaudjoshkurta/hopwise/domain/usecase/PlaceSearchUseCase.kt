package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.PlaceSearchResult
import com.klaudjoshkurta.hopwise.domain.repository.PlaceSearchRepository
import javax.inject.Inject

class SearchPlacesUseCase @Inject constructor(
    private val repository: PlaceSearchRepository,
) {
    suspend operator fun invoke(query: String, bias: GeoPoint? = null): DataResult<List<PlaceSearchResult>> {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY_LENGTH) return DataResult.Success(emptyList())
        return repository.search(trimmed, bias)
    }

    companion object {
        const val MIN_QUERY_LENGTH = 3
    }
}
